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

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 15階「召喚装置の中枢」の結び門の欄と、断ち切り（12月1日。{@code NexusS2C}・{@code CutS2C}）【補完】。
 *
 * <ul>
 *   <li>15階にいる間、画面の右上に、結び門ごとの名前と結び目（ともった数 / 要る数。ともった結び目は青緑の玉）を出す。開いた門は緑。
 *       しばらく知らせが来なければ（階を出た）、消す</li>
 *   <li>断ち切られている人（{@link #isCut}）は、パーティの欄から消える（{@link PartyHud}）。自分が断ち切られていれば、仲間はひとりも
 *       見えない（パーティから一時的に外れる。Phase 0-A 10章）</li>
 * </ul>
 */
public final class ClientNexus {
    public static final IGuiOverlay HUD = ClientNexus::render;
    private static final int W = 160;
    /** これだけ知らせが来なければ、欄を消す（tick。サーバーは10秒ごとに送る）。 */
    private static final long STALE_TICKS = 20L * 16L;
    private static final int TEAL = 0xFF6EDCCB;
    private static final int GREEN = 0xFF6EE07A;
    private static CompoundTag state = new CompoundTag();
    private static long lastUpdate;
    private static final Set<UUID> CUT = new HashSet<>();

    private ClientNexus() {
    }

    public static void handle(CompoundTag data) {
        state = data;
        Minecraft mc = Minecraft.getInstance();
        lastUpdate = mc.level == null ? 0L : mc.level.getGameTime();
    }

    public static void handleCuts(List<UUID> cut) {
        CUT.clear();
        CUT.addAll(cut);
    }

    /** その人が断ち切られているか（パーティの欄から消す）。 */
    public static boolean isCut(UUID id) {
        return CUT.contains(id);
    }

    /** 自分が断ち切られているか（仲間がひとりも見えない）。 */
    public static boolean selfCut() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && CUT.contains(mc.player.getUUID());
    }

    /** 今のようす（CIの写真・自動テスト）。 */
    public static CompoundTag state() {
        return state;
    }

    public static void reset() {
        state = new CompoundTag();
        CUT.clear();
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
        ListTag gates = state.getList("gates", Tag.TAG_COMPOUND);
        if (gates.isEmpty()) {
            return;
        }
        Font font = minecraft.font;
        // 12月12日（ご指示「GUIテキストの重なりが気になる」）：右の列で、はじめの手引きの下に、同じ倍率で縮めて置く（{@link RightColumn}）
        float panelScale = CombatHud.panelScale(height);
        CombatHud.begin(graphics, panelScale);
        int x0 = CombatHud.virtual(width, panelScale) - W - 6;
        int y0 = RightColumn.panelTop(panelScale);
        int rows = gates.size();
        boolean all = true;
        for (int i = 0; i < rows; i++) {
            all &= gates.getCompound(i).getBoolean("open");
        }
        UiStyle.panel(graphics, x0, y0, x0 + W, RightColumn.floorPanel(y0 + 28 + rows * 14, W, panelScale));
        Component head = Component.translatable(all ? "hud.amemaru.nexus.head_open" : "hud.amemaru.nexus.head");
        graphics.drawString(font, head, x0 + 6, y0 + 4, all ? UiStyle.TEXT_GOOD : UiStyle.TEXT_GOLD, false);
        for (int i = 0; i < rows; i++) {
            CompoundTag one = gates.getCompound(i);
            int y = y0 + 16 + i * 14;
            boolean open = one.getBoolean("open");
            int lit = one.getInt("lit");
            int need = Math.max(1, one.getInt("need"));
            graphics.drawString(font, one.getString("name"), x0 + 6, y, open ? GREEN : UiStyle.TEXT, false);
            // 結び目の玉（ともった数は青緑・開いた門は緑）
            int bx = x0 + W - 8 - need * 10;
            for (int k = 0; k < need; k++) {
                int color = open ? GREEN : k < lit ? TEAL : 0xFF3A4250;
                int cx = bx + k * 10;
                graphics.fill(cx, y + 1, cx + 7, y + 8, 0xFF141820);
                graphics.fill(cx + 1, y + 2, cx + 6, y + 7, color);
            }
        }
        Component foot = all ? Component.translatable("hud.amemaru.nexus.open")
                : selfCut() ? Component.translatable("hud.amemaru.nexus.cut") : Component.translatable("hud.amemaru.nexus.hint");
        graphics.drawString(font, foot, x0 + 6, y0 + 18 + rows * 14, all ? UiStyle.TEXT_GOOD : selfCut() ? 0xFFFF9A8A : UiStyle.TEXT_DIM,
                false);
        CombatHud.end(graphics);
    }
}
