package jp.amemaru.lostconnection.client;

import com.mojang.blaze3d.vertex.PoseStack;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.client.screen.UiStyle;
import jp.amemaru.lostconnection.tower.FloorDefs;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 19階「リンク・コアの守護領域」のクライアント（12月7日。{@code CoreS2C}）【補完】。
 *
 * <ul>
 *   <li>循環路の欄：19階にいる間、画面の右上に「循環路 ― n/8 つながった（封印には need 本）」と、循環路ごとの名前・つながったか
 *       （つないだ人）。持っている光の糸の名前と、守り霊が断ちの刃を受け止められるか・たまった暗がり</li>
 *   <li>四門の欄：ボスの戦いの間、画面の上に、4つの門の名前と番人の残りのHP（膝をついた門は「開」）・すべて開くまでの残りの秒</li>
 *   <li>結節の上に、循環路の名前（つながったら光る色で）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class ClientCore {
    public static final IGuiOverlay HUD = ClientCore::render;
    private static final int W = 190;
    /** これだけ知らせが来なければ、欄を消す（tick。サーバーは2秒ごとに送る）。 */
    private static final long STALE_TICKS = 20L * 12L;
    private static final int CYAN = 0xFF8EE8FF;
    private static final int[] GATE_COLORS = {0xFFFF6B5E, 0xFFF4F6FF, 0xFF9AB0F0, 0xFFB0B0B8};
    private static CompoundTag state = new CompoundTag();
    private static long lastUpdate;
    private static Vec3 origin = Vec3.ZERO;

    private ClientCore() {
    }

    public static void handle(CompoundTag data) {
        state = data;
        Minecraft mc = Minecraft.getInstance();
        lastUpdate = mc.level == null ? 0L : mc.level.getGameTime();
        origin = new Vec3(data.getDouble("ox"), data.getDouble("oy"), data.getDouble("oz"));
    }

    /** 今のようす（CIの写真・自動テスト）。 */
    public static CompoundTag state() {
        return state;
    }

    public static void reset() {
        state = new CompoundTag();
    }

    /** 19階のようすを持っていて、まだ新しいか。 */
    public static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        if (state.isEmpty() || mc.level == null || mc.level.dimension() != FloorDefs.TOWER) {
            return false;
        }
        long now = mc.level.getGameTime();
        return now - lastUpdate <= STALE_TICKS && now >= lastUpdate - 20;
    }

    /** つながった循環路の数（空の明るさ。{@link CoreSky}）。 */
    public static int litCount() {
        if (!active()) {
            return 0;
        }
        ListTag circuits = state.getList("circuits", Tag.TAG_COMPOUND);
        int n = 0;
        for (int i = 0; i < circuits.size(); i++) {
            if (circuits.getCompound(i).getBoolean("lit")) {
                n++;
            }
        }
        return n;
    }

    /** 中枢の扉が開いているか（空のまん中の球が明るくなる）。 */
    public static boolean coreGate() {
        return active() && state.getBoolean("core_gate");
    }

    // ---------------------------------------------------------------- 循環路の欄・四門の欄

    private static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.player == null || minecraft.level == null || !active()) {
            return;
        }
        Font font = minecraft.font;
        ListTag circuits = state.getList("circuits", Tag.TAG_COMPOUND);
        if (!circuits.isEmpty()) {
            int lit = litCount();
            int need = state.getInt("need");
            String thread = state.getString("thread");
            int dark = state.getInt("darkness");
            // 12月12日（ご指示「GUIテキストの重なりが気になる」）：右の列で、はじめの手引きの下に、同じ倍率で縮めて置く（{@link RightColumn}）
            float panelScale = CombatHud.panelScale(height);
            CombatHud.begin(graphics, panelScale);
            int x0 = CombatHud.virtual(width, panelScale) - W - 6;
            int y0 = RightColumn.panelTop(panelScale);
            int rows = circuits.size();
            int h = 18 + rows * 11 + (thread.isEmpty() ? 0 : 12) + (dark > 0 ? 12 : 0) + 4;
            UiStyle.panel(graphics, x0, y0, x0 + W, RightColumn.floorPanel(y0 + h, W, panelScale));
            Component head = Component.translatable(lit >= need ? "hud.amemaru.core.head_done" : "hud.amemaru.core.head", lit, circuits.size(),
                    need);
            graphics.drawString(font, head, x0 + 6, y0 + 4, lit >= need ? UiStyle.TEXT_GOOD : CYAN, false);
            int y = y0 + 16;
            for (int i = 0; i < rows; i++) {
                CompoundTag c = circuits.getCompound(i);
                boolean ok = c.getBoolean("lit");
                graphics.fill(x0 + 7, y + 1, x0 + 14, y + 8, 0xFF141820);
                graphics.fill(x0 + 8, y + 2, x0 + 13, y + 7, ok ? CYAN : 0xFF2A3040);
                String text = ok ? Component.translatable("hud.amemaru.core.row_lit", c.getString("name"), c.getString("by")).getString()
                        : Component.translatable("hud.amemaru.core.row", c.getString("name")).getString();
                graphics.drawString(font, font.plainSubstrByWidth(text, W - 26), x0 + 18, y, ok ? CYAN : UiStyle.TEXT_DIM, false);
                y += 11;
            }
            if (!thread.isEmpty()) {
                Component t = Component.translatable(state.getBoolean("ward") ? "hud.amemaru.core.thread_ward" : "hud.amemaru.core.thread",
                        thread);
                graphics.drawString(font, font.plainSubstrByWidth(t.getString(), W - 12), x0 + 6, y + 2, 0xFFE8FBFF, false);
                y += 12;
            }
            if (dark > 0) {
                graphics.drawString(font, Component.translatable("hud.amemaru.core.darkness", dark), x0 + 6, y + 2, 0xFF8890A8, false);
            }
            CombatHud.end(graphics);
        }
        CompoundTag gates = state.getCompound("gates");
        if (!gates.isEmpty()) {
            renderGates(graphics, font, gates, width, minecraft.level.getGameTime());
        }
    }

    private static void renderGates(GuiGraphics graphics, Font font, CompoundTag gates, int width, long now) {
        ListTag list = gates.getList("list", Tag.TAG_COMPOUND);
        int cells = Math.max(1, list.size());
        int cw = 70;
        int tw = cells * cw + 16;
        int bx = (width - tw) / 2;
        int by = 30;
        UiStyle.panel(graphics, bx, by, bx + tw, by + 42);
        long endsAt = gates.getLong("ends_at");
        String head;
        if (endsAt > 0) {
            int left = (int) Math.max(0, (endsAt - now) / 20L);
            head = Component.translatable("hud.amemaru.core.gates_window", left / 60, String.format(java.util.Locale.ROOT, "%02d", left % 60))
                    .getString();
        } else {
            head = Component.translatable("hud.amemaru.core.gates_head", gates.getInt("window") / 60).getString();
        }
        graphics.drawCenteredString(font, head, width / 2, by + 4, endsAt > 0 ? 0xFFFFD27A : 0xFFE8ECF8);
        // 12月7日：ギルドで決めた四門の担当（自分の門に枠と印）
        String mine = ClientFestival.gate();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag g = list.getCompound(i);
            int x = bx + 8 + i * cw;
            int color = GATE_COLORS[Math.max(0, Math.min(3, g.getInt("color")))];
            boolean fallen = g.getBoolean("fallen");
            boolean my = !mine.isEmpty() && mine.equals(g.getString("id"));
            if (my) {
                graphics.renderOutline(x - 3, by + 13, cw - 2, 24, 0xFFFFD27A);
            }
            graphics.drawString(font, font.plainSubstrByWidth((my ? "▶" : "") + g.getString("name"), cw - 4), x, by + 16,
                    fallen ? 0xFFFFE9A8 : color, false);
            double hp = Math.max(0.0, Math.min(1.0, g.getDouble("hp")));
            graphics.fill(x, by + 28, x + cw - 8, by + 33, 0xFF141820);
            if (fallen) {
                graphics.fill(x + 1, by + 29, x + cw - 9, by + 32, 0xFFFFE9A8);
            } else {
                graphics.fill(x + 1, by + 29, x + 1 + (int) ((cw - 10) * hp), by + 32, color);
            }
        }
    }

    // ---------------------------------------------------------------- 結節の上の名前

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || !active()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null || minecraft.options.hideGui) {
            return;
        }
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        PoseStack pose = event.getPoseStack();
        Font font = minecraft.font;
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        ListTag circuits = state.getList("circuits", Tag.TAG_COMPOUND);
        for (int i = 0; i < circuits.size(); i++) {
            CompoundTag c = circuits.getCompound(i);
            boolean ok = c.getBoolean("lit");
            for (String k : new String[]{"n", "w"}) {
                Vec3 at = origin.add(c.getInt(k + "x") + 0.5, c.getInt(k + "y") + 1.9, c.getInt(k + "z") + 0.5);
                if (at.distanceToSqr(cam) > 32 * 32) {
                    continue;
                }
                draw(pose, camera, cam, at, font, buffers, c.getString("name"), ok ? 0xF08EE8FF : 0xC0B8C0D0, 0xF0101420, 0.025F);
            }
        }
        buffers.endBatch();
    }

    private static void draw(PoseStack pose, Camera camera, Vec3 cam, Vec3 at, Font font, MultiBufferSource.BufferSource buffers,
                             String text, int color, int outline, float scale) {
        pose.pushPose();
        pose.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
        pose.mulPose(camera.rotation());
        pose.scale(-scale, -scale, scale);
        FormattedCharSequence sequence = Component.literal(text).getVisualOrderText();
        float width = font.width(sequence);
        font.drawInBatch8xOutline(sequence, -width / 2.0F, 0.0F, color, outline, pose.last().pose(), buffers, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}
