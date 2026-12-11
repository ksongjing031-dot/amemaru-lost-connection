package jp.amemaru.lostconnection.client.screen;

import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.c2s.ReplayMemoryC2S;
import jp.amemaru.lostconnection.network.s2c.ReplayListS2C;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 大結晶の「記憶の再生」（Phase 0-A 14章：見逃したストーリーイベントの演出を、自分の画面だけで再生する）。
 * 本人が見たものと、サーバーで起きたものが並ぶ。選ぶと、その演出が自分の画面だけで流れる。
 *
 * <p>12月6日のご要望「過去に見たムービーなどを見ようとしても画面からはみ出ていて見れないものがある」：前は全部を1列に並べ、
 * 一覧の高さを出来事の数で決めていたので、16階までで180ほどになると、画面の上下からはみ出して選べなかった。今は、
 * 枠を画面の大きさに合わせ、左に組（はじまり・1階〜・街）、右に選んだ組の出来事を出す。入りきらない分は、ホイール・
 * 右のつまみ・上下の矢印キーで送る（左右の矢印キーで組を移る）。はじめは、いちばん最後に見た出来事の組を開いて、そこまで送っておく。</p>
 */
public class ReplayScreen extends Screen {
    private static final int MAX_W = 380;
    private static final int MAX_H = 236;
    private static final int GROUP_W = 72;
    private static final int GROUP_ROW = 14;
    private static final int ROW_H = 20;
    private static final int BAR_W = 4;

    private final ReplayListS2C data;
    /** 組（並びの順）と、その組の出来事の番号。 */
    private final Map<String, List<Integer>> groups = new LinkedHashMap<>();
    private final List<String> groupOrder = new ArrayList<>();
    private int groupIndex;
    private int groupScroll;
    private int entryScroll;
    private boolean placed;
    private boolean dragging;

    // 枠（init で決める）
    private int left;
    private int top;
    private int right;
    private int bottom;

    public ReplayScreen(ReplayListS2C data) {
        super(Component.translatable("screen.amemaru.replay"));
        this.data = data;
        for (int i = 0; i < data.entries().size(); i++) {
            groups.computeIfAbsent(data.entries().get(i).group(), key -> new ArrayList<>()).add(i);
        }
        groupOrder.addAll(groups.keySet());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        int w = Math.min(MAX_W, width - 16);
        int h = Math.min(MAX_H, height - 16);
        left = (width - w) / 2;
        top = (height - h) / 2;
        right = left + w;
        bottom = top + h;
        if (!placed) {
            placed = true;
            // はじめは、いちばん最後に見た出来事の組を開き、その出来事が見えるところまで送る
            int focus = data.focus();
            if (focus >= 0 && focus < data.entries().size()) {
                groupIndex = Math.max(0, groupOrder.indexOf(data.entries().get(focus).group()));
                List<Integer> list = currentEntries();
                int at = list.indexOf(focus);
                entryScroll = Math.max(0, at - entryRows() + 1);
            } else {
                groupIndex = Math.max(0, groupOrder.size() - 1);
            }
            groupScroll = Math.max(0, groupIndex - groupRows() + 1);
        }
        clampScroll();
    }

    // ---------------------------------------------------------------- 位置

    private int listTop() {
        return top + 28;
    }

    private int listBottom() {
        return bottom - 18;
    }

    private int groupRows() {
        return Math.max(1, (listBottom() - listTop()) / GROUP_ROW);
    }

    private int entryRows() {
        return Math.max(1, (listBottom() - listTop()) / ROW_H);
    }

    private int groupX0() {
        return left + 8;
    }

    private int groupX1() {
        return left + 8 + GROUP_W;
    }

    private int entryX0() {
        return groupX1() + 12;
    }

    private int entryX1() {
        return right - 10 - BAR_W - 4;
    }

    private int barX0() {
        return right - 10 - BAR_W;
    }

    private List<Integer> currentEntries() {
        if (groupOrder.isEmpty()) {
            return List.of();
        }
        return groups.get(groupOrder.get(Mth.clamp(groupIndex, 0, groupOrder.size() - 1)));
    }

    private void clampScroll() {
        groupIndex = Mth.clamp(groupIndex, 0, Math.max(0, groupOrder.size() - 1));
        groupScroll = Mth.clamp(groupScroll, 0, Math.max(0, groupOrder.size() - groupRows()));
        entryScroll = Mth.clamp(entryScroll, 0, Math.max(0, currentEntries().size() - entryRows()));
    }

    private void selectGroup(int index) {
        if (index < 0 || index >= groupOrder.size() || index == groupIndex) {
            return;
        }
        groupIndex = index;
        entryScroll = 0;
        // 選んだ組が、左の列で見えるように
        if (groupIndex < groupScroll) {
            groupScroll = groupIndex;
        } else if (groupIndex >= groupScroll + groupRows()) {
            groupScroll = groupIndex - groupRows() + 1;
        }
        clampScroll();
    }

    /** 組の名前（はじまり・16階・街・そのほか）。 */
    private static Component groupName(String group) {
        if (group.equals("ch1") || group.equals("town")) {
            return Component.translatable("screen.amemaru.replay.group." + group);
        }
        if (group.startsWith("floor")) {
            try {
                return Component.translatable("screen.amemaru.replay.group.floor", Integer.parseInt(group.substring(5)));
            } catch (NumberFormatException ignored) {
                // そのほか
            }
        }
        return Component.translatable("screen.amemaru.replay.group.other");
    }

    // ---------------------------------------------------------------- 描く

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        UiStyle.panel(graphics, left, top, right, bottom);
        String heading = Component.translatable("screen.amemaru.replay.title").getString();
        graphics.drawString(font, UiStyle.clip(font, heading, right - left - 20), left + 10, top + 8, UiStyle.TEXT_HEADER, false);
        UiStyle.divider(graphics, left + 8, right - 8, top + 21);
        if (data.entries().isEmpty()) {
            graphics.drawString(font, Component.translatable("screen.amemaru.replay.none"), left + 14, listTop() + 6, UiStyle.TEXT_DIM, false);
        } else {
            renderGroups(graphics, mouseX, mouseY);
            graphics.fill(groupX1() + 5, listTop(), groupX1() + 6, listBottom(), 0x603E5274);
            renderEntries(graphics, mouseX, mouseY);
        }
        String hint = Component.translatable("screen.amemaru.replay.hint").getString();
        List<Integer> list = currentEntries();
        String range = "";
        if (list.size() > entryRows()) {
            range = Component.translatable("screen.amemaru.replay.range", entryScroll + 1, Math.min(list.size(), entryScroll + entryRows()),
                    list.size()).getString();
            graphics.drawString(font, range, right - 10 - font.width(range), bottom - 13, UiStyle.TEXT_DIM, false);
        }
        int hintW = right - left - 20 - (range.isEmpty() ? 0 : font.width(range) + 8);
        graphics.drawString(font, UiStyle.clip(font, hint, hintW), left + 10, bottom - 13, UiStyle.TEXT_DIM, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderGroups(GuiGraphics graphics, int mouseX, int mouseY) {
        int x0 = groupX0();
        int x1 = groupX1();
        int rows = groupRows();
        for (int i = groupScroll; i < Math.min(groupOrder.size(), groupScroll + rows); i++) {
            int y = listTop() + (i - groupScroll) * GROUP_ROW;
            boolean on = i == groupIndex;
            boolean hover = !on && mouseX >= x0 && mouseX < x1 && mouseY >= y && mouseY < y + GROUP_ROW - 1;
            if (on) {
                graphics.fill(x0, y, x1, y + GROUP_ROW - 1, 0x603E5274);
                graphics.fill(x0, y, x0 + 1, y + GROUP_ROW - 1, 0xFFFFF2A8);
            } else if (hover) {
                graphics.fill(x0, y, x1, y + GROUP_ROW - 1, 0x302A3B5C);
            }
            String group = groupOrder.get(i);
            String count = String.valueOf(groups.get(group).size());
            int nameW = x1 - x0 - 8 - font.width(count) - (groupOrder.size() > rows ? BAR_W + 2 : 0);
            graphics.drawString(font, UiStyle.clip(font, groupName(group).getString(), nameW), x0 + 4, y + 3,
                    on ? UiStyle.TEXT_GOLD : UiStyle.TEXT, false);
            int countRight = x1 - 3 - (groupOrder.size() > rows ? BAR_W + 2 : 0);
            graphics.drawString(font, count, countRight - font.width(count), y + 3, UiStyle.TEXT_DIM, false);
        }
        if (groupOrder.size() > rows) {
            scrollbar(graphics, x1 - BAR_W, listTop(), listTop() + rows * GROUP_ROW - 1, groupScroll, rows, groupOrder.size());
        }
    }

    private void renderEntries(GuiGraphics graphics, int mouseX, int mouseY) {
        List<Integer> list = currentEntries();
        int x0 = entryX0();
        int x1 = entryX1();
        int rows = entryRows();
        for (int i = entryScroll; i < Math.min(list.size(), entryScroll + rows); i++) {
            int index = list.get(i);
            int y = listTop() + (i - entryScroll) * ROW_H;
            int y1 = y + ROW_H - 4;
            boolean hover = !dragging && mouseX >= x0 && mouseX <= x1 && mouseY >= y && mouseY <= y1;
            UiStyle.card(graphics, x0, y, x1, y1, hover ? 0xFFF2A8 : 0x8FD3FF, hover);
            graphics.drawString(font, UiStyle.clip(font, data.entries().get(index).title(), x1 - x0 - 16), x0 + 8, y + 4,
                    hover ? UiStyle.TEXT_GOLD : UiStyle.TEXT, false);
        }
        if (list.size() > rows) {
            scrollbar(graphics, barX0(), listTop(), listTop() + rows * ROW_H - 4, entryScroll, rows, list.size());
        }
    }

    /** つまみ（入りきらないときだけ）。 */
    private static void scrollbar(GuiGraphics graphics, int x0, int y0, int y1, int first, int visible, int total) {
        graphics.fill(x0, y0, x0 + BAR_W, y1, 0x60000000);
        int[] thumb = thumb(y0, y1, first, visible, total);
        graphics.fill(x0, thumb[0], x0 + BAR_W, thumb[1], 0xFF8FD3FF);
        graphics.fill(x0, thumb[0], x0 + BAR_W, thumb[0] + 1, 0xFFBFEFFF);
    }

    private static int[] thumb(int y0, int y1, int first, int visible, int total) {
        int track = y1 - y0;
        int size = Math.max(10, Math.round(track * (float) visible / Math.max(1, total)));
        int room = Math.max(0, track - size);
        int max = Math.max(1, total - visible);
        int at = y0 + Math.round(room * (float) first / max);
        return new int[]{at, at + size};
    }

    // ---------------------------------------------------------------- 操作

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int step = delta > 0 ? -1 : 1;
        if (mouseX < groupX1() + 6) {
            groupScroll += step;
        } else {
            entryScroll += step;
        }
        clampScroll();
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && !data.entries().isEmpty()) {
            // 左の組
            int rows = groupRows();
            if (mouseX >= groupX0() && mouseX < groupX1() && mouseY >= listTop() && mouseY < listTop() + rows * GROUP_ROW) {
                if (groupOrder.size() > rows && mouseX >= groupX1() - BAR_W - 1) {
                    groupScroll = scrollAt(mouseY, listTop(), listTop() + rows * GROUP_ROW - 1, rows, groupOrder.size());
                    clampScroll();
                    return true;
                }
                selectGroup(groupScroll + (int) ((mouseY - listTop()) / GROUP_ROW));
                return true;
            }
            // 右のつまみ
            List<Integer> list = currentEntries();
            int entryRows = entryRows();
            int barBottom = listTop() + entryRows * ROW_H - 4;
            if (list.size() > entryRows && mouseX >= barX0() - 2 && mouseX <= barX0() + BAR_W + 2 && mouseY >= listTop() && mouseY <= barBottom) {
                dragging = true;
                entryScroll = scrollAt(mouseY, listTop(), barBottom, entryRows, list.size());
                clampScroll();
                return true;
            }
            // 出来事
            for (int i = entryScroll; i < Math.min(list.size(), entryScroll + entryRows); i++) {
                int y = listTop() + (i - entryScroll) * ROW_H;
                if (mouseX >= entryX0() && mouseX <= entryX1() && mouseY >= y && mouseY <= y + ROW_H - 4) {
                    ModNetwork.sendToServer(new ReplayMemoryC2S(data.entries().get(list.get(i)).event()));
                    onClose();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging) {
            List<Integer> list = currentEntries();
            entryScroll = scrollAt(mouseY, listTop(), listTop() + entryRows() * ROW_H - 4, entryRows(), list.size());
            clampScroll();
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    /** つまみの高さ {@code mouseY} に当たる、はじめの行。 */
    private static int scrollAt(double mouseY, int y0, int y1, int visible, int total) {
        float t = (float) ((mouseY - y0) / Math.max(1, y1 - y0));
        return Math.round(Mth.clamp(t, 0.0F, 1.0F) * Math.max(0, total - visible));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        switch (keyCode) {
            case GLFW.GLFW_KEY_UP -> entryScroll--;
            case GLFW.GLFW_KEY_DOWN -> entryScroll++;
            case GLFW.GLFW_KEY_PAGE_UP -> entryScroll -= entryRows();
            case GLFW.GLFW_KEY_PAGE_DOWN -> entryScroll += entryRows();
            case GLFW.GLFW_KEY_LEFT -> selectGroup(groupIndex - 1);
            case GLFW.GLFW_KEY_RIGHT -> selectGroup(groupIndex + 1);
            default -> {
                return super.keyPressed(keyCode, scanCode, modifiers);
            }
        }
        clampScroll();
        return true;
    }

    // ---------------------------------------------------------------- 自動の確認

    /** 自動の確認の写真で、組を開く。 */
    public void ciSelect(String group) {
        int index = groupOrder.indexOf(group);
        if (index >= 0) {
            selectGroup(index);
        }
    }
}
