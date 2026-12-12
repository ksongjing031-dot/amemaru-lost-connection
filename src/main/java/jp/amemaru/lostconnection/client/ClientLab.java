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
 * 14階「封印された実験区画」の4つの封印の欄（12月1日。{@code LabS2C}）【補完】。
 *
 * <p>14階にいる間、画面の右上に、封印盤ごとの棟の名前と、構えの残りの秒（橙の帯）を出す。解けた封印盤は緑。警報のあとは「警報：あと何秒」。
 * 4つの封印盤がほぼ同時に構えになると解けるので、ほかの棟の仲間の残りの秒を見て、合わせる。しばらく知らせが来なければ（階を出た）、消す。
 * 知らせの間は、残りの秒を手もとで数える。</p>
 */
public final class ClientLab {
    public static final IGuiOverlay HUD = ClientLab::render;
    private static final int W = 150;
    /** これだけ知らせが来なければ、欄を消す（tick。サーバーは10秒ごとに送る。構えの間は1秒ごと）。 */
    private static final long STALE_TICKS = 20L * 16L;
    private static final int ORANGE = 0xFFFF9A3C;
    private static final int GREEN = 0xFF6EE07A;
    private static CompoundTag state = new CompoundTag();
    private static long lastUpdate;

    private ClientLab() {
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
        ListTag consoles = state.getList("consoles", Tag.TAG_COMPOUND);
        if (consoles.isEmpty()) {
            return;
        }
        long since = Math.max(0L, now - lastUpdate);
        boolean open = state.getBoolean("open");
        int locked = (int) Math.max(0L, state.getInt("locked") - since);
        int hold = Math.max(1, state.getInt("hold"));
        Font font = minecraft.font;
        // 12月12日（ご指示「GUIテキストの重なりが気になる」）：右の列で、はじめの手引きの下に、同じ倍率で縮めて置く（{@link RightColumn}）
        float panelScale = CombatHud.panelScale(height);
        CombatHud.begin(graphics, panelScale);
        int x0 = CombatHud.virtual(width, panelScale) - W - 6;
        int y0 = RightColumn.panelTop(panelScale);
        int rows = consoles.size();
        UiStyle.panel(graphics, x0, y0, x0 + W, RightColumn.floorPanel(y0 + 28 + rows * 14, W, panelScale));
        Component head = Component.translatable(open ? "hud.amemaru.lab.head_open" : "hud.amemaru.lab.head");
        graphics.drawString(font, head, x0 + 6, y0 + 4, open ? UiStyle.TEXT_GOOD : UiStyle.TEXT_GOLD, false);
        for (int i = 0; i < rows; i++) {
            CompoundTag one = consoles.getCompound(i);
            int y = y0 + 16 + i * 14;
            int left = (int) Math.max(0L, one.getInt("left") - since);
            int color = open ? GREEN : left > 0 ? ORANGE : UiStyle.TEXT_DIM;
            graphics.drawString(font, one.getString("name"), x0 + 6, y, color, false);
            // 構えの残り（橙の帯）
            int bx = x0 + 70;
            int bw = W - 76;
            graphics.fill(bx, y + 2, bx + bw, y + 7, 0xFF2A3040);
            if (open) {
                graphics.fill(bx, y + 2, bx + bw, y + 7, GREEN);
            } else if (left > 0) {
                int fill = Math.min(bw, Math.round(bw * (left / (hold * 20.0F))));
                graphics.fill(bx, y + 2, bx + fill, y + 7, ORANGE);
                String sec = Integer.toString((left + 19) / 20);
                graphics.drawString(font, sec, bx + bw - font.width(sec), y - 1, 0xFFFFFFFF, true);
            }
        }
        Component foot = open ? Component.translatable("hud.amemaru.lab.open")
                : locked > 0 ? Component.translatable("hud.amemaru.lab.locked", (locked + 19) / 20)
                : Component.translatable("hud.amemaru.lab.hold", hold);
        graphics.drawString(font, foot, x0 + 6, y0 + 18 + rows * 14, open ? UiStyle.TEXT_GOOD : locked > 0 ? 0xFFFF6A5A : UiStyle.TEXT_DIM,
                false);
        CombatHud.end(graphics);
    }
}
