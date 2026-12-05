package jp.amemaru.lostconnection.client.screen;

import jp.amemaru.lostconnection.accessory.AccessoryItem;
import jp.amemaru.lostconnection.client.ClientMarket;
import jp.amemaru.lostconnection.client.ClientPlayerState;
import jp.amemaru.lostconnection.economy.MarketData;
import jp.amemaru.lostconnection.economy.MarketService;
import jp.amemaru.lostconnection.equipment.GearItem;
import jp.amemaru.lostconnection.equipment.Rarity;
import jp.amemaru.lostconnection.item.CrystalFruitItem;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.c2s.MarketActionC2S;
import jp.amemaru.lostconnection.network.c2s.MarketBarterC2S;
import jp.amemaru.lostconnection.network.c2s.MarketQueryC2S;
import jp.amemaru.lostconnection.network.s2c.MarketMineS2C;
import jp.amemaru.lostconnection.network.s2c.MarketPageS2C;
import jp.amemaru.lostconnection.network.s2c.MarketPriceS2C;
import jp.amemaru.lostconnection.network.s2c.MarketStallsS2C;
import jp.amemaru.lostconnection.network.s2c.MarketValueS2C;
import jp.amemaru.lostconnection.network.s2c.OpenMarketS2C;
import jp.amemaru.lostconnection.player.StatType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * 取引所の画面（Phase 6。Phase 0-A 20章【確定】「名前での検索、カテゴリ別の一覧、価格順、相場と最近の取引価格、自分の出品と売上の履歴」）。
 * 市場の手帳・市場監督の小屋・露店（区画）から開く。
 *
 * <p>12月5日のご要望「GUI はタルコフのフリーマーケットを参考にする」【補完】：左に分類の木（件数つき。選んだ分類の細かい分けが開く）、
 * 上に名前の検索と「絞りこみ」（通貨・値段・レアリティ・役職・ステータス）、真ん中に出品の表（品物・売り手・値段（交換なら求める品）・
 * 期限。見出しを押すと並びが変わる）と、行ごとの「買う」。「ほしい物」（☆で足す）は、その品の出品だけを見る。出品は、ノットで売るか、
 * 品物と交換（求める品3つまで）を選ぶ。</p>
 *
 * <ul>
 *   <li>さがす：名前（自分の言葉の名前で探し、合う品のIDをサーバーに送る）・分類の木・絞りこみ・並び。行の「買う」→ 確かめ</li>
 *   <li>ほしい物：☆を付けた品の出品だけ。左の一覧で品をえらぶと、その品だけ</li>
 *   <li>出品する：持ち物から品を選び、数と、ノットの1個の値段（相場の50〜200%）か、求める品（相場の合計が、出す品の相場の50〜200%）</li>
 *   <li>出品中：自分の出品と期限。取り消す（品は持ち物へ）</li>
 *   <li>売上と履歴：まだ受け取っていない売上と、交換で受け取る品を受け取る。最近の出品・売れた・買ったの記録</li>
 *   <li>露店：区画の一覧。市場監督の小屋では、借りる・延ばす・名前を変える・返す</li>
 *   <li>露店から開いたときは、その露店の品だけ（直接買うと、売り手の手数料が半分）</li>
 * </ul>
 */
public class MarketScreen extends Screen {
    private static final int PANEL_WIDTH = 420;
    /** 画面の高さ（GUIの倍率2で、高さ480の窓（240）に収める） */
    private static final int PANEL_HEIGHT = 238;
    /** 出品中・売上と履歴・露店の行 */
    private static final int ROW = 18;
    private static final int ROWS = 7;
    private static final int LIST_TOP = 58;
    /** さがす・ほしい物の表（左に木、右に表） */
    private static final int TREE_X0 = 8;
    private static final int TREE_X1 = 110;
    private static final int TABLE_X0 = 114;
    private static final int TABLE_X1 = 410;
    private static final int TABLE_HEAD = 60;
    private static final int TABLE_TOP = 71;
    private static final int TROW = 16;
    private static final int TROWS = 7;
    private static final int TREE_LINE = 11;
    /** 表の列（TABLE_X0 から） */
    private static final int COL_STAR = 2;
    private static final int COL_ICON = 11;
    private static final int COL_NAME = 29;
    private static final int COL_SELLER = 136;
    private static final int COL_PRICE = 190;
    private static final int COL_EXPIRY = 256;
    private static final int COL_BUY = 272;
    private static final int BUY_W = 24;
    private static final int BUTTON_Y = PANEL_HEIGHT - 22;
    private static final int STATUS_Y = PANEL_HEIGHT - 34;
    /** 出品する：持ち物の枠の上の端 */
    private static final int GRID_Y = 50;
    /** 出品する：右の欄の左の端 */
    private static final int SELL_X = 186;

    /** タブ（12月5日：ほしい物を足した） */
    private enum Tab { BROWSE, WISH, SELL, MINE, HISTORY, STALLS }

    /** 上の段に並べるタブ（出品するは右のはしの「＋ 出品する」） */
    private static final Tab[] TOP_TABS = {Tab.BROWSE, Tab.WISH, Tab.MINE, Tab.HISTORY, Tab.STALLS};

    private final MarketService.Mode mode;
    private final int stall;
    private final boolean open;
    private final int openDay;
    private final int today;

    private Tab tab = Tab.BROWSE;
    // ---- さがす・ほしい物
    private String query = "";
    private int node;
    private MarketService.Sort sort = MarketService.Sort.CHEAP;
    private int page;
    private boolean filterOpen;
    private MarketService.Currency currency = MarketService.Currency.ALL;
    private String minText = "";
    private String maxText = "";
    private int rarityMask;
    private int job = -1;
    private int stat = -1;
    private String statText = "";
    @Nullable
    private String wishItem;
    private long selectedId = -1;
    private boolean confirming;
    // ---- 出品する
    private int sellSlot = -1;
    private int sellCount = 1;
    private String priceText = "";
    private boolean sellBarter;
    private final List<ResourceLocation> needItems = new ArrayList<>();
    private final List<String> needCounts = new ArrayList<>();
    private String needQuery = "";
    private int needScroll;
    private boolean valueDirty;
    private int valueWait;
    // ---- 出品中・売上と履歴・露店
    private long mineSelected = -1;
    private int historyPage;
    private int stallPage;
    private int stallSelected = -1;
    private String stallName = "";
    @Nullable
    private Component status;
    private boolean statusOk;
    private int seenVersion = -1;
    private int seenPriceSlot = -2;

    private int left;
    private int top;
    private final List<Button> tabButtons = new ArrayList<>();
    private final List<EditBox> boxes = new ArrayList<>();
    @Nullable
    private EditBox search;
    @Nullable
    private EditBox priceBox;
    @Nullable
    private EditBox nameBox;
    @Nullable
    private EditBox needSearch;
    @Nullable
    private Button actionButton;
    @Nullable
    private Button secondButton;
    @Nullable
    private Button thirdButton;
    @Nullable
    private Button fourthButton;
    @Nullable
    private Button prevButton;
    @Nullable
    private Button nextButton;

    public MarketScreen(OpenMarketS2C message) {
        super(Component.translatable("screen.amemaru.market.title_notebook"));
        this.mode = message.mode();
        this.stall = message.stall();
        this.open = message.open();
        this.openDay = message.openDay();
        this.today = message.today();
        if (mode == MarketService.Mode.BOOTH) {
            tab = Tab.BROWSE;
        }
    }

    // ---------------------------------------------------------------- 結果

    /** サーバーからの結果。うまくいったら、今のタブの中身を取り直す。 */
    public void showResult(Component message, boolean ok) {
        status = message;
        statusOk = ok;
        if (ok) {
            confirming = false;
            if (tab == Tab.SELL) {
                sellSlot = -1;
                priceText = "";
                needItems.clear();
                needCounts.clear();
                ClientMarket.setPrice(null);
                ClientMarket.setValue(null);
            }
            request();
            if (tab == Tab.SELL || tab == Tab.STALLS) {
                ModNetwork.sendToServer(MarketActionC2S.of(MarketActionC2S.Action.MINE));
            }
            rebuildWidgets();
        }
    }

    // ---------------------------------------------------------------- 組み立て

    @Override
    protected void init() {
        left = (width - PANEL_WIDTH) / 2;
        top = (height - PANEL_HEIGHT) / 2;
        tabButtons.clear();
        boxes.clear();
        search = priceBox = nameBox = needSearch = null;
        actionButton = secondButton = thirdButton = fourthButton = prevButton = nextButton = null;

        addRenderableWidget(new CrystalButton(left + PANEL_WIDTH - 54, top + BUTTON_Y, 42, 16,
                Component.translatable("screen.amemaru.status.close"), b -> onClose()));
        if (!open) {
            return;
        }
        if (mode != MarketService.Mode.STALL) {
            int x = left + 12;
            for (Tab t : TOP_TABS) {
                int w = t == Tab.HISTORY ? 66 : 54;
                Button button = addRenderableWidget(new CrystalButton(x, top + 22, w, 14,
                        Component.translatable("screen.amemaru.market.tab." + t.name().toLowerCase(Locale.ROOT)), b -> switchTab(t)));
                tabButtons.add(button);
                x += w + 2;
            }
            Button sell = addRenderableWidget(new CrystalButton(left + PANEL_WIDTH - 84, top + 22, 72, 14,
                    Component.translatable("screen.amemaru.market.add_offer"), b -> switchTab(Tab.SELL)));
            tabButtons.add(sell);
        }
        switch (tab) {
            case BROWSE, WISH -> initBrowse();
            case SELL -> initSell();
            case MINE -> initMine();
            case HISTORY -> initHistory();
            case STALLS -> initStalls();
        }
        if (seenVersion < 0) {
            request();
            if (mode != MarketService.Mode.STALL) {
                ModNetwork.sendToServer(MarketActionC2S.of(MarketActionC2S.Action.MINE));
            }
            seenVersion = 0;
        }
        updateButtons();
    }

    private <T extends EditBox> T box(T box) {
        boxes.add(box);
        return addRenderableWidget(box);
    }

    /** 自動の確認の写真で、タブを変える（0：さがす・1：出品する・2：出品中・3：売上と履歴・4：露店・5：ほしい物）。 */
    public void ciTab(int index) {
        Tab[] order = {Tab.BROWSE, Tab.SELL, Tab.MINE, Tab.HISTORY, Tab.STALLS, Tab.WISH};
        switchTab(order[Math.floorMod(index, order.length)]);
    }

    private void switchTab(Tab next) {
        if (tab == next) {
            return;
        }
        tab = next;
        confirming = false;
        filterOpen = false;
        status = null;
        selectedId = -1;
        mineSelected = -1;
        page = 0;
        rebuildWidgets();
        request();
    }

    /** 今のタブの中身をサーバーに頼む。 */
    private void request() {
        switch (tab) {
            case BROWSE, WISH -> sendQuery();
            case SELL, MINE, HISTORY -> ModNetwork.sendToServer(MarketActionC2S.of(MarketActionC2S.Action.MINE));
            case STALLS -> ModNetwork.sendToServer(MarketActionC2S.of(MarketActionC2S.Action.STALLS));
        }
    }

    private static long parse(String text) {
        if (text == null || text.isBlank()) {
            return 0L;
        }
        try {
            return Math.max(0L, Long.parseLong(text.strip()));
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    private static double parseDouble(String text) {
        if (text == null || text.isBlank()) {
            return 0.0;
        }
        try {
            double v = Double.parseDouble(text.strip());
            return Double.isFinite(v) ? v : 0.0;
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private void sendQuery() {
        List<ResourceLocation> ids = new ArrayList<>();
        String text = query;
        if (tab == Tab.WISH && wishItem != null) {
            ResourceLocation id = ResourceLocation.tryParse(wishItem);
            if (id != null) {
                ids.add(id);
                text = "#wish";
            }
        } else if (!query.isBlank()) {
            String q = query.toLowerCase(Locale.ROOT).strip();
            for (Item item : BuiltInRegistries.ITEM) {
                String name = new ItemStack(item).getHoverName().getString().toLowerCase(Locale.ROOT);
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
                if (name.contains(q) || id.getPath().contains(q)) {
                    ids.add(id);
                    if (ids.size() >= MarketService.MAX_SEARCH_IDS) {
                        break;
                    }
                }
            }
        }
        MarketService.Node n = MarketService.TREE.get(Mth.clamp(node, 0, MarketService.TREE.size() - 1));
        String jobId = job >= 0 && job < MarketService.COMBAT_JOBS.size() ? "amemaru:" + MarketService.COMBAT_JOBS.get(job) : "";
        int stallFilter = mode == MarketService.Mode.STALL ? stall : 0;
        ModNetwork.sendToServer(new MarketQueryC2S(stallFilter, n.category().ordinal(), n.sub(), currency.ordinal(), parse(minText),
                parse(maxText), rarityMask, jobId, stat, parseDouble(statText), tab == Tab.WISH, sort.ordinal(), page, TROWS, text, ids));
    }

    /** 絞りこみを変えたとき：1ページ目から取り直す。 */
    private void refilter() {
        page = 0;
        selectedId = -1;
        sendQuery();
    }

    private int activeFilters() {
        int n = 0;
        if (currency != MarketService.Currency.ALL) {
            n++;
        }
        if (parse(minText) > 0 || parse(maxText) > 0) {
            n++;
        }
        if (rarityMask != 0) {
            n++;
        }
        if (job >= 0) {
            n++;
        }
        if (stat >= 0) {
            n++;
        }
        return n;
    }

    private void initBrowse() {
        int y = top + 42;
        search = box(new EditBox(font, left + TABLE_X0, y, 120, 14, Component.translatable("screen.amemaru.market.search")));
        search.setMaxLength(32);
        search.setValue(query);
        search.setResponder(text -> {
            if (!text.equals(query)) {
                query = text;
                if (tab == Tab.WISH) {
                    wishItem = null;
                }
                refilter();
            }
        });
        int n = activeFilters();
        addRenderableWidget(new CrystalButton(left + TABLE_X0 + 124, y, 72, 14, n > 0
                ? Component.translatable("screen.amemaru.market.filter_on", n) : Component.translatable("screen.amemaru.market.filter"), b -> {
                    filterOpen = !filterOpen;
                    rebuildWidgets();
                }));
        addRenderableWidget(new CrystalButton(left + TABLE_X0 + 200, y, TABLE_X1 - TABLE_X0 - 200, 14, sortLabel(), b -> {
            sort = MarketService.Sort.values()[(sort.ordinal() + 1) % MarketService.Sort.values().length];
            b.setMessage(sortLabel());
            refilter();
        }));
        int arrowsY = top + TABLE_TOP + TROWS * TROW + 2;
        prevButton = addRenderableWidget(new CrystalButton(left + TABLE_X1 - 46, arrowsY, 20, 12, Component.literal("<"), b -> {
            page = Math.max(0, page - 1);
            selectedId = -1;
            sendQuery();
        }));
        nextButton = addRenderableWidget(new CrystalButton(left + TABLE_X1 - 22, arrowsY, 20, 12, Component.literal(">"), b -> {
            page++;
            selectedId = -1;
            sendQuery();
        }));
        if (filterOpen && !confirming) {
            int fx = left + TABLE_X0 + 60;
            EditBox min = box(new EditBox(font, fx + 58, top + 80, 52, 12, Component.translatable("screen.amemaru.market.filter.price")));
            min.setMaxLength(10);
            min.setFilter(t -> t.isEmpty() || t.chars().allMatch(Character::isDigit));
            min.setValue(minText);
            min.setResponder(t -> {
                if (!t.equals(minText)) {
                    minText = t;
                    refilter();
                }
            });
            EditBox max = box(new EditBox(font, fx + 124, top + 80, 52, 12, Component.translatable("screen.amemaru.market.filter.price")));
            max.setMaxLength(10);
            max.setFilter(t -> t.isEmpty() || t.chars().allMatch(Character::isDigit));
            max.setValue(maxText);
            max.setResponder(t -> {
                if (!t.equals(maxText)) {
                    maxText = t;
                    refilter();
                }
            });
            EditBox statMin = box(new EditBox(font, fx + 142, top + 146, 40, 12, Component.translatable("screen.amemaru.market.filter.stat")));
            statMin.setMaxLength(6);
            statMin.setFilter(t -> t.isEmpty() || t.matches("[0-9]*\\.?[0-9]*"));
            statMin.setValue(statText);
            statMin.setResponder(t -> {
                if (!t.equals(statText)) {
                    statText = t;
                    if (stat >= 0) {
                        refilter();
                    }
                }
            });
        }
        if (confirming) {
            actionButton = addRenderableWidget(new CrystalButton(left + PANEL_WIDTH / 2 - 64, top + 160, 60, 16,
                    Component.translatable("screen.amemaru.market.yes"), b -> buySelected()));
            secondButton = addRenderableWidget(new CrystalButton(left + PANEL_WIDTH / 2 + 4, top + 160, 60, 16,
                    Component.translatable("screen.amemaru.market.no"), b -> {
                        confirming = false;
                        rebuildWidgets();
                    }));
        }
    }

    private void initSell() {
        int x = left + SELL_X;
        addRenderableWidget(new CrystalButton(x, top + 64, 18, 14, Component.literal("-"), b -> addCount(-1)));
        addRenderableWidget(new CrystalButton(x + 56, top + 64, 18, 14, Component.literal("+"), b -> addCount(1)));
        addRenderableWidget(new CrystalButton(x + 78, top + 64, 34, 14, Component.translatable("screen.amemaru.market.sell.all"), b -> {
            ItemStack stack = slotStack(sellSlot);
            sellCount = stack.isEmpty() ? 1 : stack.getCount();
            valueDirty = true;
        }));
        Button knots = addRenderableWidget(new CrystalButton(x, top + 82, 80, 14, Component.translatable("screen.amemaru.market.sell.mode_knots"),
                b -> {
                    sellBarter = false;
                    rebuildWidgets();
                }));
        knots.active = sellBarter;
        Button barter = addRenderableWidget(new CrystalButton(x + 84, top + 82, 80, 14,
                Component.translatable("screen.amemaru.market.sell.mode_barter"), b -> {
                    sellBarter = true;
                    valueDirty = true;
                    rebuildWidgets();
                }));
        barter.active = !sellBarter;
        if (!sellBarter) {
            priceBox = box(new EditBox(font, x + 66, top + 122, 70, 14, Component.translatable("screen.amemaru.market.sell.price")));
            priceBox.setMaxLength(12);
            priceBox.setFilter(text -> text.isEmpty() || text.chars().allMatch(Character::isDigit));
            priceBox.setValue(priceText);
            priceBox.setResponder(text -> priceText = text);
            addRenderableWidget(new CrystalButton(x + 140, top + 122, 38, 14, Component.translatable("screen.amemaru.market.sell.reset"), b -> {
                MarketPriceS2C info = ClientMarket.price();
                if (info != null && info.slot() == sellSlot && info.reference() > 0) {
                    priceText = Long.toString(info.reference());
                    if (priceBox != null) {
                        priceBox.setValue(priceText);
                    }
                }
            }));
        } else {
            for (int i = 0; i < needItems.size(); i++) {
                final int index = i;
                EditBox count = box(new EditBox(font, x + 128, top + 113 + i * 16, 34, 12, Component.translatable("screen.amemaru.market.sell.need_count")));
                count.setMaxLength(3);
                count.setFilter(t -> t.isEmpty() || t.chars().allMatch(Character::isDigit));
                count.setValue(needCounts.get(i));
                count.setResponder(t -> {
                    if (index < needCounts.size() && !t.equals(needCounts.get(index))) {
                        needCounts.set(index, t);
                        valueDirty = true;
                    }
                });
                addRenderableWidget(new CrystalButton(x + 166, top + 112 + i * 16, 14, 14, Component.literal("×"), b -> {
                    if (index < needItems.size()) {
                        needItems.remove(index);
                        needCounts.remove(index);
                        valueDirty = true;
                        rebuildWidgets();
                    }
                }));
            }
            needSearch = box(new EditBox(font, left + 12, top + 132, 162, 14, Component.translatable("screen.amemaru.market.sell.need_search")));
            needSearch.setMaxLength(32);
            needSearch.setValue(needQuery);
            needSearch.setResponder(t -> {
                needQuery = t;
                needScroll = 0;
            });
        }
        actionButton = addRenderableWidget(new CrystalButton(left + 12, top + BUTTON_Y, 90, 16,
                Component.translatable("screen.amemaru.market.sell.button"), b -> listSelected()));
    }

    private void initMine() {
        actionButton = addRenderableWidget(new CrystalButton(left + 12, top + BUTTON_Y, 90, 16,
                Component.translatable("screen.amemaru.market.mine.cancel"), b -> {
                    if (mineSelected >= 0) {
                        ModNetwork.sendToServer(new MarketActionC2S(MarketActionC2S.Action.CANCEL, mineSelected, 0, 0, 0, 0, "", List.of()));
                    }
                }));
    }

    private void initHistory() {
        actionButton = addRenderableWidget(new CrystalButton(left + PANEL_WIDTH - 92, top + 40, 80, 14,
                Component.translatable("screen.amemaru.market.history.collect"),
                b -> ModNetwork.sendToServer(MarketActionC2S.of(MarketActionC2S.Action.COLLECT))));
        int arrowsY = top + LIST_TOP + ROWS * ROW + 2;
        prevButton = addRenderableWidget(new CrystalButton(left + PANEL_WIDTH - 62, arrowsY, 20, 12, Component.literal("<"),
                b -> historyPage = Math.max(0, historyPage - 1)));
        nextButton = addRenderableWidget(new CrystalButton(left + PANEL_WIDTH - 36, arrowsY, 20, 12, Component.literal(">"),
                b -> historyPage++));
    }

    private void initStalls() {
        int arrowsY = top + LIST_TOP + ROWS * ROW + 2;
        prevButton = addRenderableWidget(new CrystalButton(left + PANEL_WIDTH - 62, arrowsY, 20, 12, Component.literal("<"),
                b -> stallPage = Math.max(0, stallPage - 1)));
        nextButton = addRenderableWidget(new CrystalButton(left + PANEL_WIDTH - 36, arrowsY, 20, 12, Component.literal(">"),
                b -> stallPage++));
        if (mode != MarketService.Mode.BOOTH) {
            return;
        }
        nameBox = box(new EditBox(font, left + 12, top + 40, 120, 14, Component.translatable("screen.amemaru.market.stalls.name")));
        nameBox.setMaxLength(16);
        nameBox.setValue(stallName);
        nameBox.setResponder(text -> stallName = text);
        MarketStallsS2C stalls = ClientMarket.stalls();
        actionButton = addRenderableWidget(new CrystalButton(left + 12, top + BUTTON_Y, 120, 16,
                Component.translatable("screen.amemaru.market.stalls.rent", knots(stalls.rentPrice()), stalls.rentDays()), b -> {
                    if (stallSelected > 0) {
                        ModNetwork.sendToServer(new MarketActionC2S(MarketActionC2S.Action.RENT, 0, stallSelected, 0, 0, 0, stallName, List.of()));
                    }
                }));
        secondButton = addRenderableWidget(new CrystalButton(left + 136, top + 40, 54, 14, Component.translatable("screen.amemaru.market.stalls.rename"),
                b -> ModNetwork.sendToServer(new MarketActionC2S(MarketActionC2S.Action.RENAME, 0, 0, 0, 0, 0, stallName, List.of()))));
        thirdButton = addRenderableWidget(new CrystalButton(left + 194, top + 40, 54, 14, Component.translatable("screen.amemaru.market.stalls.extend"),
                b -> ModNetwork.sendToServer(MarketActionC2S.of(MarketActionC2S.Action.EXTEND))));
        fourthButton = addRenderableWidget(new CrystalButton(left + 252, top + 40, 60, 14, Component.translatable("screen.amemaru.market.stalls.release"),
                b -> ModNetwork.sendToServer(MarketActionC2S.of(MarketActionC2S.Action.RELEASE))));
        // Phase 6 その3：区画を増やす寄付（フィンが寄付を募る。目標に届いた次の朝に 12 → 20 区画）
        addRenderableWidget(new CrystalButton(left + 136, top + BUTTON_Y, 104, 16, Component.translatable("screen.amemaru.market.stalls.donation"),
                b -> jp.amemaru.lostconnection.client.ClientGuild.send("donation_open")));
    }

    // ---------------------------------------------------------------- 操作

    private Component sortLabel() {
        return Component.translatable("screen.amemaru.market.sort_by",
                Component.translatable("screen.amemaru.market.sort." + sort.name().toLowerCase(Locale.ROOT)));
    }

    @Nullable
    private MarketPageS2C.Row selectedRow() {
        MarketPageS2C data = ClientMarket.page();
        if (data == null || selectedId < 0) {
            return null;
        }
        for (MarketPageS2C.Row row : data.rows()) {
            if (row.id() == selectedId) {
                return row;
            }
        }
        return null;
    }

    private void buySelected() {
        MarketPageS2C.Row row = selectedRow();
        if (row != null && !row.mine()) {
            ModNetwork.sendToServer(new MarketActionC2S(MarketActionC2S.Action.BUY, row.id(), mode == MarketService.Mode.STALL ? stall : 0,
                    0, 0, row.unitPrice(), "", List.of()));
        }
    }

    private ItemStack slotStack(int slot) {
        if (minecraft == null || minecraft.player == null || slot < 0) {
            return ItemStack.EMPTY;
        }
        Inventory inventory = minecraft.player.getInventory();
        return slot < inventory.items.size() ? inventory.items.get(slot) : ItemStack.EMPTY;
    }

    /** 持ち物にある、交換に出せる形のその品の数（サーバーの MarketService.barterCount と同じ数え方）。 */
    private int have(Item item) {
        if (minecraft == null || minecraft.player == null) {
            return 0;
        }
        int count = 0;
        for (ItemStack stack : minecraft.player.getInventory().items) {
            if (!stack.isEmpty() && stack.is(item) && !stack.hasCustomHoverName()) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private boolean canPay(MarketPageS2C.Row row) {
        if (row.isBarter()) {
            for (MarketData.Need need : row.barter()) {
                if (have(need.itemType()) < need.count()) {
                    return false;
                }
            }
            return true;
        }
        return row.total() <= ClientPlayerState.get().knots();
    }

    private void addCount(int delta) {
        ItemStack stack = slotStack(sellSlot);
        sellCount = Mth.clamp(sellCount + delta, 1, Math.max(1, stack.getCount()));
        valueDirty = true;
    }

    private List<MarketData.Need> draftNeeds() {
        List<MarketData.Need> out = new ArrayList<>();
        for (int i = 0; i < needItems.size(); i++) {
            int count = (int) Math.min(MarketService.MAX_NEED_COUNT, parse(needCounts.get(i)));
            out.add(new MarketData.Need(needItems.get(i), Math.max(0, count)));
        }
        return out;
    }

    private void listSelected() {
        ItemStack stack = slotStack(sellSlot);
        MarketPriceS2C info = ClientMarket.price();
        if (stack.isEmpty() || info == null || info.slot() != sellSlot || !info.problem().isEmpty()) {
            return;
        }
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        int count = Math.min(sellCount, stack.getCount());
        if (sellBarter) {
            ModNetwork.sendToServer(new MarketBarterC2S(false, sellSlot, count, id, draftNeeds()));
        } else {
            ModNetwork.sendToServer(new MarketActionC2S(MarketActionC2S.Action.LIST, 0, sellSlot, count, 0, parse(priceText), id, List.of()));
        }
    }

    /** 交換で求められそうな品（このModの品で、装備・アクセサリー・結晶果でないもの。相場がないものはサーバーが断る）。 */
    private List<Item> needCandidates() {
        List<Item> out = new ArrayList<>();
        String q = needQuery.toLowerCase(Locale.ROOT).strip();
        if (q.isEmpty()) {
            return out;
        }
        ItemStack selling = slotStack(sellSlot);
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (!"amemaru".equals(id.getNamespace()) || item instanceof GearItem || item instanceof AccessoryItem
                    || item instanceof CrystalFruitItem || needItems.contains(id) || !selling.isEmpty() && selling.is(item)) {
                continue;
            }
            String name = new ItemStack(item).getHoverName().getString().toLowerCase(Locale.ROOT);
            if (name.contains(q) || id.getPath().contains(q)) {
                out.add(item);
                if (out.size() >= 64) {
                    break;
                }
            }
        }
        return out;
    }

    private void updateButtons() {
        for (int i = 0; i < tabButtons.size(); i++) {
            Tab t = i < TOP_TABS.length ? TOP_TABS[i] : Tab.SELL;
            tabButtons.get(i).active = t != tab;
        }
        MarketPageS2C data = ClientMarket.page();
        switch (tab) {
            case BROWSE, WISH -> {
                if (prevButton != null && nextButton != null) {
                    int pages = data == null ? 1 : data.pages();
                    page = data == null ? page : Math.min(page, data.pages() - 1);
                    prevButton.visible = nextButton.visible = pages > 1 && !confirming;
                    prevButton.active = page > 0;
                    nextButton.active = page < pages - 1;
                }
                if (actionButton != null && confirming) {
                    MarketPageS2C.Row row = selectedRow();
                    actionButton.active = row != null && !row.mine() && canPay(row);
                }
            }
            case SELL -> {
                if (actionButton != null) {
                    MarketPriceS2C info = ClientMarket.price();
                    boolean ready = info != null && info.slot() == sellSlot && info.problem().isEmpty() && info.listings() < info.limit()
                            && !slotStack(sellSlot).isEmpty();
                    if (sellBarter) {
                        MarketValueS2C value = ClientMarket.value();
                        actionButton.active = ready && !needItems.isEmpty() && value != null && value.slot() == sellSlot
                                && value.problem().isEmpty() && value.value() >= value.min() && value.value() <= value.max() && !valueDirty;
                    } else {
                        long price = parse(priceText);
                        actionButton.active = ready && price >= info.min() && price <= info.max();
                    }
                }
            }
            case MINE -> {
                if (actionButton != null) {
                    actionButton.active = mineSelected >= 0;
                }
            }
            case HISTORY -> {
                MarketMineS2C mine = ClientMarket.mine();
                if (actionButton != null) {
                    actionButton.active = mine != null && (mine.proceeds() > 0 || !mine.owed().isEmpty());
                }
                if (prevButton != null && nextButton != null) {
                    int pages = mine == null ? 1 : Math.max(1, (mine.history().size() + ROWS - 1) / ROWS);
                    historyPage = Mth.clamp(historyPage, 0, pages - 1);
                    prevButton.visible = nextButton.visible = pages > 1;
                    prevButton.active = historyPage > 0;
                    nextButton.active = historyPage < pages - 1;
                }
            }
            case STALLS -> {
                MarketStallsS2C stalls = ClientMarket.stalls();
                int pages = Math.max(1, (stalls.stalls().size() + ROWS - 1) / ROWS);
                stallPage = Mth.clamp(stallPage, 0, pages - 1);
                if (prevButton != null && nextButton != null) {
                    prevButton.visible = nextButton.visible = pages > 1;
                    prevButton.active = stallPage > 0;
                    nextButton.active = stallPage < pages - 1;
                }
                MarketStallsS2C.View mine = myStall();
                if (actionButton != null) {
                    MarketStallsS2C.View chosen = ClientMarket.stall(stallSelected);
                    actionButton.active = mine == null && chosen != null && chosen.active() && chosen.owner() == null
                            && ClientPlayerState.get().knots() >= stalls.rentPrice();
                }
                if (secondButton != null) {
                    secondButton.active = mine != null && !stallName.isBlank();
                }
                if (thirdButton != null) {
                    thirdButton.active = mine != null && mine.lastDay() - stalls.today() + 1 < stalls.rentDays();
                }
                if (fourthButton != null) {
                    fourthButton.active = mine != null;
                }
            }
        }
    }

    @Nullable
    private MarketStallsS2C.View myStall() {
        if (minecraft == null || minecraft.player == null) {
            return null;
        }
        UUID self = minecraft.player.getUUID();
        for (MarketStallsS2C.View view : ClientMarket.stalls().stalls()) {
            if (self.equals(view.owner())) {
                return view;
            }
        }
        return null;
    }

    /** 分類の木の、いま見えている行（大きい分類はいつも、細かい分けは選んでいる分類のものだけ）。 */
    private List<Integer> visibleNodes() {
        List<Integer> out = new ArrayList<>();
        MarketService.Node chosen = MarketService.TREE.get(Mth.clamp(node, 0, MarketService.TREE.size() - 1));
        for (int i = 0; i < MarketService.TREE.size(); i++) {
            MarketService.Node n = MarketService.TREE.get(i);
            if (n.depth() == 0 || n.category() == chosen.category() && chosen.category() != MarketService.Category.ALL) {
                out.add(i);
            }
        }
        return out;
    }

    // ---------------------------------------------------------------- マウス

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && open && !confirming) {
            switch (tab) {
                case BROWSE, WISH -> {
                    if (filterOpen && clickFilter(mouseX, mouseY)) {
                        return true;
                    }
                    if (filterOpen && over(mouseX, mouseY, left + TABLE_X0 + 60, top + 58, TABLE_X1 - TABLE_X0 - 60, 122)) {
                        return super.mouseClicked(mouseX, mouseY, button);
                    }
                    if (clickLeftPanel(mouseX, mouseY) || clickTable(mouseX, mouseY)) {
                        return true;
                    }
                }
                case SELL -> {
                    int slot = inventorySlotAt(mouseX, mouseY);
                    if (slot >= 0 && !slotStack(slot).isEmpty()) {
                        sellSlot = slot;
                        sellCount = slotStack(slot).getCount();
                        priceText = "";
                        if (priceBox != null) {
                            priceBox.setValue("");
                        }
                        ClientMarket.setPrice(null);
                        ClientMarket.setValue(null);
                        valueDirty = true;
                        ModNetwork.sendToServer(new MarketActionC2S(MarketActionC2S.Action.PRICE, 0, slot, 0, 0, 0, "", List.of()));
                        return true;
                    }
                    if (sellBarter && clickNeedCandidate(mouseX, mouseY)) {
                        return true;
                    }
                }
                case MINE -> {
                    MarketMineS2C mine = ClientMarket.mine();
                    int x0 = left + 12;
                    int x1 = left + PANEL_WIDTH - 12;
                    int y = top + LIST_TOP;
                    if (mine != null) {
                        for (int i = 0; i < Math.min(ROWS, mine.listings().size()); i++) {
                            if (mouseX >= x0 && mouseX < x1 && mouseY >= y && mouseY < y + ROW - 2) {
                                mineSelected = mine.listings().get(i).id();
                                updateButtons();
                                return true;
                            }
                            y += ROW;
                        }
                    }
                }
                case STALLS -> {
                    int x0 = left + 12;
                    int x1 = left + PANEL_WIDTH - 12;
                    int y = top + LIST_TOP;
                    List<MarketStallsS2C.View> views = ClientMarket.stalls().stalls();
                    for (int i = stallPage * ROWS; i < Math.min(views.size(), (stallPage + 1) * ROWS); i++) {
                        if (mouseX >= x0 && mouseX < x1 && mouseY >= y && mouseY < y + ROW - 2) {
                            stallSelected = views.get(i).num();
                            updateButtons();
                            return true;
                        }
                        y += ROW;
                    }
                }
                default -> {
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** 左の欄：さがすは分類の木、ほしい物は品の一覧（右のはしの×ではずす）。 */
    private boolean clickLeftPanel(double mouseX, double mouseY) {
        int x0 = left + TREE_X0;
        int x1 = left + TREE_X1;
        int y = top + 42;
        if (tab == Tab.WISH) {
            MarketPageS2C data = ClientMarket.page();
            List<String> wishes = data == null ? List.of() : data.wishes();
            if (over(mouseX, mouseY, x0, y, x1 - x0, TREE_LINE)) {
                wishItem = null;
                refilter();
                return true;
            }
            y += TREE_LINE + 2;
            for (int i = 0; i < Math.min(wishes.size(), 8); i++) {
                if (over(mouseX, mouseY, x1 - 10, y, 10, 16)) {
                    ModNetwork.sendToServer(new MarketActionC2S(MarketActionC2S.Action.WISH, 0, 0, 0, 0, 0, wishes.get(i), List.of()));
                    if (wishes.get(i).equals(wishItem)) {
                        wishItem = null;
                    }
                    return true;
                }
                if (over(mouseX, mouseY, x0, y, x1 - x0, 16)) {
                    wishItem = wishes.get(i);
                    query = "";
                    if (search != null) {
                        search.setValue("");
                    }
                    refilter();
                    return true;
                }
                y += 17;
            }
            return false;
        }
        for (int index : visibleNodes()) {
            if (over(mouseX, mouseY, x0, y, x1 - x0, TREE_LINE)) {
                node = index;
                refilter();
                return true;
            }
            y += TREE_LINE;
        }
        return false;
    }

    /** 表：☆（ほしい物）・行（えらぶ）・買う。見出しの「品物」「値段」「期限」は並びを変える。 */
    private boolean clickTable(double mouseX, double mouseY) {
        int x0 = left + TABLE_X0;
        if (over(mouseX, mouseY, x0, top + TABLE_HEAD, TABLE_X1 - TABLE_X0, 10)) {
            double rel = mouseX - x0;
            MarketService.Sort next = sort;
            if (rel >= COL_PRICE && rel < COL_EXPIRY) {
                next = sort == MarketService.Sort.CHEAP ? MarketService.Sort.EXPENSIVE : MarketService.Sort.CHEAP;
            } else if (rel >= COL_EXPIRY && rel < COL_BUY) {
                next = MarketService.Sort.EXPIRING;
            } else if (rel >= COL_NAME && rel < COL_SELLER) {
                next = MarketService.Sort.NEWEST;
            }
            if (next != sort) {
                sort = next;
                rebuildWidgets();
                refilter();
            }
            return true;
        }
        MarketPageS2C data = ClientMarket.page();
        if (data == null) {
            return false;
        }
        int y = top + TABLE_TOP;
        for (MarketPageS2C.Row row : data.rows()) {
            if (over(mouseX, mouseY, x0, y, TABLE_X1 - TABLE_X0, TROW - 1)) {
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(row.item().getItem());
                if (mouseX < x0 + COL_ICON) {
                    ModNetwork.sendToServer(new MarketActionC2S(MarketActionC2S.Action.WISH, 0, 0, 0, 0, 0, id.toString(), List.of()));
                    return true;
                }
                selectedId = row.id();
                if (mouseX >= x0 + COL_BUY && !row.mine()) {
                    confirming = true;
                    filterOpen = false;
                    rebuildWidgets();
                }
                updateButtons();
                return true;
            }
            y += TROW;
        }
        return false;
    }

    /** 絞りこみの欄の、通貨・レアリティ・役職・ステータス・元に戻す・閉じる。 */
    private boolean clickFilter(double mouseX, double mouseY) {
        int fx = left + TABLE_X0 + 60;
        int fy = top + 58;
        MarketService.Currency[] currencies = MarketService.Currency.values();
        for (int i = 0; i < currencies.length; i++) {
            if (over(mouseX, mouseY, fx + 58 + i * 52, fy + 6, 50, 11)) {
                currency = currencies[i];
                refilter();
                return true;
            }
        }
        Rarity[] rarities = Rarity.values();
        for (int i = 0; i < rarities.length; i++) {
            if (over(mouseX, mouseY, fx + 4 + i * 38, fy + 50, 36, 11)) {
                rarityMask ^= 1 << i;
                refilter();
                return true;
            }
        }
        if (over(mouseX, mouseY, fx + 58, fy + 68, 80, 11)) {
            job = job + 1 >= MarketService.COMBAT_JOBS.size() ? -1 : job + 1;
            refilter();
            return true;
        }
        if (over(mouseX, mouseY, fx + 58, fy + 88, 80, 11)) {
            stat = stat + 1 >= StatType.values().length ? -1 : stat + 1;
            refilter();
            return true;
        }
        if (over(mouseX, mouseY, fx + 4, fy + 106, 60, 11)) {
            currency = MarketService.Currency.ALL;
            minText = maxText = statText = "";
            rarityMask = 0;
            job = stat = -1;
            rebuildWidgets();
            refilter();
            return true;
        }
        if (over(mouseX, mouseY, fx + 170, fy + 106, 60, 11)) {
            filterOpen = false;
            rebuildWidgets();
            return true;
        }
        return false;
    }

    /** 出品する（交換）：左下の候補をえらぶと、求める品に足す。 */
    private boolean clickNeedCandidate(double mouseX, double mouseY) {
        List<Item> candidates = needCandidates();
        int y = top + 150;
        for (int i = needScroll; i < Math.min(candidates.size(), needScroll + 5); i++) {
            if (over(mouseX, mouseY, left + 12, y, 162, 11)) {
                if (needItems.size() < MarketService.MAX_NEEDS) {
                    needItems.add(BuiltInRegistries.ITEM.getKey(candidates.get(i)));
                    needCounts.add("1");
                    valueDirty = true;
                    rebuildWidgets();
                }
                return true;
            }
            y += 12;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (tab == Tab.SELL && sellBarter && over(mouseX, mouseY, left + 12, top + 148, 162, 62)) {
            int max = Math.max(0, needCandidates().size() - 5);
            needScroll = Mth.clamp(needScroll - (int) Math.signum(delta), 0, max);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    /** 出品する：持ち物の枠（上3段が 9〜35、下の段が 0〜8）。 */
    private int inventorySlotAt(double mouseX, double mouseY) {
        int gx = left + 12;
        int gy = top + GRID_Y;
        for (int i = 0; i < 36; i++) {
            int[] at = slotXY(i, gx, gy);
            if (mouseX >= at[0] && mouseX < at[0] + 18 && mouseY >= at[1] && mouseY < at[1] + 18) {
                return i;
            }
        }
        return -1;
    }

    private static int[] slotXY(int slot, int gx, int gy) {
        if (slot < 9) {
            return new int[]{gx + slot * 18, gy + 3 * 18 + 4};
        }
        int row = (slot - 9) / 9;
        int col = (slot - 9) % 9;
        return new int[]{gx + col * 18, gy + row * 18};
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        for (EditBox box : boxes) {
            if (box.isFocused() && keyCode != 256) {
                return box.keyPressed(keyCode, scanCode, modifiers) || box.canConsumeInput() || super.keyPressed(keyCode, scanCode, modifiers);
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void tick() {
        super.tick();
        for (EditBox box : boxes) {
            box.tick();
        }
        if (ClientMarket.version() != seenVersion) {
            seenVersion = ClientMarket.version();
            MarketPriceS2C info = ClientMarket.price();
            if (tab == Tab.SELL && info != null && info.slot() == sellSlot && seenPriceSlot != sellSlot) {
                seenPriceSlot = sellSlot;
                if (priceText.isEmpty() && info.reference() > 0) {
                    priceText = Long.toString(info.reference());
                    if (priceBox != null) {
                        priceBox.setValue(priceText);
                    }
                }
            }
            if (info == null) {
                seenPriceSlot = -2;
            }
        }
        // 交換：求める品・数を変えたら、少し待ってから相場を聞き直す
        if (tab == Tab.SELL && sellBarter && valueDirty && ++valueWait >= 6) {
            valueWait = 0;
            valueDirty = false;
            if (sellSlot >= 0 && !needItems.isEmpty()) {
                ModNetwork.sendToServer(new MarketBarterC2S(true, sellSlot, sellCount, "", draftNeeds()));
            }
        }
        updateButtons();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---------------------------------------------------------------- 描く

    private static String knots(long value) {
        return String.format(Locale.ROOT, "%,d", value);
    }

    private static int nameColor(ItemStack stack) {
        TextColor color = stack.getHoverName().getStyle().getColor();
        return color == null ? UiStyle.TEXT : color.getValue();
    }

    private Component heading() {
        if (mode == MarketService.Mode.BOOTH) {
            return Component.translatable("screen.amemaru.market.title_booth");
        }
        if (mode == MarketService.Mode.STALL) {
            MarketStallsS2C.View view = ClientMarket.stall(stall);
            if (view == null || view.owner() == null) {
                return Component.translatable("screen.amemaru.market.title_stall_empty", stall);
            }
            String name = view.name().isBlank() ? view.ownerName() : view.name();
            return Component.translatable("screen.amemaru.market.title_stall", stall, name);
        }
        return title;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        UiStyle.panel(graphics, left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT);
        graphics.drawCenteredString(font, heading(), width / 2, top + 7, UiStyle.TEXT_HEADER);
        UiStyle.divider(graphics, left + 12, left + PANEL_WIDTH - 12, top + 19);
        Component wallet = Component.translatable("screen.amemaru.transfer.balance", knots(ClientPlayerState.get().knots()));
        graphics.drawString(font, wallet, left + PANEL_WIDTH - 14 - font.width(wallet), top + 8, UiStyle.TEXT_GOLD, true);

        List<Component> tip = null;
        ItemStack hovered = ItemStack.EMPTY;
        if (!open) {
            UiStyle.wrapped(graphics, font, Component.translatable("screen.amemaru.market.closed", openDay, today).getString(),
                    left + 16, top + 60, PANEL_WIDTH - 32, UiStyle.TEXT, 4);
        } else {
            switch (tab) {
                case BROWSE, WISH -> {
                    Hover h = renderBrowse(graphics, mouseX, mouseY);
                    hovered = h.stack;
                    tip = h.lines;
                }
                case SELL -> {
                    Hover h = renderSell(graphics, mouseX, mouseY);
                    hovered = h.stack;
                    tip = h.lines;
                }
                case MINE -> hovered = renderMine(graphics, mouseX, mouseY);
                case HISTORY -> hovered = renderHistory(graphics, mouseX, mouseY);
                case STALLS -> renderStalls(graphics, mouseX, mouseY);
            }
        }
        if (status != null) {
            graphics.drawString(font, UiStyle.clip(font, status.getString(), PANEL_WIDTH - 96), left + 14, top + STATUS_Y,
                    statusOk ? UiStyle.TEXT_GOOD : UiStyle.TEXT_BAD, true);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        placeholder(graphics, search, "screen.amemaru.market.search");
        placeholder(graphics, nameBox, "screen.amemaru.market.stalls.name");
        placeholder(graphics, needSearch, "screen.amemaru.market.sell.need_search");
        if (tip != null && !tip.isEmpty()) {
            graphics.renderComponentTooltip(font, tip, mouseX, mouseY);
        } else if (!hovered.isEmpty()) {
            graphics.renderTooltip(font, hovered, mouseX, mouseY);
        }
    }

    /** 文字の欄が空で、入力していないときの、うすい案内。 */
    private void placeholder(GuiGraphics graphics, @Nullable EditBox box, String key) {
        if (box != null && box.getValue().isEmpty() && !box.isFocused()) {
            graphics.drawString(font, Component.translatable(key), box.getX() + 4, box.getY() + (box.getHeight() - 8) / 2, UiStyle.TEXT_DIM, false);
        }
    }

    private static boolean over(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    /** 描いた中で、マウスの下にあるもの（品の説明か、文の説明）。 */
    private record Hover(ItemStack stack, @Nullable List<Component> lines) {
        static final Hover NONE = new Hover(ItemStack.EMPTY, null);
    }

    /** 小さな押せる札（絞りこみの通貨・レアリティなど）。 */
    private void chip(GuiGraphics graphics, int x, int y, int w, String text, boolean on, int accent, int mouseX, int mouseY) {
        boolean hover = over(mouseX, mouseY, x, y, w, 11);
        graphics.fill(x, y, x + w, y + 11, on ? (0xC0000000 | (accent & 0xFFFFFF)) : hover ? 0xC0304060 : 0xC0182238);
        graphics.fill(x, y, x + w, y + 1, 0x60FFFFFF);
        int color = on ? 0x101010 : accent;
        graphics.drawString(font, UiStyle.clip(font, text, w - 4), x + (w - Math.min(w - 4, font.width(text))) / 2, y + 2, color, false);
    }

    private Hover renderBrowse(GuiGraphics graphics, int mouseX, int mouseY) {
        Hover hover = Hover.NONE;
        MarketPageS2C data = ClientMarket.page();
        // ---- 左：分類の木（さがす）・ほしい物の一覧
        int lx0 = left + TREE_X0;
        int lx1 = left + TREE_X1;
        graphics.fill(lx0 - 2, top + 40, lx1 + 1, top + TABLE_TOP + TROWS * TROW + 14, 0x80101626);
        int y = top + 42;
        if (tab == Tab.WISH) {
            List<String> wishes = data == null ? List.of() : data.wishes();
            boolean all = wishItem == null;
            graphics.drawString(font, UiStyle.clip(font, Component.translatable("screen.amemaru.market.wish.all", wishes.size()).getString(), lx1 - lx0 - 2),
                    lx0 + 2, y + 1, all ? UiStyle.TEXT_GOLD : UiStyle.TEXT, true);
            y += TREE_LINE + 2;
            if (wishes.isEmpty()) {
                UiStyle.wrapped(graphics, font, Component.translatable("screen.amemaru.market.wish.none").getString(), lx0 + 2, y + 2,
                        lx1 - lx0 - 4, UiStyle.TEXT_DIM, 8);
            }
            for (int i = 0; i < Math.min(wishes.size(), 8); i++) {
                ResourceLocation id = ResourceLocation.tryParse(wishes.get(i));
                ItemStack stack = id == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(id));
                boolean chosen = wishes.get(i).equals(wishItem);
                if (chosen || over(mouseX, mouseY, lx0, y, lx1 - lx0, 16)) {
                    graphics.fill(lx0, y, lx1, y + 16, chosen ? 0x60FFD36A : 0x40FFFFFF);
                }
                graphics.renderItem(stack, lx0 + 1, y);
                graphics.drawString(font, UiStyle.clip(font, stack.getHoverName().getString(), lx1 - lx0 - 32), lx0 + 19, y + 4,
                        chosen ? UiStyle.TEXT_GOLD : nameColor(stack), true);
                graphics.drawString(font, "×", lx1 - 8, y + 4, over(mouseX, mouseY, lx1 - 10, y, 10, 16) ? UiStyle.TEXT_BAD : UiStyle.TEXT_DIM, false);
                if (over(mouseX, mouseY, lx0 + 1, y, 16, 16)) {
                    hover = new Hover(stack, null);
                }
                y += 17;
            }
        } else {
            int[] counts = data == null ? new int[0] : data.counts();
            for (int index : visibleNodes()) {
                MarketService.Node n = MarketService.TREE.get(index);
                boolean chosen = index == node;
                int count = index < counts.length ? counts[index] : 0;
                if (chosen || over(mouseX, mouseY, lx0, y, lx1 - lx0, TREE_LINE)) {
                    graphics.fill(lx0, y - 1, lx1, y + TREE_LINE - 1, chosen ? 0x60FFD36A : 0x30FFFFFF);
                }
                String label = (n.depth() > 0 ? "  " : (n.category() == MarketService.TREE.get(node).category()
                        && n.category() != MarketService.Category.ALL ? "▾ " : "▸ ")) + Component.translatable(n.key()).getString();
                String num = "(" + count + ")";
                int color = chosen ? UiStyle.TEXT_GOLD : count == 0 ? UiStyle.TEXT_DIM : n.depth() > 0 ? UiStyle.TEXT : UiStyle.TEXT_HEADER;
                graphics.drawString(font, UiStyle.clip(font, label, lx1 - lx0 - 8 - font.width(num)), lx0 + 2 + n.depth() * 6, y + 1, color, false);
                graphics.drawString(font, num, lx1 - 2 - font.width(num), y + 1, UiStyle.TEXT_DIM, false);
                y += TREE_LINE;
            }
        }
        if (mode == MarketService.Mode.STALL) {
            MarketStallsS2C.View view = ClientMarket.stall(stall);
            boolean own = view != null && minecraft != null && minecraft.player != null && minecraft.player.getUUID().equals(view.owner());
            String note = view == null || view.owner() == null ? Component.translatable("screen.amemaru.market.stall.empty").getString()
                    : own ? Component.translatable("screen.amemaru.market.stall.owner_note").getString()
                    : Component.translatable("screen.amemaru.market.stall.half").getString();
            graphics.drawString(font, UiStyle.clip(font, note, PANEL_WIDTH - 130), left + 14, top + 24, UiStyle.TEXT_DIM, true);
        }
        // ---- 右：表の見出し
        int x0 = left + TABLE_X0;
        int x1 = left + TABLE_X1;
        graphics.fill(x0, top + TABLE_HEAD - 1, x1, top + TABLE_HEAD + 9, 0x80203050);
        head(graphics, x0 + COL_NAME, Component.translatable("screen.amemaru.market.col.item").getString(), sort == MarketService.Sort.NEWEST ? "▼" : "");
        head(graphics, x0 + COL_SELLER, Component.translatable("screen.amemaru.market.col.seller").getString(), "");
        head(graphics, x0 + COL_PRICE, Component.translatable("screen.amemaru.market.col.price").getString(),
                sort == MarketService.Sort.CHEAP ? "▲" : sort == MarketService.Sort.EXPENSIVE ? "▼" : "");
        head(graphics, x0 + COL_EXPIRY, Component.translatable("screen.amemaru.market.col.expiry").getString(), sort == MarketService.Sort.EXPIRING ? "▲" : "");
        // ---- 行
        y = top + TABLE_TOP;
        List<String> wishes = data == null ? List.of() : data.wishes();
        if (data == null || data.rows().isEmpty()) {
            graphics.drawString(font, Component.translatable(data == null ? "screen.amemaru.market.loading" : "screen.amemaru.market.none"), x0 + 4,
                    y + 4, UiStyle.TEXT_DIM, true);
        } else if (filterOpen || confirming) {
            // 絞りこみの欄・確かめの間は、表の行を描かない（行の品の絵が、上に重ねた欄より手前に出るため）
            graphics.drawString(font, Component.translatable("screen.amemaru.market.page", data.page() + 1, data.pages(), data.total()), x0 + 4,
                    y + 4, UiStyle.TEXT_DIM, true);
        } else {
            for (MarketPageS2C.Row row : data.rows()) {
                Hover h = renderRow(graphics, row, x0, y, mouseX, mouseY, wishes);
                if (h != Hover.NONE) {
                    hover = h;
                }
                y += TROW;
            }
            String pages = Component.translatable("screen.amemaru.market.page", data.page() + 1, data.pages(), data.total()).getString();
            graphics.drawString(font, pages, x1 - 52 - font.width(pages), top + TABLE_TOP + TROWS * TROW + 4, UiStyle.TEXT_DIM, true);
        }
        MarketPageS2C.Row row = selectedRow();
        if (row != null && status == null && !confirming) {
            String info = Component.translatable("screen.amemaru.market.info", knots(row.reference())).getString() + "　"
                    + (row.recent().length == 0 ? Component.translatable("screen.amemaru.market.recent_none").getString()
                    : Component.translatable("screen.amemaru.market.recent", joinPrices(row.recent())).getString());
            graphics.drawString(font, UiStyle.clip(font, info, PANEL_WIDTH - 100), left + 14, top + STATUS_Y, UiStyle.TEXT_DIM, true);
        }
        if (filterOpen && !confirming) {
            renderFilter(graphics, mouseX, mouseY);
        }
        if (confirming && row != null) {
            hover = renderConfirm(graphics, row, mouseX, mouseY);
        }
        return hover;
    }

    private void head(GuiGraphics graphics, int x, String text, String mark) {
        graphics.drawString(font, text + mark, x, top + TABLE_HEAD, mark.isEmpty() ? UiStyle.TEXT_HEADER : UiStyle.TEXT_GOLD, false);
    }

    /** 表の1行：☆・品・名前と数・売り手・値段（交換なら求める品）・期限・買う。 */
    private Hover renderRow(GuiGraphics graphics, MarketPageS2C.Row row, int x0, int y, int mouseX, int mouseY, List<String> wishes) {
        Hover hover = Hover.NONE;
        int x1 = left + TABLE_X1;
        boolean chosen = row.id() == selectedId;
        boolean over = over(mouseX, mouseY, x0, y, x1 - x0, TROW - 1);
        graphics.fill(x0, y, x1, y + TROW - 1, chosen ? 0x50FFD36A : over ? 0x30FFFFFF : 0x30182238);
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(row.item().getItem());
        boolean wished = wishes.contains(id.toString());
        boolean starHover = over(mouseX, mouseY, x0, y, COL_ICON, TROW - 1);
        graphics.drawString(font, wished ? "★" : "☆", x0 + COL_STAR, y + 4, wished ? UiStyle.TEXT_GOLD : starHover ? UiStyle.TEXT : UiStyle.TEXT_DIM, false);
        if (starHover) {
            hover = new Hover(ItemStack.EMPTY, List.of(Component.translatable(wished ? "screen.amemaru.market.wish.remove"
                    : "screen.amemaru.market.wish.add")));
        }
        graphics.renderItem(row.item(), x0 + COL_ICON, y - 1);
        if (over(mouseX, mouseY, x0 + COL_ICON, y, 16, 16)) {
            hover = new Hover(row.item(), null);
        }
        String name = row.item().getHoverName().getString() + (row.item().getCount() > 1 ? " ×" + row.item().getCount() : "");
        graphics.drawString(font, UiStyle.clip(font, name, COL_SELLER - COL_NAME - 4), x0 + COL_NAME, y + 4, nameColor(row.item()), true);
        String seller = row.mine() ? Component.translatable("screen.amemaru.market.own").getString()
                : row.sellerStall() > 0 ? Component.translatable("screen.amemaru.market.row_stall", row.seller(), row.sellerStall()).getString()
                : row.seller();
        graphics.drawString(font, UiStyle.clip(font, seller, COL_PRICE - COL_SELLER - 4), x0 + COL_SELLER, y + 4,
                row.mine() ? UiStyle.TEXT_DIM : UiStyle.TEXT, true);
        if (row.isBarter()) {
            int nx = x0 + COL_PRICE;
            for (MarketData.Need need : row.barter()) {
                ItemStack icon = need.icon();
                graphics.renderItem(icon, nx, y - 1);
                boolean enough = have(need.itemType()) >= need.count();
                String count = need.count() > 999 ? "999+" : Integer.toString(need.count());
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.drawString(font, count, nx + 17 - font.width(count), y + 7, enough ? 0xFFFFFF : UiStyle.TEXT_BAD, true);
                graphics.pose().popPose();
                if (over(mouseX, mouseY, nx, y, 16, 16)) {
                    List<Component> lines = new ArrayList<>();
                    lines.add(icon.getHoverName().copy().append(" ×" + need.count()));
                    lines.add(Component.translatable("screen.amemaru.market.have", have(need.itemType()), need.count())
                            .withStyle(enough ? ChatFormatting.GREEN : ChatFormatting.RED));
                    lines.add(Component.translatable("screen.amemaru.market.barter_value", knots(row.barterValue())).withStyle(ChatFormatting.GRAY));
                    hover = new Hover(ItemStack.EMPTY, lines);
                }
                nx += 21;
            }
        } else {
            String unit = knots(row.unitPrice());
            graphics.drawString(font, unit, x0 + COL_EXPIRY - 6 - font.width(unit), y + 4, UiStyle.TEXT_GOLD, true);
            if (over(mouseX, mouseY, x0 + COL_PRICE, y, COL_EXPIRY - COL_PRICE, TROW - 1)) {
                hover = new Hover(ItemStack.EMPTY, List.of(Component.translatable("screen.amemaru.market.unit", knots(row.unitPrice())),
                        Component.translatable("screen.amemaru.market.total", knots(row.total())).withStyle(ChatFormatting.GOLD),
                        Component.translatable("screen.amemaru.market.info", knots(row.reference())).withStyle(ChatFormatting.GRAY)));
            }
        }
        String expiry = row.expiresDay() > 0 ? Component.translatable("screen.amemaru.market.row.days", Math.max(0, row.expiresDay() - today)).getString()
                : "—";
        graphics.drawString(font, expiry, x0 + COL_EXPIRY, y + 4, UiStyle.TEXT_DIM, false);
        if (!row.mine()) {
            boolean can = canPay(row);
            int bx = x0 + COL_BUY;
            boolean hoverBuy = over(mouseX, mouseY, bx, y + 1, BUY_W, TROW - 3);
            graphics.fill(bx, y + 1, bx + BUY_W, y + TROW - 2, can ? hoverBuy ? 0xFF2F8050 : 0xFF1F5A38 : 0xFF2A2A34);
            graphics.fill(bx, y + 1, bx + BUY_W, y + 2, 0x60FFFFFF);
            String buy = Component.translatable("screen.amemaru.market.row.buy").getString();
            graphics.drawString(font, buy, bx + (BUY_W - font.width(buy)) / 2, y + 4, can ? 0xFFFFFF : UiStyle.TEXT_DIM, false);
        }
        return hover;
    }

    /** 絞りこみの欄（通貨・値段・レアリティ・役職・ステータス）。 */
    private void renderFilter(GuiGraphics graphics, int mouseX, int mouseY) {
        int fx = left + TABLE_X0 + 60;
        int fy = top + 58;
        int fw = TABLE_X1 - TABLE_X0 - 60;
        graphics.fill(fx - 1, fy - 1, fx + fw + 1, fy + 122, 0xFF8FD3FF);
        graphics.fill(fx, fy, fx + fw, fy + 121, 0xF0101828);
        graphics.drawString(font, Component.translatable("screen.amemaru.market.filter.currency"), fx + 4, fy + 8, UiStyle.TEXT_HEADER, false);
        MarketService.Currency[] currencies = MarketService.Currency.values();
        for (int i = 0; i < currencies.length; i++) {
            chip(graphics, fx + 58 + i * 52, fy + 6, 50, Component.translatable("screen.amemaru.market.filter.currency."
                    + currencies[i].name().toLowerCase(Locale.ROOT)).getString(), currency == currencies[i], 0xFFD36A, mouseX, mouseY);
        }
        graphics.drawString(font, Component.translatable("screen.amemaru.market.filter.price"), fx + 4, fy + 24, UiStyle.TEXT_HEADER, false);
        graphics.drawString(font, "〜", fx + 112, fy + 24, UiStyle.TEXT_DIM, false);
        graphics.drawString(font, Component.translatable("screen.amemaru.market.filter.knots"), fx + 180, fy + 24, UiStyle.TEXT_DIM, false);
        graphics.drawString(font, Component.translatable("screen.amemaru.market.filter.rarity"), fx + 4, fy + 39, UiStyle.TEXT_HEADER, false);
        Rarity[] rarities = Rarity.values();
        for (int i = 0; i < rarities.length; i++) {
            chip(graphics, fx + 4 + i * 38, fy + 50, 36, Component.translatable(rarities[i].translationKey()).getString(),
                    (rarityMask & 1 << i) != 0, rarities[i].color(), mouseX, mouseY);
        }
        graphics.drawString(font, Component.translatable("screen.amemaru.market.filter.job"), fx + 4, fy + 70, UiStyle.TEXT_HEADER, false);
        String jobName = job < 0 ? Component.translatable("screen.amemaru.market.filter.all").getString()
                : Component.translatable("screen.amemaru.market.job." + MarketService.COMBAT_JOBS.get(job)).getString();
        chip(graphics, fx + 58, fy + 68, 80, "◀ " + jobName + " ▶", job >= 0, 0x9CFFB0, mouseX, mouseY);
        graphics.drawString(font, Component.translatable("screen.amemaru.market.filter.equip_only"), fx + 142, fy + 70, UiStyle.TEXT_DIM, false);
        graphics.drawString(font, Component.translatable("screen.amemaru.market.filter.stat"), fx + 4, fy + 90, UiStyle.TEXT_HEADER, false);
        String statName = stat < 0 ? Component.translatable("screen.amemaru.market.filter.none").getString()
                : Component.translatable("stat.amemaru." + StatType.values()[stat].id()).getString();
        chip(graphics, fx + 58, fy + 88, 80, "◀ " + statName + " ▶", stat >= 0, 0x8FD3FF, mouseX, mouseY);
        graphics.drawString(font, Component.translatable("screen.amemaru.market.filter.stat_min"), fx + 186, fy + 90, UiStyle.TEXT_DIM, false);
        chip(graphics, fx + 4, fy + 106, 60, Component.translatable("screen.amemaru.market.filter.reset").getString(), false, 0xFF8A8A, mouseX, mouseY);
        chip(graphics, fx + 170, fy + 106, 60, Component.translatable("screen.amemaru.market.filter.close").getString(), false, 0xBFEFFF, mouseX, mouseY);
    }

    /** 買う前の確かめ（品・売り手・値段か求める品と持っている数・相場と最近の取引・届く所）。 */
    private Hover renderConfirm(GuiGraphics graphics, MarketPageS2C.Row row, int mouseX, int mouseY) {
        Hover hover = Hover.NONE;
        int bx0 = left + 80;
        int bx1 = left + PANEL_WIDTH - 80;
        int by0 = top + 64;
        int by1 = top + 182;
        graphics.fill(bx0 - 1, by0 - 1, bx1 + 1, by1 + 1, 0xFFFFD36A);
        graphics.fill(bx0, by0, bx1, by1, 0xF8101828);
        graphics.drawCenteredString(font, Component.translatable("screen.amemaru.market.confirm_title"), (bx0 + bx1) / 2, by0 + 5, UiStyle.TEXT_HEADER);
        graphics.renderItem(row.item(), bx0 + 8, by0 + 16);
        if (over(mouseX, mouseY, bx0 + 8, by0 + 16, 16, 16)) {
            hover = new Hover(row.item(), null);
        }
        String name = row.item().getHoverName().getString() + " ×" + row.item().getCount();
        graphics.drawString(font, UiStyle.clip(font, name, bx1 - bx0 - 36), bx0 + 28, by0 + 20, nameColor(row.item()), true);
        String seller = row.sellerStall() > 0 ? Component.translatable("screen.amemaru.market.row_stall", row.seller(), row.sellerStall()).getString()
                : row.seller();
        graphics.drawString(font, Component.translatable("screen.amemaru.market.confirm_seller", seller), bx0 + 8, by0 + 38, UiStyle.TEXT_DIM, false);
        int y = by0 + 50;
        if (row.isBarter()) {
            graphics.drawString(font, Component.translatable("screen.amemaru.market.confirm_barter"), bx0 + 8, y, UiStyle.TEXT, false);
            y += 11;
            for (MarketData.Need need : row.barter()) {
                ItemStack icon = need.icon();
                graphics.renderItem(icon, bx0 + 12, y - 4);
                int haveCount = have(need.itemType());
                boolean enough = haveCount >= need.count();
                String line = icon.getHoverName().getString() + " ×" + need.count() + "　"
                        + Component.translatable("screen.amemaru.market.have", haveCount, need.count()).getString();
                graphics.drawString(font, UiStyle.clip(font, line, bx1 - bx0 - 40), bx0 + 30, y, enough ? UiStyle.TEXT_GOOD : UiStyle.TEXT_BAD, false);
                if (over(mouseX, mouseY, bx0 + 12, y - 4, 16, 16)) {
                    hover = new Hover(icon, null);
                }
                y += 13;
            }
            graphics.drawString(font, Component.translatable("screen.amemaru.market.barter_value", knots(row.barterValue())), bx0 + 8, y, UiStyle.TEXT_DIM,
                    false);
        } else {
            graphics.drawString(font, Component.translatable("screen.amemaru.market.confirm_price", knots(row.total()), knots(row.unitPrice())), bx0 + 8, y,
                    row.total() <= ClientPlayerState.get().knots() ? UiStyle.TEXT_GOLD : UiStyle.TEXT_BAD, false);
            y += 12;
            String info = Component.translatable("screen.amemaru.market.info", knots(row.reference())).getString() + "　"
                    + (row.recent().length == 0 ? Component.translatable("screen.amemaru.market.recent_none").getString()
                    : Component.translatable("screen.amemaru.market.recent", joinPrices(row.recent())).getString());
            graphics.drawString(font, UiStyle.clip(font, info, bx1 - bx0 - 16), bx0 + 8, y, UiStyle.TEXT_DIM, false);
        }
        UiStyle.wrapped(graphics, font, Component.translatable(mode == MarketService.Mode.STALL ? "screen.amemaru.market.confirm_note_stall"
                : "screen.amemaru.market.confirm_note").getString(), bx0 + 8, by1 - 34, bx1 - bx0 - 16, UiStyle.TEXT_DIM, 1);
        return hover;
    }

    private static String joinPrices(long[] prices) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < prices.length; i++) {
            if (i > 0) {
                out.append("・");
            }
            out.append(knots(prices[i]));
        }
        return out.toString();
    }

    private Hover renderSell(GuiGraphics graphics, int mouseX, int mouseY) {
        Hover hover = Hover.NONE;
        int gx = left + 12;
        int gy = top + GRID_Y;
        graphics.drawString(font, Component.translatable("screen.amemaru.market.sell.pick"), gx, top + 40, UiStyle.TEXT_DIM, true);
        for (int i = 0; i < 36; i++) {
            int[] at = slotXY(i, gx, gy);
            boolean chosen = i == sellSlot;
            graphics.fill(at[0], at[1], at[0] + 17, at[1] + 17, chosen ? 0xC0FFD36A : 0x80202A40);
            graphics.fill(at[0] + 1, at[1] + 1, at[0] + 16, at[1] + 16, 0xC0101622);
            ItemStack stack = slotStack(i);
            if (!stack.isEmpty()) {
                graphics.renderItem(stack, at[0], at[1]);
                graphics.renderItemDecorations(font, stack, at[0], at[1]);
                if (over(mouseX, mouseY, at[0], at[1], 17, 17)) {
                    hover = new Hover(stack, null);
                }
            }
        }
        int x = left + SELL_X;
        int w = PANEL_WIDTH - SELL_X - 12;
        ItemStack stack = slotStack(sellSlot);
        MarketPriceS2C info = ClientMarket.price();
        if (stack.isEmpty()) {
            UiStyle.wrapped(graphics, font, Component.translatable("screen.amemaru.market.sell.pick_hint").getString(), x, top + 44, w,
                    UiStyle.TEXT_DIM, 6);
            return hover;
        }
        sellCount = Mth.clamp(sellCount, 1, stack.getCount());
        graphics.renderItem(stack, x, top + 42);
        graphics.drawString(font, UiStyle.clip(font, stack.getHoverName().getString(), w - 22), x + 20, top + 46, nameColor(stack), true);
        graphics.drawCenteredString(font, "×" + sellCount, x + 37, top + 67, UiStyle.TEXT);
        if (info == null || info.slot() != sellSlot) {
            graphics.drawString(font, Component.translatable("screen.amemaru.market.loading"), x, top + 102, UiStyle.TEXT_DIM, true);
            return hover;
        }
        if (!info.problem().isEmpty()) {
            UiStyle.wrapped(graphics, font, Component.translatable(info.problem()).getString(), x, top + 102, w, UiStyle.TEXT_BAD, 3);
            return hover;
        }
        graphics.drawString(font, UiStyle.clip(font, Component.translatable("screen.amemaru.market.sell.reference", knots(info.reference())).getString()
                + "　" + Component.translatable("screen.amemaru.market.sell.listings", info.listings(), info.limit()).getString(), w), x, top + 100,
                info.listings() >= info.limit() ? UiStyle.TEXT_BAD : UiStyle.TEXT_GOLD, true);
        if (!sellBarter) {
            graphics.drawString(font, UiStyle.clip(font, Component.translatable("screen.amemaru.market.sell.range", knots(info.min()),
                    knots(info.max())).getString(), w), x, top + 111, UiStyle.TEXT_DIM, true);
            graphics.drawString(font, Component.translatable("screen.amemaru.market.sell.price"), x, top + 125, UiStyle.TEXT_HEADER, true);
            long price = parse(priceText);
            long total = price * sellCount;
            boolean inRange = price >= info.min() && price <= info.max();
            int y = top + 142;
            graphics.drawString(font, Component.translatable("screen.amemaru.market.sell.total", knots(total)), x, y,
                    inRange ? UiStyle.TEXT : UiStyle.TEXT_BAD, true);
            long listingFee = info.freeDay() ? 0 : fee(total, info.listingFee());
            long saleFee = fee(total, info.saleFee());
            long stallFee = fee(total, info.saleFee() / 2.0);
            graphics.drawString(font, info.freeDay() ? Component.translatable("screen.amemaru.market.sell.fee_free")
                    : Component.translatable("screen.amemaru.market.sell.fee", knots(listingFee)), x, y + 11, UiStyle.TEXT_DIM, true);
            graphics.drawString(font, UiStyle.clip(font, Component.translatable("screen.amemaru.market.sell.sale_fee", knots(saleFee), knots(stallFee))
                    .getString(), w), x, y + 22, UiStyle.TEXT_DIM, true);
            graphics.drawString(font, Component.translatable("screen.amemaru.market.sell.receive", knots(Math.max(0, total - saleFee))), x, y + 33,
                    UiStyle.TEXT_GOLD, true);
            if (info.recent().length > 0) {
                UiStyle.wrapped(graphics, font, Component.translatable("screen.amemaru.market.recent", joinPrices(info.recent())).getString(),
                        left + 14, top + GRID_Y + 82, 160, UiStyle.TEXT_DIM, 2);
            }
            return hover;
        }
        // ---- 品物と交換
        graphics.drawString(font, Component.translatable("screen.amemaru.market.sell.needs", MarketService.MAX_NEEDS), x, top + 111,
                UiStyle.TEXT_HEADER, true);
        MarketValueS2C value = ClientMarket.value();
        boolean fresh = value != null && value.slot() == sellSlot && !valueDirty;
        if (needItems.isEmpty()) {
            UiStyle.wrapped(graphics, font, Component.translatable("screen.amemaru.market.sell.need_none").getString(), x, top + 124, w,
                    UiStyle.TEXT_DIM, 3);
        }
        for (int i = 0; i < needItems.size(); i++) {
            ItemStack icon = new ItemStack(BuiltInRegistries.ITEM.get(needItems.get(i)));
            int ry = top + 112 + i * 16;
            graphics.renderItem(icon, x, ry);
            String label = icon.getHoverName().getString();
            if (fresh && i < value.refs().length) {
                label += value.refs()[i] > 0 ? "（" + knots(value.refs()[i]) + "）" : "";
            }
            graphics.drawString(font, UiStyle.clip(font, label, 104), x + 18, ry + 4,
                    fresh && i < value.refs().length && value.refs()[i] <= 0 ? UiStyle.TEXT_BAD : nameColor(icon), true);
            graphics.drawString(font, "×", x + 122, ry + 4, UiStyle.TEXT_DIM, false);
            if (over(mouseX, mouseY, x, ry, 16, 16)) {
                hover = new Hover(icon, null);
            }
        }
        int y = top + 162;
        if (fresh) {
            boolean ok = value.problem().isEmpty() && value.value() >= value.min() && value.value() <= value.max();
            if (!value.problem().isEmpty()) {
                UiStyle.wrapped(graphics, font, Component.translatable(value.problem()).getString(), x, y, w, UiStyle.TEXT_BAD, 2);
            } else {
                graphics.drawString(font, UiStyle.clip(font, Component.translatable("screen.amemaru.market.sell.barter_value",
                        value.value() < 0 ? "—" : knots(value.value())).getString(), w), x, y, ok ? UiStyle.TEXT_GOOD : UiStyle.TEXT_BAD, true);
                graphics.drawString(font, UiStyle.clip(font, Component.translatable("screen.amemaru.market.sell.barter_range", knots(value.min()),
                        knots(value.max())).getString(), w), x, y + 11, UiStyle.TEXT_DIM, true);
            }
        } else if (!needItems.isEmpty()) {
            graphics.drawString(font, Component.translatable("screen.amemaru.market.loading"), x, y, UiStyle.TEXT_DIM, true);
        }
        long itemValue = info.reference() * sellCount;
        long listingFee = info.freeDay() ? 0 : fee(itemValue, info.listingFee());
        graphics.drawString(font, UiStyle.clip(font, info.freeDay() ? Component.translatable("screen.amemaru.market.sell.barter_fee_free").getString()
                : Component.translatable("screen.amemaru.market.sell.barter_fee", knots(listingFee)).getString(), w), x, y + 24, UiStyle.TEXT_DIM, true);
        // 左下：求める品をさがす
        List<Item> candidates = needCandidates();
        int cy = top + 150;
        if (needQuery.isBlank()) {
            UiStyle.wrapped(graphics, font, Component.translatable("screen.amemaru.market.sell.need_hint").getString(), left + 14, cy, 160,
                    UiStyle.TEXT_DIM, 4);
        } else if (candidates.isEmpty()) {
            graphics.drawString(font, Component.translatable("screen.amemaru.market.none"), left + 14, cy, UiStyle.TEXT_DIM, false);
        }
        for (int i = needScroll; i < Math.min(candidates.size(), needScroll + 5); i++) {
            ItemStack icon = new ItemStack(candidates.get(i));
            boolean full = needItems.size() >= MarketService.MAX_NEEDS;
            if (over(mouseX, mouseY, left + 12, cy, 162, 11)) {
                graphics.fill(left + 12, cy - 1, left + 174, cy + 11, 0x40FFFFFF);
                hover = new Hover(icon, null);
            }
            graphics.pose().pushPose();
            graphics.pose().translate(left + 13, cy - 1, 0);
            graphics.pose().scale(0.75F, 0.75F, 1.0F);
            graphics.renderItem(icon, 0, 0);
            graphics.pose().popPose();
            graphics.drawString(font, UiStyle.clip(font, icon.getHoverName().getString(), 146), left + 27, cy + 1,
                    full ? UiStyle.TEXT_DIM : nameColor(icon), false);
            cy += 12;
        }
        return hover;
    }

    private static long fee(long total, double percent) {
        if (total <= 0 || percent <= 0) {
            return 0;
        }
        return Math.max(1L, (long) Math.ceil(total * percent / 100.0));
    }

    private ItemStack renderMine(GuiGraphics graphics, int mouseX, int mouseY) {
        ItemStack hovered = ItemStack.EMPTY;
        MarketMineS2C mine = ClientMarket.mine();
        int x0 = left + 12;
        int x1 = left + PANEL_WIDTH - 12;
        if (mine == null) {
            graphics.drawString(font, Component.translatable("screen.amemaru.market.loading"), x0 + 4, top + LIST_TOP + 4, UiStyle.TEXT_DIM, true);
            return hovered;
        }
        graphics.drawString(font, Component.translatable("screen.amemaru.market.mine.count", mine.listings().size(), mine.limit()), x0, top + 43,
                UiStyle.TEXT_HEADER, true);
        int y = top + LIST_TOP;
        if (mine.listings().isEmpty()) {
            graphics.drawString(font, Component.translatable("screen.amemaru.market.mine.none"), x0 + 4, y + 4, UiStyle.TEXT_DIM, true);
        }
        for (int i = 0; i < Math.min(ROWS, mine.listings().size()); i++) {
            MarketPageS2C.Row row = mine.listings().get(i);
            boolean chosen = row.id() == mineSelected;
            boolean hover = over(mouseX, mouseY, x0, y, x1 - x0, ROW - 2);
            UiStyle.card(graphics, x0, y, x1, y + ROW - 2, chosen ? 0xFFFFD36A : 0xFF8FD3FF, chosen || hover);
            graphics.renderItem(row.item(), x0 + 1, y);
            String name = row.item().getHoverName().getString() + (row.item().getCount() > 1 ? " ×" + row.item().getCount() : "");
            graphics.drawString(font, UiStyle.clip(font, name, 150), x0 + 21, y + 4, chosen ? UiStyle.TEXT_GOLD : nameColor(row.item()), true);
            if (row.isBarter()) {
                int nx = x0 + 176;
                graphics.drawString(font, Component.translatable("screen.amemaru.market.mine.barter"), nx, y + 4, UiStyle.TEXT_DIM, false);
                nx += font.width(Component.translatable("screen.amemaru.market.mine.barter")) + 2;
                for (MarketData.Need need : row.barter()) {
                    ItemStack icon = need.icon();
                    graphics.renderItem(icon, nx, y);
                    graphics.renderItemDecorations(font, icon, nx, y, need.count() > 999 ? "999+" : Integer.toString(need.count()));
                    if (over(mouseX, mouseY, nx, y, 16, 16)) {
                        hovered = icon;
                    }
                    nx += 20;
                }
            } else {
                String unit = Component.translatable("screen.amemaru.market.unit", knots(row.unitPrice())).getString();
                graphics.drawString(font, unit, x0 + 270 - font.width(unit), y + 4, UiStyle.TEXT_GOLD, true);
            }
            String expires = row.expiresDay() > 0 ? Component.translatable("screen.amemaru.market.mine.expires", row.expiresDay()).getString()
                    : Component.translatable("screen.amemaru.market.mine.no_expiry").getString();
            graphics.drawString(font, UiStyle.clip(font, expires, x1 - x0 - 280), x0 + 278, y + 4, UiStyle.TEXT_DIM, true);
            if (over(mouseX, mouseY, x0 + 1, y, 16, 16)) {
                hovered = row.item();
            }
            y += ROW;
        }
        if (mine.listings().size() > ROWS) {
            graphics.drawString(font, Component.translatable("screen.amemaru.market.mine.more", mine.listings().size() - ROWS), x0 + 4,
                    top + LIST_TOP + ROWS * ROW + 4, UiStyle.TEXT_DIM, true);
        }
        return hovered;
    }

    private ItemStack renderHistory(GuiGraphics graphics, int mouseX, int mouseY) {
        ItemStack hovered = ItemStack.EMPTY;
        MarketMineS2C mine = ClientMarket.mine();
        int x0 = left + 12;
        int x1 = left + PANEL_WIDTH - 12;
        if (mine == null) {
            graphics.drawString(font, Component.translatable("screen.amemaru.market.loading"), x0 + 4, top + LIST_TOP + 4, UiStyle.TEXT_DIM, true);
            return hovered;
        }
        graphics.drawString(font, Component.translatable("screen.amemaru.market.history.proceeds", knots(mine.proceeds())), x0, top + 43,
                mine.proceeds() > 0 ? UiStyle.TEXT_GOLD : UiStyle.TEXT_DIM, true);
        // 12月5日：交換で受け取る品
        if (!mine.owed().isEmpty()) {
            int ox = x0 + 150;
            graphics.drawString(font, Component.translatable("screen.amemaru.market.history.owed"), ox, top + 43, UiStyle.TEXT_GOOD, true);
            ox += font.width(Component.translatable("screen.amemaru.market.history.owed")) + 2;
            for (MarketData.Need need : mine.owed()) {
                if (ox > x1 - 110) {
                    break;
                }
                ItemStack icon = need.icon();
                graphics.renderItem(icon, ox, top + 39);
                graphics.renderItemDecorations(font, icon, ox, top + 39, need.count() > 999 ? "999+" : Integer.toString(need.count()));
                if (over(mouseX, mouseY, ox, top + 39, 16, 16)) {
                    hovered = icon;
                }
                ox += 20;
            }
        }
        int y = top + LIST_TOP;
        if (mine.history().isEmpty()) {
            graphics.drawString(font, Component.translatable("screen.amemaru.market.history.none"), x0 + 4, y + 4, UiStyle.TEXT_DIM, true);
        }
        for (int i = historyPage * ROWS; i < Math.min(mine.history().size(), (historyPage + 1) * ROWS); i++) {
            MarketMineS2C.Line line = mine.history().get(i);
            UiStyle.card(graphics, x0, y, x1, y + ROW - 2, 0xFF8FD3FF, false);
            int tx = x0 + 4;
            String head = Component.translatable("screen.amemaru.market.history.line", line.day(),
                    Component.translatable("screen.amemaru.market.history.kind." + line.kind().toLowerCase(Locale.ROOT))).getString();
            graphics.drawString(font, head, tx, y + 4, UiStyle.TEXT_HEADER, true);
            tx += font.width(head) + 4;
            if (!line.item().isEmpty()) {
                graphics.renderItem(line.item(), tx, y);
                if (over(mouseX, mouseY, tx, y, 16, 16)) {
                    hovered = line.item();
                }
                tx += 18;
                int shown = line.kind().equals("BARTER_COLLECTED") ? (int) line.amount() : line.item().getCount();
                String name = line.item().getHoverName().getString() + " ×" + shown;
                graphics.drawString(font, UiStyle.clip(font, name, 120), tx, y + 4, UiStyle.TEXT, true);
                tx += Math.min(120, font.width(name)) + 6;
            }
            String amount = amountText(line);
            if (!amount.isEmpty()) {
                int color = line.kind().equals("SOLD") || line.kind().equals("COLLECTED") || line.kind().startsWith("BARTER")
                        ? UiStyle.TEXT_GOOD : UiStyle.TEXT_GOLD;
                graphics.drawString(font, UiStyle.clip(font, amount, Math.max(10, x1 - 4 - tx)), tx, y + 4, color, true);
            }
            y += ROW;
        }
        return hovered;
    }

    private String amountText(MarketMineS2C.Line line) {
        String fee = line.fee() > 0 ? Component.translatable("screen.amemaru.market.history.fee", knots(line.fee())).getString() : "";
        return switch (line.kind()) {
            case "SOLD" -> Component.translatable("screen.amemaru.market.history.plus", knots(line.amount())).getString() + fee + " "
                    + Component.translatable("screen.amemaru.market.history.buyer", line.other()).getString();
            case "BOUGHT" -> Component.translatable("screen.amemaru.market.history.minus", knots(line.amount())).getString() + " "
                    + Component.translatable("screen.amemaru.market.history.seller", line.other()).getString();
            case "COLLECTED" -> Component.translatable("screen.amemaru.market.history.plus", knots(line.amount())).getString();
            case "LISTED" -> (MarketService.BARTER_MARK.equals(line.other())
                    ? Component.translatable("screen.amemaru.market.history.barter_listed").getString() + " " : "")
                    + (fee.isEmpty() ? "" : Component.translatable("screen.amemaru.market.history.listing_fee", knots(line.fee())).getString());
            case "RENTED" -> Component.translatable("screen.amemaru.market.history.stall", line.other(), knots(line.amount())).getString();
            case "BARTER_SOLD" -> Component.translatable("screen.amemaru.market.history.buyer", line.other()).getString();
            case "BARTER_BOUGHT" -> Component.translatable("screen.amemaru.market.history.seller", line.other()).getString();
            default -> "";
        };
    }

    private void renderStalls(GuiGraphics graphics, int mouseX, int mouseY) {
        MarketStallsS2C stalls = ClientMarket.stalls();
        int x0 = left + 12;
        int x1 = left + PANEL_WIDTH - 12;
        MarketStallsS2C.View mine = myStall();
        String mineText = mine == null ? Component.translatable("screen.amemaru.market.stalls.none_mine").getString()
                : Component.translatable("screen.amemaru.market.stalls.mine", mine.num(), mine.name(), mine.lastDay()).getString();
        if (mode != MarketService.Mode.BOOTH) {
            graphics.drawString(font, UiStyle.clip(font, mineText, PANEL_WIDTH - 24), x0, top + 43, mine == null ? UiStyle.TEXT_DIM : UiStyle.TEXT_GOLD,
                    true);
        }
        int y = top + LIST_TOP;
        if (stalls.stalls().isEmpty()) {
            graphics.drawString(font, Component.translatable("screen.amemaru.market.stalls.unknown"), x0 + 4, y + 4, UiStyle.TEXT_DIM, true);
        }
        List<MarketStallsS2C.View> views = stalls.stalls();
        for (int i = stallPage * ROWS; i < Math.min(views.size(), (stallPage + 1) * ROWS); i++) {
            MarketStallsS2C.View view = views.get(i);
            boolean chosen = view.num() == stallSelected;
            boolean hover = over(mouseX, mouseY, x0, y, x1 - x0, ROW - 2);
            UiStyle.card(graphics, x0, y, x1, y + ROW - 2, chosen ? 0xFFFFD36A : 0xFF8FD3FF, chosen || hover);
            String head = Component.translatable("screen.amemaru.market.stalls.num", view.num()).getString();
            graphics.drawString(font, head, x0 + 4, y + 4, UiStyle.TEXT_HEADER, true);
            String body;
            int color;
            if (!view.active()) {
                body = Component.translatable("screen.amemaru.market.stalls.closed").getString();
                color = UiStyle.TEXT_DIM;
            } else if (view.owner() == null) {
                body = Component.translatable("screen.amemaru.market.stalls.vacant", view.title()).getString();
                color = UiStyle.TEXT_GOOD;
            } else {
                body = Component.translatable("screen.amemaru.market.stalls.rented", view.name(), view.ownerName(), view.lastDay(), view.listings())
                        .getString();
                color = mine != null && mine.num() == view.num() ? UiStyle.TEXT_GOLD : UiStyle.TEXT;
            }
            graphics.drawString(font, UiStyle.clip(font, body, x1 - x0 - 52), x0 + 48, y + 4, color, true);
            y += ROW;
        }
        int noteY = top + LIST_TOP + ROWS * ROW + 4;
        if (status == null) {
            String note = mode == MarketService.Mode.BOOTH ? mineText : Component.translatable("screen.amemaru.market.stalls.booth_only").getString();
            graphics.drawString(font, UiStyle.clip(font, note, PANEL_WIDTH - 100), left + 14, noteY, mine != null ? UiStyle.TEXT_GOLD : UiStyle.TEXT_DIM,
                    true);
        }
        if (mode == MarketService.Mode.BOOTH) {
            UiStyle.wrapped(graphics, font, Component.translatable("screen.amemaru.market.stalls.note").getString(), left + 246,
                    top + BUTTON_Y - 2, PANEL_WIDTH - 306, UiStyle.TEXT_DIM, 2);
        }
    }
}
