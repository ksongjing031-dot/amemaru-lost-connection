package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.client.screen.UiStyle;
import jp.amemaru.lostconnection.tower.FloorDefs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.ArrayList;
import java.util.List;

/**
 * 17階「記憶の庭園」のクライアント（12月6日。{@code GardenS2C}）【補完】。
 *
 * <ul>
 *   <li>記憶の花の欄：17階にいる間、画面の右上に、つぼみの門ごとの名前と咲いた数（開いた門は花の色）と、大つぼみの門の数
 *       （その日に階じゅうで咲いた花の数／要る数）を出す。いちばん近い門（門のまわりの円の中）は、明るく出す</li>
 *   <li>白い花の野：自分が白い花の野の中（またはそば）にいるとき、どれだけ白いか（{@link #whiteness}。舞う花びらに白い灰が混じる）</li>
 * </ul>
 */
public final class ClientGarden {
    public static final IGuiOverlay HUD = ClientGarden::render;
    private static final int W = 176;
    /** これだけ知らせが来なければ、欄を消す（tick。サーバーは10秒ごとに送る）。 */
    private static final long STALE_TICKS = 20L * 16L;
    private static final int PINK = 0xFFFFB6D6;
    private static CompoundTag state = new CompoundTag();
    private static long lastUpdate;
    private static List<AABB> white = List.of();
    private static Vec3 origin = Vec3.ZERO;

    private ClientGarden() {
    }

    public static void handle(CompoundTag data) {
        state = data;
        Minecraft mc = Minecraft.getInstance();
        lastUpdate = mc.level == null ? 0L : mc.level.getGameTime();
        origin = new Vec3(data.getDouble("ox"), data.getDouble("oy"), data.getDouble("oz"));
        List<AABB> boxes = new ArrayList<>();
        ListTag wh = data.getList("white", Tag.TAG_COMPOUND);
        for (int i = 0; i < wh.size(); i++) {
            CompoundTag w = wh.getCompound(i);
            boxes.add(new AABB(w.getDouble("x0"), w.getDouble("y0"), w.getDouble("z0"), w.getDouble("x1"), w.getDouble("y1"),
                    w.getDouble("z1")).move(origin));
        }
        white = List.copyOf(boxes);
    }

    /** 今のようす（CIの写真・自動テスト）。 */
    public static CompoundTag state() {
        return state;
    }

    public static void reset() {
        state = new CompoundTag();
        white = List.of();
    }

    /** 17階のようすを持っていて、まだ新しいか。 */
    public static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        if (state.isEmpty() || mc.level == null || mc.level.dimension() != FloorDefs.TOWER) {
            return false;
        }
        long now = mc.level.getGameTime();
        return now - lastUpdate <= STALE_TICKS && now >= lastUpdate - 20;
    }

    /** 雲海の面の高さ（世界の座標。ようすがなければ NaN）。 */
    public static double cloudWorldY() {
        if (!active() || !state.contains("cloud_y")) {
            return Double.NaN;
        }
        return origin.y + state.getInt("cloud_y");
    }

    /** 白い花の野の中なら 1、離れるほど 0（12ブロックで 0）。 */
    public static float whiteness(Vec3 pos) {
        if (!active() || white.isEmpty()) {
            return 0.0F;
        }
        double best = Double.MAX_VALUE;
        for (AABB box : white) {
            double dx = Math.max(0.0, Math.max(box.minX - pos.x, pos.x - box.maxX));
            double dy = Math.max(0.0, Math.max(box.minY - pos.y, pos.y - box.maxY));
            double dz = Math.max(0.0, Math.max(box.minZ - pos.z, pos.z - box.maxZ));
            best = Math.min(best, Math.sqrt(dx * dx + dy * dy + dz * dz));
        }
        return (float) Math.max(0.0, 1.0 - best / 12.0);
    }

    // ---------------------------------------------------------------- 記憶の花の欄

    private static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.player == null || minecraft.level == null || !active()) {
            return;
        }
        ListTag gates = state.getList("gates", Tag.TAG_COMPOUND);
        if (gates.isEmpty()) {
            return;
        }
        Vec3 me = minecraft.player.position().subtract(origin);
        String near = "";
        double nearD = Double.MAX_VALUE;
        CompoundTag great = null;
        List<CompoundTag> rows = new ArrayList<>();
        for (int i = 0; i < gates.size(); i++) {
            CompoundTag g = gates.getCompound(i);
            if (g.getBoolean("total")) {
                great = g;
                continue;
            }
            rows.add(g);
            double dx = me.x - g.getDouble("x");
            double dz = me.z - g.getDouble("z");
            double d = dx * dx + dz * dz;
            double r = g.getDouble("r");
            if (d <= r * r && d < nearD) {
                nearD = d;
                near = g.getString("id");
            }
        }
        Font font = minecraft.font;
        int total = state.getInt("total");
        // 12月12日（ご指示「GUIテキストの重なりが気になる」）：右の列で、はじめの手引きの下に、同じ倍率で縮めて置く（{@link RightColumn}）
        float panelScale = CombatHud.panelScale(height);
        CombatHud.begin(graphics, panelScale);
        int x0 = CombatHud.virtual(width, panelScale) - W - 6;
        int y0 = RightColumn.panelTop(panelScale);
        int h = 30 + rows.size() * 12 + (great != null ? 12 : 0);
        UiStyle.panel(graphics, x0, y0, x0 + W, RightColumn.floorPanel(y0 + h, W, panelScale));
        Component head = Component.translatable("hud.amemaru.garden.head", total);
        graphics.drawString(font, head, x0 + 6, y0 + 4, UiStyle.TEXT_GOLD, false);
        int y = y0 + 16;
        for (CompoundTag g : rows) {
            boolean open = g.getBoolean("open");
            boolean here = g.getString("id").equals(near);
            int need = Math.max(1, g.getInt("need"));
            int count = Math.min(need, g.getInt("count"));
            graphics.fill(x0 + 7, y + 1, x0 + 14, y + 8, 0xFF141820);
            graphics.fill(x0 + 8, y + 2, x0 + 13, y + 7, open ? PINK : here ? 0xFF8A6A7A : 0xFF3A4250);
            String text = g.getString("name") + " " + count + "/" + need;
            int color = open ? PINK : here ? UiStyle.TEXT_GOLD : UiStyle.TEXT;
            graphics.drawString(font, font.plainSubstrByWidth(text, W - 26), x0 + 18, y, color, false);
            y += 12;
        }
        if (great != null) {
            boolean open = great.getBoolean("open");
            int need = Math.max(1, great.getInt("need"));
            Component t = Component.translatable(open ? "hud.amemaru.garden.great_open" : "hud.amemaru.garden.great", great.getString("name"),
                    Math.min(total, need), need);
            graphics.drawString(font, font.plainSubstrByWidth(t.getString(), W - 12), x0 + 6, y, open ? UiStyle.TEXT_GOOD : UiStyle.TEXT_GOLD,
                    false);
            y += 12;
        }
        Component foot = Component.translatable(near.isEmpty() ? "hud.amemaru.garden.hint" : "hud.amemaru.garden.hint_near");
        graphics.drawString(font, font.plainSubstrByWidth(foot.getString(), W - 12), x0 + 6, y + 2, UiStyle.TEXT_DIM, false);
        CombatHud.end(graphics);
    }
}
