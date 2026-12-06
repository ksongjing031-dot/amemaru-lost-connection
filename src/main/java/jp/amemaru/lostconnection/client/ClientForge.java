package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.client.screen.UiStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * 12階「溶岩の工房」の双つの炉の拍の帯（12月1日。{@code ForgeS2C}）【補完】。
 *
 * <p>画面の上のまん中に、炉の名前と、拍の帯を出す。帯の上を、拍ごとに光の玉が左から右へ走り、右のはしの「打つ所」（拍の幅。生産職は
 * 広い）に重なった瞬間が拍。拍ごとに打つ所が明るく光る。下に、そろった拍の数（鍵の目盛り）。そろった拍は金、外れは灰の字で知らせる。
 * ひとりのときは「ふいごは ひとりでに動く」。拍の長さは、ワールドの時刻（サーバーと同じ）で数える。</p>
 */
public final class ClientForge {
    public static final IGuiOverlay HUD = ClientForge::render;
    private static final int BAR_W = 180;
    private static CompoundTag state = new CompoundTag();
    private static long shownUntil;
    /** さっき知らせが来た時刻（しばらく来なければ、帯を消す）。 */
    private static long lastUpdate;
    /** 炉から、これより離れたら帯を消す（ブロック）。 */
    private static final double SHOW_RANGE = 20.0;
    /** これだけ知らせが来なければ、帯を消す（tick。炉は8拍＝約6秒で冷めるので、それより長く）。 */
    private static final long STALE_TICKS = 20L * 20L;

    private ClientForge() {
    }

    public static void handle(CompoundTag data) {
        if (data.getBoolean("clear")) {
            if (state.getString("furnace").equals(data.getString("furnace"))) {
                state = new CompoundTag();
            }
            return;
        }
        state = data;
        shownUntil = Long.MAX_VALUE;
        Minecraft mc = Minecraft.getInstance();
        lastUpdate = mc.level == null ? 0L : mc.level.getGameTime();
        if (data.getInt("result") == 3) {
            // 鍛え上がった：少し見せてから消す
            shownUntil = mc.level == null ? 0L : mc.level.getGameTime() + 60L;
        }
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
        // 炉から離れた・しばらく知らせが来ない（炉が冷めた知らせは、そばの人にしか届かない）：消す
        boolean far = state.contains("x") && minecraft.player.position().distanceToSqr(state.getDouble("x"), state.getDouble("y"),
                state.getDouble("z")) > SHOW_RANGE * SHOW_RANGE;
        if (now > shownUntil || far || now - lastUpdate > STALE_TICKS) {
            state = new CompoundTag();
            return;
        }
        Font font = minecraft.font;
        int tempo = Math.max(1, state.getInt("tempo"));
        long start = state.getLong("start");
        int early = state.getInt("early");
        int late = state.getInt("late");
        double t = (now - start) + partialTick;
        double phase = ((t % tempo) + tempo) % tempo;      // 0（拍）〜 tempo
        int x0 = width / 2 - BAR_W / 2;
        int y0 = 26;
        UiStyle.panel(graphics, x0 - 8, y0 - 14, x0 + BAR_W + 8, y0 + 30);
        Component head = Component.translatable("hud.amemaru.forge.head", state.getString("name"));
        graphics.drawString(font, head, width / 2 - font.width(head) / 2, y0 - 10, UiStyle.TEXT_GOLD, false);
        // 帯
        graphics.fill(x0, y0, x0 + BAR_W, y0 + 8, 0xFF1A100C);
        // 打つ所（右のはし。前 early・後ろ late）
        int zoneL = x0 + BAR_W - Math.round(BAR_W * early / (float) tempo);
        int zoneR = x0 + BAR_W;
        boolean onBeat = phase <= late || phase >= tempo - early;
        graphics.fill(zoneL, y0, zoneR, y0 + 8, onBeat ? 0xFFFFC85A : 0xFF6A3A1C);
        // 拍のあとの幅（帯の左のはし。遅れて届く分）
        int lateR = x0 + Math.round(BAR_W * late / (float) tempo);
        graphics.fill(x0, y0, lateR, y0 + 8, onBeat ? 0xFFFFC85A : 0xFF6A3A1C);
        // 走る光の玉（拍で右のはしに着き、左から出直す）
        int ball = x0 + (int) Math.round(BAR_W * phase / tempo);
        graphics.fill(ball - 2, y0 - 2, ball + 3, y0 + 10, 0xFFFFF2D0);
        // 鍵の目盛り（そろった拍）
        int beats = Math.max(1, state.getInt("beats"));
        int progress = state.getInt("progress");
        int pip = 12;
        int px0 = width / 2 - (beats * pip) / 2;
        for (int i = 0; i < beats; i++) {
            int x = px0 + i * pip;
            graphics.fill(x + 1, y0 + 12, x + pip - 2, y0 + 17, i < progress ? 0xFFFF9A3C : 0xFF3A2A22);
        }
        // さっきの打ち
        int result = state.getInt("result");
        long ago = now - state.getLong("result_at");
        Component line;
        int color;
        if (result == 3) {
            line = Component.translatable("hud.amemaru.forge.forged");
            color = 0xFFFFD27A;
        } else if (result == 1 && ago < 12) {
            line = Component.translatable("hud.amemaru.forge.good");
            color = 0xFFFFC85A;
        } else if (result == 2 && ago < 16) {
            line = Component.translatable("hud.amemaru.forge.miss");
            color = 0xFFA0A0A0;
        } else if (state.getBoolean("solo")) {
            line = Component.translatable("hud.amemaru.forge.solo");
            color = UiStyle.TEXT_DIM;
        } else {
            line = Component.translatable(state.getBoolean("smith") ? "hud.amemaru.forge.hint_smith" : "hud.amemaru.forge.hint");
            color = UiStyle.TEXT_DIM;
        }
        graphics.drawString(font, line, width / 2 - font.width(line) / 2, y0 + 20, color, false);
        if (onBeat) {
            float glow = 1.0F - (float) Math.min(1.0, Math.min(phase, tempo - phase) / Math.max(1.0, early + 1.0));
            int a = Mth.clamp((int) (glow * 120), 0, 120);
            graphics.fill(x0 - 8, y0 - 14, x0 + BAR_W + 8, y0 - 13, (a << 24) | 0xFFC85A);
        }
    }
}
