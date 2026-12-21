package jp.amemaru.lostconnection.client.screen;

import jp.amemaru.lostconnection.client.ClientGuild;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 12月21日：催しの受付（ギルドの窓口の画面の「催し」から開く。{@code jp.amemaru.lostconnection.town.events.TownEvents}）。
 *
 * <ul>
 *   <li>全員納品：今の週の全員納品（目標・納めた数・自分の手持ち・たくさん納めた人）と「手持ちを納める」。これまでの週の結果</li>
 *   <li>品評会：武器・防具・アクセサリーの部門ごとの出品。出品の受付の間は「手に持っている品を出品」・自分の品の取り下げ。投票の間は
 *       選んだ品に投票（自分の品以外）。表彰のあとは票の数</li>
 *   <li>出し物：「結びの祭り」の出し物を書く（30字まで）。みんなの出し物</li>
 *   <li>今日の催し：その日までの催し（記憶の帰還祭・転職のお披露目・エルネストの講義・大結晶前の会話）のようすと、お披露目・講義・
 *       会話に加わるボタン</li>
 * </ul>
 */
public class TownEventScreen extends Screen {
    private static final int W = 380;
    private static final int H = 222;
    private static final String[] TABS = {"delivery", "contest", "program", "today"};
    private static final String[] CATEGORIES = {"weapon", "armor", "accessory"};
    private static final int ENTRY_ROW = 22;
    private static final int ENTRY_ROWS = 4;
    private static final int PROGRAM_ROW = 12;
    private static final int PROGRAM_ROWS = 8;
    private static final int TODAY_ROW = 36;

    private CompoundTag data;
    private String tab;
    private int left;
    private int top;
    private String category = "weapon";
    private int entryScroll;
    private String selected = "";
    private int programScroll;
    private EditBox field;
    private Button write;
    private static String draft = "";

    public TownEventScreen(CompoundTag data) {
        super(Component.translatable("screen.amemaru.town_events.title"));
        this.data = data;
        this.tab = validTab(data.getString("tab"));
    }

    private static String validTab(String tab) {
        for (String t : TABS) {
            if (t.equals(tab)) {
                return t;
            }
        }
        return "delivery";
    }

    /** サーバーから新しい中身が届いた（納めた・出品した など）。開いているタブはそのまま。 */
    public void update(CompoundTag next) {
        this.data = next;
        if (!next.getBoolean("refresh")) {
            this.tab = validTab(next.getString("tab"));
        }
        rebuildWidgets();
    }

    private void send(String action, CompoundTag args) {
        args.putString("tab", tab);
        ClientGuild.send(action, args);
    }

    private void send(String action) {
        send(action, new CompoundTag());
    }

    // ================================================================ 作る

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = Math.max(4, (height - H) / 2);
        addRenderableWidget(new CrystalButton(left + W - 20, top + 5, 14, 12, Component.literal("×"), b -> onClose()));
        field = null;
        write = null;
        switch (tab) {
            case "delivery" -> initDelivery();
            case "contest" -> initContest();
            case "program" -> initProgram();
            case "today" -> initToday();
            default -> {
            }
        }
    }

    private int tabWidth() {
        return (W - 24 - (TABS.length - 1) * 2) / TABS.length;
    }

    private void initDelivery() {
        CompoundTag shown = shownDelivery();
        if (shown == null) {
            return;
        }
        boolean canGive = false;
        if ("open".equals(shown.getString("status"))) {
            for (Tag t : shown.getList("items", Tag.TAG_COMPOUND)) {
                CompoundTag it = (CompoundTag) t;
                canGive |= it.getLong("have") > 0 && it.getLong("delivered") < it.getLong("goal");
            }
        }
        Button give = addRenderableWidget(new CrystalButton(left + 14, top + H - 28, 130, 16,
                Component.translatable("screen.amemaru.town_events.delivery.give"), b -> send("te_delivery_give")));
        give.active = canGive;
    }

    private void initContest() {
        int x = left + 14;
        for (String c : CATEGORIES) {
            boolean on = c.equals(category);
            CrystalButton button = addRenderableWidget(new CrystalButton(x, top + 52, 84, 14,
                    Component.translatable("town_event.amemaru.contest.category." + c), b -> {
                        category = c;
                        entryScroll = 0;
                        selected = "";
                        rebuildWidgets();
                    }));
            button.active = !on;
            x += 88;
        }
        CompoundTag contest = data.getCompound("contest");
        String phase = contest.getString("phase");
        CompoundTag sel = selectedEntry();
        if ("entry".equals(phase)) {
            addRenderableWidget(new CrystalButton(left + 14, top + H - 26, 170, 16,
                    Component.translatable("screen.amemaru.town_events.contest.enter"), b -> send("te_contest_enter")));
            boolean mine = false;
            for (Tag t : contest.getList(category, Tag.TAG_COMPOUND)) {
                mine |= ((CompoundTag) t).getBoolean("mine");
            }
            Button withdraw = addRenderableWidget(new CrystalButton(left + 190, top + H - 26, 110, 16,
                    Component.translatable("screen.amemaru.town_events.contest.withdraw"), b -> {
                        CompoundTag args = new CompoundTag();
                        args.putString("category", category);
                        send("te_contest_withdraw", args);
                    }));
            withdraw.active = mine;
        } else if ("voting".equals(phase)) {
            Button vote = addRenderableWidget(new CrystalButton(left + 14, top + H - 26, 170, 16,
                    Component.translatable("screen.amemaru.town_events.contest.vote"), b -> {
                        CompoundTag picked = selectedEntry();
                        if (picked != null && picked.hasUUID("who")) {
                            CompoundTag args = new CompoundTag();
                            args.putString("category", category);
                            args.putUUID("target", picked.getUUID("who"));
                            send("te_contest_vote", args);
                        }
                    }));
            vote.active = sel != null && !sel.getBoolean("mine") && !sel.getBoolean("myVote");
        }
    }

    private void initProgram() {
        CompoundTag program = data.getCompound("program");
        boolean open = "open".equals(program.getString("phase"));
        int max = Math.max(1, program.getInt("max"));
        field = new EditBox(font, left + 14, top + 64, W - 150, 14, Component.translatable("screen.amemaru.town_events.tab.program"));
        field.setMaxLength(max);
        field.setValue(draft);
        field.setResponder(text -> {
            draft = text;
            if (write != null) {
                write.active = open && !text.isBlank();
            }
        });
        field.active = open;
        field.setEditable(open);
        addRenderableWidget(field);
        write = addRenderableWidget(new CrystalButton(left + W - 130, top + 63, 54, 16,
                Component.translatable("screen.amemaru.town_events.program.write"), b -> {
                    String text = draft.strip();
                    if (!text.isEmpty()) {
                        CompoundTag args = new CompoundTag();
                        args.putString("text", text);
                        send("te_program_set", args);
                        draft = "";
                        if (field != null) {
                            field.setValue("");
                        }
                    }
                }));
        write.active = open && !draft.isBlank();
        Button clear = addRenderableWidget(new CrystalButton(left + W - 70, top + 63, 56, 16,
                Component.translatable("screen.amemaru.town_events.program.clear"), b -> send("te_program_clear")));
        clear.active = open && !program.getString("mine").isEmpty();
    }

    private void initToday() {
        ListTag rows = data.getList("today", Tag.TAG_COMPOUND);
        int y = top + 44;
        for (Tag t : rows) {
            CompoundTag row = (CompoundTag) t;
            String button = row.getString("button");
            if (!button.isEmpty()) {
                String action = switch (button) {
                    case "showcase" -> "te_showcase";
                    case "lecture" -> "te_lecture";
                    default -> "te_crystal";
                };
                addRenderableWidget(new CrystalButton(left + W - 120, y + 6, 104, 16,
                        Component.translatable("screen.amemaru.town_events.today.button." + button), b -> send(action)));
            }
            y += TODAY_ROW;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (field != null) {
            field.tick();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ================================================================ 操作

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int tw = tabWidth();
        for (int i = 0; i < TABS.length; i++) {
            int tx = left + 12 + i * (tw + 2);
            if (mouseX >= tx && mouseX < tx + tw && mouseY >= top + 20 && mouseY < top + 34) {
                if (!TABS[i].equals(tab)) {
                    tab = TABS[i];
                    selected = "";
                    rebuildWidgets();
                }
                return true;
            }
        }
        if ("contest".equals(tab) && mouseX >= left + 12 && mouseX < left + W - 12 && mouseY >= top + 84
                && mouseY < top + 84 + ENTRY_ROWS * ENTRY_ROW) {
            ListTag list = data.getCompound("contest").getList(category, Tag.TAG_COMPOUND);
            int index = entryScroll + (int) ((mouseY - (top + 84)) / ENTRY_ROW);
            if (index >= 0 && index < list.size() && list.getCompound(index).hasUUID("who")) {
                selected = list.getCompound(index).getUUID("who").toString();
                rebuildWidgets();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int step = delta > 0 ? -1 : 1;
        if ("contest".equals(tab)) {
            int size = data.getCompound("contest").getList(category, Tag.TAG_COMPOUND).size();
            entryScroll = Mth.clamp(entryScroll + step, 0, Math.max(0, size - ENTRY_ROWS));
            return true;
        }
        if ("program".equals(tab)) {
            int size = data.getCompound("program").getList("list", Tag.TAG_COMPOUND).size();
            programScroll = Mth.clamp(programScroll + step, 0, Math.max(0, size - PROGRAM_ROWS));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    // ================================================================ 描く

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        UiStyle.panel(graphics, left, top, left + W, top + H);
        graphics.drawCenteredString(font, title, left + W / 2, top + 7, UiStyle.TEXT_HEADER);
        String day = Component.translatable("screen.amemaru.guild.day", data.getInt("day")).getString();
        graphics.drawString(font, day, left + 12, top + 7, UiStyle.TEXT_DIM, false);
        int tw = tabWidth();
        for (int i = 0; i < TABS.length; i++) {
            int tx = left + 12 + i * (tw + 2);
            boolean on = TABS[i].equals(tab);
            boolean hover = mouseX >= tx && mouseX < tx + tw && mouseY >= top + 20 && mouseY < top + 34;
            UiStyle.card(graphics, tx, top + 20, tx + tw, top + 34, on ? 0x8FD3FF : 0x3E5274, on);
            Component label = Component.translatable("screen.amemaru.town_events.tab." + TABS[i]);
            graphics.drawCenteredString(font, label, tx + tw / 2, top + 23, on ? UiStyle.TEXT_GOLD : hover ? UiStyle.TEXT : UiStyle.TEXT_DIM);
        }
        ItemStack hovered = ItemStack.EMPTY;
        switch (tab) {
            case "delivery" -> hovered = renderDelivery(graphics, mouseX, mouseY);
            case "contest" -> hovered = renderContest(graphics, mouseX, mouseY);
            case "program" -> renderProgram(graphics);
            case "today" -> renderToday(graphics);
            default -> {
            }
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        if (!hovered.isEmpty()) {
            graphics.renderTooltip(font, hovered, mouseX, mouseY);
        }
    }

    /** 画面に出す全員納品：受付中のもの。なければ、いちばん新しい（受付前でない）もの。 */
    private CompoundTag shownDelivery() {
        CompoundTag delivery = data.getCompound("delivery");
        String current = delivery.getString("current");
        CompoundTag last = null;
        for (Tag t : delivery.getList("list", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) t;
            if (one.getString("id").equals(current)) {
                return one;
            }
            if (!"locked".equals(one.getString("status"))) {
                last = one;
            }
        }
        return last;
    }

    private static Item item(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        Item item = rl == null ? null : ForgeRegistries.ITEMS.getValue(rl);
        return item == null ? Items.AIR : item;
    }

    private ItemStack renderDelivery(GuiGraphics graphics, int mouseX, int mouseY) {
        ItemStack hovered = ItemStack.EMPTY;
        int x = left + 16;
        int y = top + 42;
        CompoundTag shown = shownDelivery();
        if (shown == null) {
            UiStyle.wrapped(graphics, font, Component.translatable("screen.amemaru.town_events.delivery.none").getString(), x, y, W - 32,
                    UiStyle.TEXT_DIM, 3);
            return hovered;
        }
        graphics.drawString(font, shown.getString("name"), x, y, UiStyle.TEXT_GOLD, false);
        String period = Component.translatable("screen.amemaru.town_events.delivery.period", shown.getString("theme"), shown.getInt("start"),
                shown.getInt("end")).getString();
        graphics.drawString(font, period, left + W - 16 - font.width(period), y, UiStyle.TEXT_DIM, false);
        y += 12;
        String status = shown.getString("status");
        Component state = switch (status) {
            case "open" -> Component.translatable("screen.amemaru.town_events.delivery.open", shown.getInt("percent"), shown.getInt("end"));
            case "done" -> Component.translatable("screen.amemaru.town_events.delivery.done", shown.getInt("doneDay"));
            default -> Component.translatable("screen.amemaru.town_events.delivery.closed", shown.getInt("percent"));
        };
        graphics.drawString(font, state, x, y, "done".equals(status) ? UiStyle.TEXT_GOOD : "open".equals(status) ? UiStyle.TEXT : UiStyle.TEXT_BAD,
                false);
        y += 11;
        UiStyle.wrapped(graphics, font, Component.translatable("screen.amemaru.town_events.delivery.result", shown.getString("result")).getString(),
                x, y, W - 32, UiStyle.TEXT_DIM, 1);
        y += 14;
        int listW = 220;
        for (Tag t : shown.getList("items", Tag.TAG_COMPOUND)) {
            CompoundTag it = (CompoundTag) t;
            ItemStack stack = new ItemStack(item(it.getString("item")));
            UiStyle.card(graphics, x - 2, y - 2, x + listW, y + 30, 0x8FD3FF, false);
            graphics.renderItem(stack, x + 2, y + 2);
            if (mouseX >= x + 2 && mouseX < x + 18 && mouseY >= y + 2 && mouseY < y + 18) {
                hovered = stack;
            }
            long goal = Math.max(1L, it.getLong("goal"));
            long delivered = it.getLong("delivered");
            graphics.drawString(font, stack.getHoverName(), x + 22, y + 2, UiStyle.TEXT, false);
            String numbers = String.format("%,d / %,d", Math.min(delivered, goal), goal);
            graphics.drawString(font, numbers, x + listW - 4 - font.width(numbers), y + 2, UiStyle.TEXT_GOLD, false);
            int barX = x + 22;
            int barW = listW - 28;
            graphics.fill(barX, y + 14, barX + barW, y + 19, 0xFF1B2030);
            graphics.fill(barX, y + 14, barX + (int) Math.round(barW * Math.min(1.0, delivered / (double) goal)), y + 19, 0xFFF2C94C);
            String have = Component.translatable("screen.amemaru.town_events.delivery.have", it.getLong("have")).getString();
            graphics.drawString(font, have, x + 22, y + 21, UiStyle.TEXT_DIM, false);
            y += 34;
        }
        String mine = Component.translatable("screen.amemaru.town_events.delivery.mine", shown.getLong("mine"), shown.getInt("people")).getString();
        graphics.drawString(font, UiStyle.clip(font, mine, W - 170), left + 150, top + H - 24, UiStyle.TEXT_GOLD, false);
        // たくさん納めた人
        int rx = x + listW + 12;
        int ry = top + 79;
        graphics.drawString(font, Component.translatable("screen.amemaru.town_events.delivery.top"), rx, ry, UiStyle.TEXT_HEADER, false);
        ry += 12;
        ListTag topList = shown.getList("top", Tag.TAG_COMPOUND);
        if (topList.isEmpty()) {
            graphics.drawString(font, Component.translatable("screen.amemaru.town_events.delivery.top_none"), rx, ry, UiStyle.TEXT_DIM, false);
        }
        int rank = 1;
        for (Tag t : topList) {
            CompoundTag p = (CompoundTag) t;
            String line = rank + ". " + UiStyle.clip(font, p.getString("name"), 70);
            graphics.drawString(font, line, rx, ry, UiStyle.TEXT, false);
            String amount = String.format("%,d", p.getLong("amount"));
            graphics.drawString(font, amount, left + W - 16 - font.width(amount), ry, UiStyle.TEXT_DIM, false);
            ry += 11;
            rank++;
        }
        // これまでの週
        int hx = left + 16;
        int hy = top + H - 12;
        for (Tag t : data.getCompound("delivery").getList("list", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) t;
            String st = one.getString("status");
            if ("locked".equals(st) || "open".equals(st)) {
                continue;
            }
            String badge = Component.translatable("screen.amemaru.town_events.delivery.badge." + st, one.getInt("order")).getString();
            graphics.drawString(font, badge, hx, hy, "done".equals(st) ? UiStyle.TEXT_GOOD : UiStyle.TEXT_DIM, false);
            hx += font.width(badge) + 10;
        }
        return hovered;
    }

    private CompoundTag selectedEntry() {
        if (selected.isEmpty()) {
            return null;
        }
        for (Tag t : data.getCompound("contest").getList(category, Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) t;
            if (one.hasUUID("who") && one.getUUID("who").toString().equals(selected)) {
                return one;
            }
        }
        return null;
    }

    private ItemStack renderContest(GuiGraphics graphics, int mouseX, int mouseY) {
        ItemStack hovered = ItemStack.EMPTY;
        CompoundTag contest = data.getCompound("contest");
        String phase = contest.getString("phase");
        int x = left + 16;
        int y = top + 40;
        Component line = switch (phase) {
            case "before" -> Component.translatable("screen.amemaru.town_events.contest.before", contest.getInt("entryDay"));
            case "entry" -> Component.translatable("screen.amemaru.town_events.contest.entry", contest.getInt("voteDay"));
            case "voting" -> Component.translatable("screen.amemaru.town_events.contest.voting");
            default -> Component.translatable("screen.amemaru.town_events.contest.done");
        };
        UiStyle.wrapped(graphics, font, line.getString(), x, y, W - 32, "voting".equals(phase) ? UiStyle.TEXT_GOLD : UiStyle.TEXT, 1);
        ListTag list = contest.getList(category, Tag.TAG_COMPOUND);
        int ly = top + 72;
        graphics.drawString(font, Component.translatable("screen.amemaru.town_events.contest.count", list.size()), x, ly, UiStyle.TEXT_HEADER, false);
        ly = top + 84;
        if (list.isEmpty()) {
            graphics.drawString(font, Component.translatable("screen.amemaru.town_events.contest.none"), x, ly + 4, UiStyle.TEXT_DIM, false);
        }
        for (int i = entryScroll; i < Math.min(list.size(), entryScroll + ENTRY_ROWS); i++) {
            CompoundTag one = list.getCompound(i);
            boolean sel = one.hasUUID("who") && one.getUUID("who").toString().equals(selected);
            UiStyle.card(graphics, x - 4, ly, left + W - 12, ly + ENTRY_ROW - 2, one.getBoolean("mine") ? 0xF2C94C : 0x8FD3FF, sel);
            ItemStack stack = ItemStack.of(one.getCompound("item"));
            graphics.renderItem(stack, x, ly + 2);
            if (mouseX >= x && mouseX < x + 16 && mouseY >= ly + 2 && mouseY < ly + 18) {
                hovered = stack;
            }
            graphics.drawString(font, UiStyle.clip(font, one.getString("itemName"), 190), x + 20, ly + 2,
                    one.getBoolean("mine") ? UiStyle.TEXT_GOLD : UiStyle.TEXT, false);
            graphics.drawString(font, UiStyle.clip(font, Component.translatable("screen.amemaru.town_events.contest.by", one.getString("name")).getString(),
                    190), x + 20, ly + 11, UiStyle.TEXT_DIM, false);
            String right = "";
            if (one.contains("votes")) {
                right = Component.translatable("screen.amemaru.town_events.contest.votes", i + 1, one.getInt("votes")).getString();
            } else if (one.getBoolean("myVote")) {
                right = Component.translatable("screen.amemaru.town_events.contest.my_vote").getString();
            } else if (one.getBoolean("mine")) {
                right = Component.translatable("screen.amemaru.town_events.contest.mine").getString();
            }
            graphics.drawString(font, right, left + W - 18 - font.width(right), ly + 6, UiStyle.TEXT_GOOD, false);
            ly += ENTRY_ROW;
        }
        if (list.size() > ENTRY_ROWS) {
            String more = (entryScroll + 1) + "-" + Math.min(list.size(), entryScroll + ENTRY_ROWS) + "/" + list.size();
            graphics.drawString(font, more, left + W - 16 - font.width(more), top + 72, UiStyle.TEXT_DIM, false);
        }
        if ("entry".equals(phase) || "voting".equals(phase)) {
            String hint = Component.translatable("entry".equals(phase) ? "screen.amemaru.town_events.contest.enter_hint"
                    : "screen.amemaru.town_events.contest.vote_hint").getString();
            graphics.drawString(font, UiStyle.clip(font, hint, W - 32), x, top + H - 42, UiStyle.TEXT_DIM, false);
        }
        return hovered;
    }

    private void renderProgram(GuiGraphics graphics) {
        CompoundTag program = data.getCompound("program");
        String phase = program.getString("phase");
        int x = left + 16;
        int y = top + 42;
        int max = Math.max(1, program.getInt("max"));
        Component line = switch (phase) {
            case "before" -> Component.translatable("screen.amemaru.town_events.program.before", program.getInt("openDay"));
            case "open" -> Component.translatable("screen.amemaru.town_events.program.open", max);
            default -> Component.translatable("screen.amemaru.town_events.program.closed");
        };
        UiStyle.wrapped(graphics, font, line.getString(), x, y, W - 32, "open".equals(phase) ? UiStyle.TEXT : UiStyle.TEXT_DIM, 2);
        String count = Math.max(0, max - draft.codePointCount(0, draft.length())) + "";
        graphics.drawString(font, count, left + 14 + W - 150 - font.width(count), top + 82, UiStyle.TEXT_DIM, false);
        String mine = program.getString("mine");
        Component mineLine = mine.isEmpty() ? Component.translatable("screen.amemaru.town_events.program.mine_none")
                : Component.translatable("screen.amemaru.town_events.program.mine", mine);
        graphics.drawString(font, UiStyle.clip(font, mineLine.getString(), W - 190), x, top + 82, mine.isEmpty() ? UiStyle.TEXT_DIM : UiStyle.TEXT_GOLD,
                false);
        UiStyle.divider(graphics, left + 8, left + W - 8, top + 95);
        ListTag list = program.getList("list", Tag.TAG_COMPOUND);
        graphics.drawString(font, Component.translatable("screen.amemaru.town_events.program.count", list.size()), x, top + 99, UiStyle.TEXT_HEADER,
                false);
        int ly = top + 112;
        if (list.isEmpty()) {
            graphics.drawString(font, Component.translatable("screen.amemaru.town_events.program.none"), x, ly, UiStyle.TEXT_DIM, false);
        }
        for (int i = programScroll; i < Math.min(list.size(), programScroll + PROGRAM_ROWS); i++) {
            CompoundTag one = list.getCompound(i);
            String name = UiStyle.clip(font, one.getString("name"), 90);
            graphics.drawString(font, name, x, ly, one.getBoolean("mine") ? UiStyle.TEXT_GOLD : UiStyle.TEXT_HEADER, false);
            String text = "「" + one.getString("text") + "」" + (one.getBoolean("presented")
                    ? Component.translatable("screen.amemaru.town_events.program.presented").getString() : "");
            graphics.drawString(font, UiStyle.clip(font, text, W - 140), x + 96, ly, UiStyle.TEXT, false);
            ly += PROGRAM_ROW;
        }
        if (list.size() > PROGRAM_ROWS) {
            String more = (programScroll + 1) + "-" + Math.min(list.size(), programScroll + PROGRAM_ROWS) + "/" + list.size();
            graphics.drawString(font, more, left + W - 16 - font.width(more), top + 99, UiStyle.TEXT_DIM, false);
        }
    }

    private void renderToday(GuiGraphics graphics) {
        ListTag rows = data.getList("today", Tag.TAG_COMPOUND);
        int x = left + 16;
        int y = top + 44;
        if (rows.isEmpty()) {
            UiStyle.wrapped(graphics, font, Component.translatable("screen.amemaru.town_events.today.none").getString(), x, y, W - 32,
                    UiStyle.TEXT_DIM, 3);
            return;
        }
        for (Tag t : rows) {
            CompoundTag row = (CompoundTag) t;
            String id = row.getString("id");
            boolean on = row.getBoolean("on");
            UiStyle.card(graphics, x - 4, y, left + W - 12, y + TODAY_ROW - 3, on ? 0xF2C94C : 0x3E5274, on);
            graphics.drawString(font, Component.translatable("event.amemaru." + id), x, y + 3, on ? UiStyle.TEXT_GOLD : UiStyle.TEXT, false);
            String day = Component.translatable("screen.amemaru.guild.day", row.getInt("day")).getString();
            String state = Component.translatable(on ? "screen.amemaru.town_events.today.on"
                    : row.getBoolean("held") ? "screen.amemaru.town_events.today.held" : "screen.amemaru.town_events.today.not_yet").getString();
            graphics.drawString(font, day + "　" + state, x + 120, y + 3, on ? UiStyle.TEXT_GOOD : UiStyle.TEXT_DIM, false);
            String desc = Component.translatable("screen.amemaru.town_events.today." + id).getString();
            if ("crystal_night".equals(id) && row.getInt("answer") > 0) {
                desc = Component.translatable("screen.amemaru.town_events.today.answered",
                        Component.translatable("town_event.amemaru.crystal.answer." + row.getInt("answer"))).getString();
            } else if ("job_showcase".equals(id) && row.getBoolean("mine")) {
                desc = Component.translatable("screen.amemaru.town_events.today.showcased").getString();
            } else if ("job_showcase".equals(id) && on && !row.getBoolean("promoted")) {
                desc = Component.translatable("screen.amemaru.town_events.today.not_promoted").getString();
            }
            int textW = row.getString("button").isEmpty() ? W - 40 : W - 150;
            UiStyle.wrapped(graphics, font, desc, x, y + 15, textW, UiStyle.TEXT_DIM, 2);
            y += TODAY_ROW;
        }
    }

    /** 自動の確認の写真で、タブを変える。 */
    public void ciTab(String next) {
        tab = validTab(next);
        rebuildWidgets();
    }
}
