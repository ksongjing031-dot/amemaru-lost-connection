package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.client.screen.UiStyle;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * 11階「灼熱の坑道」の画面の表示（11月30日）【補完】。
 *
 * <ul>
 *   <li>熱の帯（{@code HeatS2C}）：HUDのすぐ上の右。黄から赤へ。足が遅くなるしきい（50・75）に目盛り。熱いと、ゆらめく。
 *       冷えて0になると、少しして消える</li>
 *   <li>線路のようす（{@code TracksS2C}）：右の真ん中。分かれ道ごとに、切り替わっているか・残りの秒・行き先。今のままで荷車が
 *       着く所と、先頭の荷車がつぎの分かれ道に着くまでの秒。選鉱場の奥の門が開いたか</li>
 * </ul>
 */
public final class ClientMine {
    public static final IGuiOverlay HEAT = ClientMine::renderHeat;
    public static final IGuiOverlay TRACKS = ClientMine::renderTracks;
    private static final int BAR_W = 81;
    private static final int PANEL_W = 150;

    private static float heat;
    private static float max = 100.0F;
    private static int tier;
    private static float slow;
    private static long zeroSince = Long.MIN_VALUE;
    private static float shown;
    private static CompoundTag tracks = new CompoundTag();
    private static long tracksAt;

    private ClientMine() {
    }

    public static void handleHeat(float value, float maximum, int heatTier, float slowRatio) {
        heat = value;
        max = Math.max(1.0F, maximum);
        tier = heatTier;
        slow = slowRatio;
        if (value <= 0.0F) {
            if (zeroSince == Long.MIN_VALUE) {
                zeroSince = Util.getMillis();
            }
        } else {
            zeroSince = Long.MIN_VALUE;
        }
    }

    public static void handleTracks(CompoundTag data) {
        tracks = data;
        tracksAt = Util.getMillis();
    }

    /** 熱の割合（0〜1。火の粉の量に使う）。 */
    public static float heatRatio() {
        return Mth.clamp(heat / max, 0.0F, 1.0F);
    }

    /** 線路のようす（CIの写真・自動テスト）。 */
    public static CompoundTag tracks() {
        return tracks;
    }

    private static void renderHeat(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.player == null || minecraft.player.isSpectator()) {
            return;
        }
        long now = Util.getMillis();
        if (heat <= 0.0F && (zeroSince == Long.MIN_VALUE || now - zeroSince > 2500L)) {
            shown = 0.0F;
            return;
        }
        shown += (heatRatio() - shown) * 0.25F;
        Font font = minecraft.font;
        int right = width / 2 + 91;
        int left = right - BAR_W;
        int y = height - gui.rightHeight - 9;
        // 字（熱）と、遅くなっている割合
        Component label = slow > 0.001F
                ? Component.translatable("hud.amemaru.heat.slow", Math.round(heat), Math.round(slow * 100.0F))
                : Component.translatable("hud.amemaru.heat", Math.round(heat));
        int color = tier >= 3 ? 0xFFFF5A3C : tier >= 2 ? 0xFFFF8A3C : tier >= 1 ? 0xFFFFB45A : 0xFFFFE2A0;
        graphics.drawString(font, label, left - font.width(label) - 3, y - 1, color, true);
        graphics.fill(left - 1, y - 1, right + 1, y + 6, 0xFF120A08);
        graphics.fill(left, y, right, y + 5, 0xFF2A1A14);
        int fill = Math.round((BAR_W) * shown);
        for (int i = 0; i < fill; i++) {
            float t = i / (float) BAR_W;
            int r = 255;
            int g = (int) (226 - 170 * t);
            int b = (int) (110 - 90 * t);
            int a = 255;
            if (tier >= 2) {
                // 熱い：ゆらめく
                float wave = 0.5F + 0.5F * Mth.sin(now / 120.0F + i * 0.35F);
                g = (int) (g * (0.85F + 0.15F * wave));
            }
            graphics.fill(left + i, y, left + i + 1, y + 5, (a << 24) | (r << 16) | (Mth.clamp(g, 0, 255) << 8) | Mth.clamp(b, 0, 255));
        }
        // しきいの目盛り（50・75）
        for (float mark : new float[]{0.5F, 0.75F}) {
            int x = left + Math.round(BAR_W * mark);
            graphics.fill(x, y - 1, x + 1, y + 6, 0xFFFFF2A8);
        }
        if (tier >= 3 && (now / 300L) % 2 == 0) {
            graphics.fill(left - 1, y - 1, right + 1, y, 0xFFFF5A3C);
            graphics.fill(left - 1, y + 5, right + 1, y + 6, 0xFFFF5A3C);
        }
        gui.rightHeight += 10;
    }

    private static void renderTracks(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.player == null || tracks.isEmpty() || Util.getMillis() - tracksAt > 3000L) {
            return;
        }
        Font font = minecraft.font;
        ListTag js = tracks.getList("j", Tag.TAG_COMPOUND);
        boolean hasCart = tracks.contains("cart");
        boolean hasDest = tracks.contains("dest");
        int rows = js.size() + (hasCart ? 1 : 0) + (hasDest ? 1 : 0) + (tracks.contains("open") ? 1 : 0);
        int h = 16 + rows * 10 + 2;
        // 12月12日（ご指示「GUIテキストの重なりが気になる」）：右の列で、はじめの手引きの下に、同じ倍率で縮めて置く（RightColumn。
        // 前は右の真ん中で、クエストの一覧と重なることがあった）
        float panelScale = CombatHud.panelScale(height);
        CombatHud.begin(graphics, panelScale);
        int x0 = CombatHud.virtual(width, panelScale) - PANEL_W - 6;
        int y0 = RightColumn.panelTop(panelScale);
        UiStyle.panel(graphics, x0, y0, x0 + PANEL_W, RightColumn.floorPanel(y0 + h, PANEL_W, panelScale));
        graphics.drawString(font, Component.translatable("hud.amemaru.tracks.head", tracks.getString("name")), x0 + 6, y0 + 4,
                UiStyle.TEXT_GOLD, false);
        int y = y0 + 16;
        for (int i = 0; i < js.size(); i++) {
            CompoundTag j = js.getCompound(i);
            boolean on = j.getBoolean("s");
            Component line = j.contains("jam")
                    ? Component.translatable("hud.amemaru.tracks.jammed", j.getString("n"), j.getInt("jam"))
                    : on
                    ? Component.translatable("hud.amemaru.tracks.switched", j.getString("n"), j.getString("to"), j.getInt("t"))
                    : Component.translatable("hud.amemaru.tracks.normal", j.getString("n"), j.getString("to"));
            graphics.drawString(font, line, x0 + 6, y, j.contains("jam") ? 0xFFFF6A5A : on ? 0xFFFFB45A : 0xFFD8DEE8, false);
            y += 10;
        }
        if (hasDest) {
            boolean goal = tracks.getBoolean("goal");
            graphics.drawString(font, Component.translatable("hud.amemaru.tracks.dest", tracks.getString("dest")), x0 + 6, y,
                    goal ? 0xFF8CF0A0 : UiStyle.TEXT_DIM, false);
            y += 10;
        }
        if (hasCart) {
            graphics.drawString(font, Component.translatable("hud.amemaru.tracks.cart", tracks.getString("cart"), tracks.getInt("eta")), x0 + 6, y,
                    UiStyle.TEXT_HEADER, false);
            y += 10;
        }
        if (tracks.contains("open")) {
            boolean open = tracks.getBoolean("open");
            graphics.drawString(font, Component.translatable(open ? "hud.amemaru.tracks.open" : "hud.amemaru.tracks.closed"), x0 + 6, y,
                    open ? 0xFF8CF0A0 : UiStyle.TEXT_DIM, false);
        }
        CombatHud.end(graphics);
    }
}
