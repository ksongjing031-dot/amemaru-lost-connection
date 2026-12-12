package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.client.screen.UiStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * 13階「崩壊した研究都市」の記録の再構成の欄（12月1日。{@code ArchiveS2C}）【補完】。
 *
 * <p>13階にいる間、画面の右上に、記録ごとの名前（記録の色）と、拾った欠片の数（光る点）を出す。欠片がそろった記録は「再構成台へ」、
 * 再構成した記録は「再構成した」。パーティで手分けして集めるので、だれが拾っても同じ欄が進む。しばらく知らせが来なければ（階を出た）、消す。</p>
 */
public final class ClientArchive {
    public static final IGuiOverlay HUD = ClientArchive::render;
    private static final int W = 150;
    /** これだけ知らせが来なければ、欄を消す（tick。サーバーは10秒ごとに送る）。 */
    private static final long STALE_TICKS = 20L * 16L;
    private static CompoundTag state = new CompoundTag();
    private static long lastUpdate;

    private ClientArchive() {
    }

    public static void handle(CompoundTag data) {
        state = data;
        Minecraft mc = Minecraft.getInstance();
        lastUpdate = mc.level == null ? 0L : mc.level.getGameTime();
    }

    /** 今のようす（CIの写真・自動テスト）。 */
    public static CompoundTag state() {
        return state;
    }

    private static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.player == null || minecraft.level == null || state.isEmpty()) {
            return;
        }
        long now = minecraft.level.getGameTime();
        if (now - lastUpdate > STALE_TICKS || now < lastUpdate - 20) {
            state = new CompoundTag();
            return;
        }
        ListTag records = state.getList("records", Tag.TAG_COMPOUND);
        if (records.isEmpty()) {
            return;
        }
        Font font = minecraft.font;
        // 12月12日（ご指示「GUIテキストの重なりが気になる」）：右の列で、はじめの手引きの下に、同じ倍率で縮めて置く（{@link RightColumn}）
        float panelScale = CombatHud.panelScale(height);
        CombatHud.begin(graphics, panelScale);
        int x0 = CombatHud.virtual(width, panelScale) - W - 6;
        int y0 = RightColumn.panelTop(panelScale);
        int rows = records.size();
        UiStyle.panel(graphics, x0, y0, x0 + W, RightColumn.floorPanel(y0 + 16 + rows * 20, W, panelScale));
        Component head = Component.translatable(state.getBoolean("open") ? "hud.amemaru.archive.head_open" : "hud.amemaru.archive.head");
        graphics.drawString(font, head, x0 + 6, y0 + 4, UiStyle.TEXT_GOLD, false);
        for (int i = 0; i < rows; i++) {
            CompoundTag one = records.getCompound(i);
            int y = y0 + 16 + i * 20;
            int color = 0xFF000000 | one.getInt("color");
            graphics.drawString(font, one.getString("name"), x0 + 6, y, color, false);
            int all = Math.max(1, one.getInt("all"));
            int have = one.getInt("have");
            boolean rebuilt = one.getBoolean("rebuilt");
            boolean bits = one.contains("got");
            int got = one.getInt("got");
            // 欠片の点（左から1番・2番…。拾った欠片の所だけ記録の色・まだの欠片は暗い。12月5日：数ではなく、どの欠片か）
            for (int k = 0; k < all; k++) {
                int px = x0 + 6 + k * 9;
                boolean taken = bits ? (got >> k & 1) != 0 : k < have;
                graphics.fill(px, y + 10, px + 7, y + 15, rebuilt || taken ? color : 0xFF2A3040);
            }
            Component tail = rebuilt ? Component.translatable("hud.amemaru.archive.rebuilt")
                    : have >= all ? Component.translatable("hud.amemaru.archive.ready")
                    : Component.translatable("hud.amemaru.archive.count", have, all);
            int tc = rebuilt ? UiStyle.TEXT_GOOD : have >= all ? UiStyle.TEXT_GOLD : UiStyle.TEXT_DIM;
            graphics.drawString(font, tail, x0 + W - 6 - font.width(tail), y + 8, tc, false);
        }
        CombatHud.end(graphics);
    }
}
