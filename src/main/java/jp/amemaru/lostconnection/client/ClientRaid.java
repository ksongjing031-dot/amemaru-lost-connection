package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.client.screen.UiStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 街の襲撃の画面（上の真ん中。11月30日【補完】）：予告のカウントダウン、残り時間と波、大結晶の耐久の帯、結界の柱の小さな地図
 * （8本を街の形に並べ、真ん中が大結晶）、灯と敵の数、前線の箱の数、頭のHP、自分の役割の貢献、近くの用事の手がかり。
 * 下に、街の人の一言。終わったら、結果と役割ごとの上位を、しばらく出す。
 */
public final class ClientRaid {
    private static final int W = 186;
    /** 柱の小さな地図の、柱ごとの升（列・行）。真ん中（1, 1）は大結晶。 */
    private static final Map<String, int[]> CELLS = Map.of("nw", new int[]{0, 0}, "n", new int[]{1, 0}, "ne", new int[]{2, 0},
            "w", new int[]{0, 1}, "e", new int[]{2, 1}, "sw", new int[]{0, 2}, "s", new int[]{1, 2}, "se", new int[]{2, 2});
    private static final long RESULT_SHOW = 15_000L;

    private static CompoundTag state = new CompoundTag();
    private static long receivedAt;

    public static final IGuiOverlay OVERLAY = ClientRaid::render;

    private ClientRaid() {
    }

    public static void handle(CompoundTag data) {
        state = data;
        receivedAt = System.currentTimeMillis();
    }

    /** ログアウトしたら消す。 */
    public static void clear() {
        state = new CompoundTag();
    }

    /** 自動の確認の写真：今の襲撃のようす。 */
    public static CompoundTag state() {
        return state;
    }

    private static void render(net.minecraftforge.client.gui.overlay.ForgeGui gui, GuiGraphics graphics, float partialTick, int width,
                               int height) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.player == null || state.isEmpty()) {
            return;
        }
        // 12月10日（ご指示「戦闘中のUIが邪魔くさい」）：最終決戦の「大結晶の防衛」の札は、塔の中（本隊）では出さない（右の決戦の札に、
        // 大結晶と祈りの行がある。上の真ん中は、ボスのHPの帯の場所）
        if (state.getBoolean("finale") && CombatHud.inTower()) {
            return;
        }
        // 12月10日：画面が狭いほど小さく描く
        float scale = CombatHud.panelScale(height);
        CombatHud.begin(graphics, scale);
        try {
            draw(graphics, minecraft.font, CombatHud.virtual(width, scale), Math.round((StoryHud.countdownBottom() + 3) / scale));
        } finally {
            CombatHud.end(graphics);
        }
    }

    private static void draw(GuiGraphics graphics, Font font, int width, int top) {
        long passed = System.currentTimeMillis() - receivedAt;
        String phase = state.getString("phase");
        int x0 = Math.max(124, Math.min((width - W) / 2, width - 150 - 10 - W));
        int y0 = Math.max(6, top);
        if ("ended".equals(phase)) {
            if (passed < RESULT_SHOW) {
                renderResult(graphics, font, x0, y0);
            }
            return;
        }
        if (!state.getBoolean("on")) {
            return;
        }
        if ("countdown".equals(phase)) {
            long left = Math.max(0, state.getLong("startIn") - passed);
            UiStyle.panel(graphics, x0, y0, x0 + W, y0 + 26);
            graphics.drawCenteredString(font, Component.translatable("raid.amemaru.hud.soon", state.getString("name"), clock(left)),
                    x0 + W / 2, y0 + 4, UiStyle.TEXT_HEADER);
            graphics.drawCenteredString(font, Component.translatable("raid.amemaru.hud.soon_sub"), x0 + W / 2, y0 + 15, UiStyle.TEXT_DIM);
            return;
        }
        renderRunning(graphics, font, x0, y0, passed);
    }

    private static void renderRunning(GuiGraphics graphics, Font font, int x0, int y0, long passed) {
        long left = Math.max(0, state.getLong("left") - passed);
        boolean leader = state.contains("leader");
        boolean mine = state.contains("mine");
        boolean hint = state.contains("hint");
        // 12月7日：最終決戦の「大結晶の防衛」（白の侵攻・教会の祈り）
        boolean finale = state.getBoolean("finale");
        int h = 52 + (leader ? 12 : 0) + (mine ? 10 : 0) + (hint ? 10 : 0) + (finale ? 10 : 0);
        UiStyle.panel(graphics, x0, y0, x0 + W, y0 + h);
        Component head = finale && state.getBoolean("invasion")
                ? Component.translatable("raid.amemaru.hud.head_invasion", state.getString("name"), state.getInt("invasionWave"))
                : Component.translatable("raid.amemaru.hud.head", state.getString("name"), state.getInt("wave"), state.getInt("waves"),
                clock(left));
        graphics.drawCenteredString(font, head, x0 + W / 2, y0 + 4, UiStyle.TEXT_GOLD);
        // 柱の小さな地図（左）
        int mx = x0 + 6;
        int my = y0 + 15;
        double crystal = state.getDouble("crystal");
        ListTag pillars = state.getList("pillars", Tag.TAG_COMPOUND);
        for (Map.Entry<String, int[]> e : CELLS.entrySet()) {
            int cx = mx + e.getValue()[0] * 11;
            int cy = my + e.getValue()[1] * 11;
            graphics.fill(cx, cy, cx + 9, cy + 9, 0xFF1A2238);
        }
        for (int i = 0; i < pillars.size(); i++) {
            CompoundTag p = pillars.getCompound(i);
            int[] cell = CELLS.get(p.getString("id"));
            if (cell == null) {
                continue;
            }
            int cx = mx + cell[0] * 11;
            int cy = my + cell[1] * 11;
            double hp = p.getDouble("hp");
            boolean broken = p.getBoolean("broken");
            int color = broken ? 0xFF4A4F60 : hp >= 0.7 ? 0xFF7CE0A0 : hp >= 0.4 ? 0xFFF2D46B : 0xFFF28B4B;
            graphics.fill(cx + 1, cy + 1, cx + 8, cy + 8, color);
            if (!broken && hp < 1.0) {
                // 減った分を暗く
                int lost = (int) Math.round(7 * (1.0 - hp));
                graphics.fill(cx + 1, cy + 1, cx + 8, cy + 1 + lost, 0xA0101420);
            }
            if (broken) {
                for (int k = 0; k < 7; k++) {
                    graphics.fill(cx + 1 + k, cy + 1 + k, cx + 2 + k, cy + 2 + k, 0xFFFF5A5A);
                    graphics.fill(cx + 7 - k, cy + 1 + k, cx + 8 - k, cy + 2 + k, 0xFFFF5A5A);
                }
            }
        }
        int crystalColor = crystal >= 0.5 ? 0xFF8FE8FF : crystal >= 0.25 ? 0xFFFFC46B : 0xFFFF6A6A;
        int ccx = mx + 11;
        int ccy = my + 11;
        graphics.fill(ccx + 2, ccy + 1, ccx + 7, ccy + 8, crystalColor);
        graphics.fill(ccx + 3, ccy, ccx + 6, ccy + 9, crystalColor);
        // 大結晶の帯（右）
        int bx = x0 + 44;
        int bw = W - 50;
        graphics.drawString(font, Component.translatable("raid.amemaru.hud.crystal", Math.round(crystal * 100.0)), bx, y0 + 15,
                UiStyle.TEXT_HEADER, false);
        graphics.fill(bx, y0 + 25, bx + bw, y0 + 31, 0xFF0B1022);
        graphics.fill(bx + 1, y0 + 26, bx + 1 + (int) Math.round((bw - 2) * Mth.clamp(crystal, 0.0, 1.0)), y0 + 30, crystalColor);
        Component lamps = Component.translatable("raid.amemaru.hud.lamps", state.getInt("lit"), state.getInt("lamps"), state.getInt("enemies"));
        graphics.drawString(font, lamps, bx, y0 + 33, UiStyle.TEXT, false);
        StringBuilder boxes = new StringBuilder();
        ListTag boxList = state.getList("boxes", Tag.TAG_COMPOUND);
        for (int i = 0; i < boxList.size(); i++) {
            CompoundTag b = boxList.getCompound(i);
            String name = b.getString("name");
            boxes.append(name.isEmpty() ? "?" : name.substring(0, 1)).append(b.getInt("stock")).append(i + 1 < boxList.size() ? " " : "");
        }
        graphics.drawString(font, UiStyle.clip(font, Component.translatable("raid.amemaru.hud.boxes", boxes.toString()).getString(), bw), bx,
                y0 + 43, UiStyle.TEXT_DIM, false);
        int y = y0 + 54;
        if (finale) {
            Component prayer = Component.translatable("raid.amemaru.hud.prayer", state.getInt("praying"), state.getInt("prayerFull"));
            graphics.drawString(font, UiStyle.clip(font, prayer.getString(), W - 10), x0 + 6, y,
                    state.getInt("praying") > 0 ? 0xFFFFE9A8 : UiStyle.TEXT_DIM, false);
            y += 10;
        }
        if (leader) {
            CompoundTag l = state.getCompound("leader");
            graphics.drawString(font, UiStyle.clip(font, l.getString("name"), 80), x0 + 6, y, 0xFFFFB0B0, false);
            int lx = x0 + 88;
            int lw = W - 94;
            graphics.fill(lx, y + 1, lx + lw, y + 7, 0xFF0B1022);
            graphics.fill(lx + 1, y + 2, lx + 1 + (int) Math.round((lw - 2) * Mth.clamp(l.getDouble("hp"), 0.0, 1.0)), y + 6, 0xFFD8423A);
            y += 12;
        }
        if (mine) {
            CompoundTag m = state.getCompound("mine");
            Component text = Component.translatable("raid.amemaru.hud.mine", m.getLong("fight"), m.getInt("repair"), m.getInt("carry"),
                    m.getInt("light"));
            graphics.drawString(font, UiStyle.clip(font, text.getString(), W - 10), x0 + 6, y, 0xFFE3A6FF, false);
            y += 10;
        }
        if (hint) {
            ListTag args = state.getList("hintArgs", Tag.TAG_STRING);
            Object[] values = new Object[args.size()];
            for (int i = 0; i < args.size(); i++) {
                values[i] = args.getString(i);
            }
            Component text = Component.translatable(state.getString("hint"), values);
            graphics.drawString(font, UiStyle.clip(font, text.getString(), W - 10), x0 + 6, y, 0xFFFFE27A, false);
        }
        // 街の人の一言（下に、8秒で薄れる）
        if (state.contains("line")) {
            CompoundTag line = state.getCompound("line");
            long age = line.getLong("age") + passed;
            if (age < 8000) {
                int alpha = age > 6000 ? (int) Math.max(16, 255 - (age - 6000) * 255 / 2000) : 255;
                String text = Component.translatable("message.amemaru.bond.says", line.getString("npc"), line.getString("text")).getString();
                List<String> rows = UiStyle.wrap(font, text, W + 40);
                int ly = y0 + h + 4;
                for (String row : rows) {
                    graphics.drawCenteredString(font, row, x0 + W / 2, ly, (alpha << 24) | 0xF4F8FF);
                    ly += 10;
                }
            }
        }
    }

    private static void renderResult(GuiGraphics graphics, Font font, int x0, int y0) {
        boolean held = state.getBoolean("held");
        CompoundTag tops = state.getCompound("tops");
        List<Component> rows = new ArrayList<>();
        for (String role : List.of("fight", "repair", "carry", "light")) {
            ListTag names = tops.getList(role, Tag.TAG_STRING);
            List<String> list = new ArrayList<>();
            for (int i = 0; i < names.size(); i++) {
                list.add(names.getString(i));
            }
            rows.add(Component.translatable("raid.amemaru.hud.top", Component.translatable("raid.amemaru.role." + role),
                    list.isEmpty() ? "―" : String.join("・", list)));
        }
        int h = 18 + rows.size() * 10 + (state.contains("mine") ? 12 : 2);
        UiStyle.panel(graphics, x0, y0, x0 + W, y0 + h);
        Component head = Component.translatable(held ? "raid.amemaru.hud.held" : "raid.amemaru.hud.failed", state.getString("name"),
                Math.round(state.getDouble("crystal") * 100.0));
        graphics.drawCenteredString(font, head, x0 + W / 2, y0 + 4, held ? UiStyle.TEXT_GOLD : UiStyle.TEXT_DIM);
        int y = y0 + 16;
        for (Component row : rows) {
            graphics.drawString(font, UiStyle.clip(font, row.getString(), W - 10), x0 + 6, y, UiStyle.TEXT, false);
            y += 10;
        }
        if (state.contains("mine")) {
            CompoundTag m = state.getCompound("mine");
            Component text = Component.translatable("raid.amemaru.hud.mine", m.getLong("fight"), m.getInt("repair"), m.getInt("carry"),
                    m.getInt("light"));
            graphics.drawString(font, UiStyle.clip(font, text.getString(), W - 10), x0 + 6, y + 2, 0xFFE3A6FF, false);
        }
    }

    private static String clock(long millis) {
        long s = (millis + 999) / 1000;
        return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }
}
