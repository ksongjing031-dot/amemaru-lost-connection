package jp.amemaru.lostconnection.client.screen;

import jp.amemaru.lostconnection.client.BoardClient;
import jp.amemaru.lostconnection.client.ClientConnection;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

/**
 * 寄せ書き（12月7日。Phase 0-A 16章「大結晶に一人一言（20字以内）。17日目から受付。決戦の『答えの光』に使う」）。大結晶の輝きの画面の
 * 「寄せ書き」から開く。上：ひとことを書いて刻む（20字まで。書きなおせる）。下：みんなのことば（新しい順。ページ送りとホイール）。
 */
public class BoardScreen extends Screen {
    private static final int W = 320;
    private static final int H = 232;
    /** 1ページの行の数（2列）。 */
    private static final int ROWS = 11;
    private static final int PER_PAGE = ROWS * 2;

    private int left;
    private int top;
    private int page;
    private EditBox field;
    private Button write;
    private static String draft = "";

    public BoardScreen() {
        super(Component.translatable("screen.amemaru.board.title"));
    }

    /** 中身が新しくなった（刻んだあと）。 */
    public void refresh() {
        rebuildWidgets();
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = Math.max(4, (height - H) / 2);
        CompoundTag data = BoardClient.board();
        boolean open = data.getBoolean("open");
        int max = Math.max(1, data.getInt("max"));
        addRenderableWidget(new CrystalButton(left + W - 20, top + 5, 14, 12, Component.literal("×"), b -> onClose()));
        field = new EditBox(font, left + 12, top + 46, W - 84, 14, Component.translatable("screen.amemaru.board.title"));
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
        write = addRenderableWidget(new CrystalButton(left + W - 66, top + 45, 54, 16, Component.translatable("screen.amemaru.board.write"), b -> {
            String text = draft.strip();
            if (!text.isEmpty()) {
                CompoundTag args = new CompoundTag();
                args.putString("text", text);
                ClientConnection.send("board_write", args);
                draft = "";
                field.setValue("");
            }
        }));
        write.active = open && !draft.isBlank();
        int pages = pages();
        page = Math.max(0, Math.min(page, pages - 1));
        if (pages > 1) {
            addRenderableWidget(new CrystalButton(left + W / 2 - 54, top + H - 20, 20, 14, Component.literal("◀"), b -> {
                page = Math.max(0, page - 1);
            }));
            addRenderableWidget(new CrystalButton(left + W / 2 + 34, top + H - 20, 20, 14, Component.literal("▶"), b -> {
                page = Math.min(pages() - 1, page + 1);
            }));
        }
    }

    private int pages() {
        int count = BoardClient.board().getList("list", Tag.TAG_COMPOUND).size();
        return Math.max(1, (count + PER_PAGE - 1) / PER_PAGE);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        page = Math.max(0, Math.min(pages() - 1, page + (delta < 0 ? 1 : -1)));
        return true;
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

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        UiStyle.panel(graphics, left, top, left + W, top + H);
        graphics.drawCenteredString(font, title, left + W / 2, top + 7, UiStyle.TEXT_HEADER);
        CompoundTag data = BoardClient.board();
        int max = Math.max(1, data.getInt("max"));
        int x = left + 12;
        int y = top + 21;
        if (data.getBoolean("open")) {
            UiStyle.wrapped(graphics, font, Component.translatable("screen.amemaru.board.hint", max).getString(), x, y, W - 24, UiStyle.TEXT_DIM, 2);
        } else {
            graphics.drawString(font, Component.translatable("screen.amemaru.board.closed", data.getInt("openDay")), x, y, UiStyle.TEXT_BAD, false);
        }
        // 残りの字数
        String count = Math.max(0, max - draft.codePointCount(0, draft.length())) + "";
        graphics.drawString(font, count, left + W - 74 - font.width(count), top + 64, UiStyle.TEXT_DIM, false);
        y = top + 66;
        Component mine = data.contains("mine") ? Component.translatable("screen.amemaru.board.mine", "「" + data.getString("mine") + "」")
                : Component.translatable("screen.amemaru.board.mine_none");
        graphics.drawString(font, UiStyle.clip(font, mine.getString(), W - 110), x, y, data.contains("mine") ? UiStyle.TEXT_GOLD : UiStyle.TEXT_DIM,
                false);
        y += 13;
        UiStyle.divider(graphics, left + 8, left + W - 8, y);
        y += 4;
        graphics.drawString(font, Component.translatable("screen.amemaru.board.count", data.getInt("count")), x, y, UiStyle.TEXT_HEADER, false);
        y += 12;
        ListTag list = data.getList("list", Tag.TAG_COMPOUND);
        if (list.isEmpty()) {
            graphics.drawString(font, Component.translatable("screen.amemaru.board.none"), x, y + 4, UiStyle.TEXT_DIM, false);
        }
        int colW = (W - 24) / 2;
        for (int i = 0; i < PER_PAGE; i++) {
            int index = page * PER_PAGE + i;
            if (index >= list.size()) {
                break;
            }
            CompoundTag one = list.getCompound(index);
            int cx = x + (i / ROWS) * (colW + 4);
            int cy = y + (i % ROWS) * 11;
            String name = one.getString("n");
            String nameShown = UiStyle.clip(font, name, 64);
            graphics.drawString(font, nameShown, cx, cy, 0x8FB8DA, false);
            graphics.drawString(font, UiStyle.clip(font, "「" + one.getString("t") + "」", colW - 68), cx + 66, cy, UiStyle.TEXT, false);
        }
        if (pages() > 1) {
            Component pageText = Component.translatable("screen.amemaru.board.page", page + 1, pages());
            graphics.drawCenteredString(font, pageText, left + W / 2, top + H - 17, UiStyle.TEXT_DIM);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    /** 自動の確認の写真：書きかけのことばを入れる。 */
    public void ciDraft(String text) {
        draft = text;
        if (field != null) {
            field.setValue(text);
        }
    }
}
