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
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * 18階「神域の神殿」のクライアント（12月7日。{@code SanctumS2C}）【補完】。
 *
 * <ul>
 *   <li>誓いの碑の欠：18階にいる間、画面の右上に、欠片ごとの言葉と、はまったか（はめた人の名前）・祠のある所を出す。逆さの回廊で
 *       重さが逆さのときは「重さ：天井へ」、完全な静寂の区画では「音のない所」</li>
 *   <li>碑の前の文字：はまった欠片の言葉を、碑の前に金の字で浮かべる（はまっていない所は「――」）。誓いの文が完成すると、碑の上に
 *       誓いの文がひと続きに光る</li>
 *   <li>ボスの問い：問いかけの像が問いを出している間、画面の上に問いの文と残りの秒、答えの円の上に答えの言葉を浮かべる</li>
 *   <li>完全な静寂の区画では、曲も消える（{@link LakeSoundFilter}）。空と雲海の高さ（{@link HeavenSky}）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class ClientSanctum {
    public static final IGuiOverlay HUD = ClientSanctum::render;
    private static final int W = 184;
    /** これだけ知らせが来なければ、欄を消す（tick。サーバーは10秒ごとに送る）。 */
    private static final long STALE_TICKS = 20L * 16L;
    private static final int GOLD = 0xFFF2C94C;
    private static CompoundTag state = new CompoundTag();
    private static long lastUpdate;
    private static Vec3 origin = Vec3.ZERO;
    private static List<AABB> silence = List.of();
    private static List<AABB> complete = List.of();

    private ClientSanctum() {
    }

    public static void handle(CompoundTag data) {
        state = data;
        Minecraft mc = Minecraft.getInstance();
        lastUpdate = mc.level == null ? 0L : mc.level.getGameTime();
        origin = new Vec3(data.getDouble("ox"), data.getDouble("oy"), data.getDouble("oz"));
        List<AABB> all = new ArrayList<>();
        List<AABB> full = new ArrayList<>();
        ListTag list = data.getList("silence", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag s = list.getCompound(i);
            AABB box = new AABB(s.getDouble("x0"), s.getDouble("y0"), s.getDouble("z0"), s.getDouble("x1"), s.getDouble("y1"),
                    s.getDouble("z1")).move(origin);
            all.add(box);
            if (s.getBoolean("complete")) {
                full.add(box);
            }
        }
        silence = List.copyOf(all);
        complete = List.copyOf(full);
    }

    /** 今のようす（CIの写真・自動テスト）。 */
    public static CompoundTag state() {
        return state;
    }

    public static void reset() {
        state = new CompoundTag();
        silence = List.of();
        complete = List.of();
    }

    /** 18階のようすを持っていて、まだ新しいか。 */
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

    /** 完全な静寂の区画の中か（曲も消える）。 */
    public static boolean completeSilence() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !active() || complete.isEmpty()) {
            return false;
        }
        Vec3 p = mc.player.position();
        for (AABB box : complete) {
            if (box.contains(p)) {
                return true;
            }
        }
        return false;
    }

    /** 自分の重さが逆さか。 */
    public static boolean reversed() {
        return active() && state.getBoolean("reversed");
    }

    // ---------------------------------------------------------------- 誓いの碑の欄・問い

    private static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.player == null || minecraft.level == null || !active()) {
            return;
        }
        Font font = minecraft.font;
        ListTag phrases = state.getList("phrases", Tag.TAG_COMPOUND);
        if (!phrases.isEmpty()) {
            int in = 0;
            for (int i = 0; i < phrases.size(); i++) {
                if (phrases.getCompound(i).getBoolean("in")) {
                    in++;
                }
            }
            boolean done = state.getBoolean("complete");
            boolean rev = state.getBoolean("reversed");
            boolean hush = completeSilence();
            // 12月12日（ご指示「GUIテキストの重なりが気になる」）：右の列で、はじめの手引きの下に、同じ倍率で縮めて置く（{@link RightColumn}）
            float panelScale = CombatHud.panelScale(height);
            CombatHud.begin(graphics, panelScale);
            int x0 = CombatHud.virtual(width, panelScale) - W - 6;
            int y0 = RightColumn.panelTop(panelScale);
            int h = 18 + phrases.size() * 12 + (rev ? 12 : 0) + (hush ? 12 : 0) + 4;
            UiStyle.panel(graphics, x0, y0, x0 + W, RightColumn.floorPanel(y0 + h, W, panelScale));
            Component head = Component.translatable(done ? "hud.amemaru.sanctum.head_done" : "hud.amemaru.sanctum.head", in, phrases.size());
            graphics.drawString(font, head, x0 + 6, y0 + 4, done ? UiStyle.TEXT_GOOD : UiStyle.TEXT_GOLD, false);
            int y = y0 + 16;
            for (int i = 0; i < phrases.size(); i++) {
                CompoundTag p = phrases.getCompound(i);
                boolean ok = p.getBoolean("in");
                graphics.fill(x0 + 7, y + 1, x0 + 14, y + 8, 0xFF141820);
                graphics.fill(x0 + 8, y + 2, x0 + 13, y + 7, ok ? GOLD : 0xFF3A4250);
                String text = ok ? Component.translatable("hud.amemaru.sanctum.row_in", p.getString("text"), p.getString("by")).getString()
                        : Component.translatable("hud.amemaru.sanctum.row", p.getString("text"), p.getString("where")).getString();
                graphics.drawString(font, font.plainSubstrByWidth(text, W - 26), x0 + 18, y, ok ? GOLD : UiStyle.TEXT, false);
                y += 12;
            }
            if (rev) {
                graphics.drawString(font, Component.translatable("hud.amemaru.sanctum.reversed"), x0 + 6, y + 2, 0xFF9AD8FF, false);
                y += 12;
            }
            if (hush) {
                graphics.drawString(font, Component.translatable("hud.amemaru.sanctum.silence"), x0 + 6, y + 2, UiStyle.TEXT_DIM, false);
            }
            CombatHud.end(graphics);
        }
        CompoundTag q = state.getCompound("question");
        if (!q.isEmpty()) {
            long at = q.getLong("at");
            int seconds = q.getInt("seconds");
            long now = minecraft.level.getGameTime();
            int left = Math.max(0, seconds - (int) ((now - at) / 20L));
            String text = q.getString("text");
            int tw = Math.min(width - 40, font.width(text) + 24);
            int bx = (width - tw) / 2;
            int by = 30;
            UiStyle.panel(graphics, bx, by, bx + tw, by + 34);
            graphics.drawCenteredString(font, font.plainSubstrByWidth(text, tw - 12), width / 2, by + 6, 0xFFF6F0E2);
            Component foot = Component.translatable("hud.amemaru.sanctum.question_left", left);
            graphics.drawCenteredString(font, foot, width / 2, by + 20, UiStyle.TEXT_GOLD);
        }
    }

    // ---------------------------------------------------------------- 碑の前の文字・答えの円の言葉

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
        ListTag phrases = state.getList("phrases", Tag.TAG_COMPOUND);
        boolean done = state.getBoolean("complete");
        StringBuilder oath = new StringBuilder();
        Vec3 top = null;
        for (int i = 0; i < phrases.size(); i++) {
            CompoundTag p = phrases.getCompound(i);
            Vec3 at = origin.add(p.getInt("x") + 0.5, p.getInt("y") + 0.35, p.getInt("z") + 0.75);
            oath.append(p.getString("text"));
            if (top == null || at.y > top.y) {
                top = at;
            }
            if (at.distanceToSqr(cam) > 40 * 40) {
                continue;
            }
            boolean ok = p.getBoolean("in");
            draw(pose, camera, cam, at, font, buffers, ok ? p.getString("text") : "――", ok ? 0xF0FFE9A8 : 0x90C8C8D0,
                    ok ? 0xF0503810 : 0x90202028, 0.022F);
        }
        if (done && top != null && top.distanceToSqr(cam) < 64 * 64) {
            float pulse = 0.75F + 0.25F * Mth.sin((minecraft.level.getGameTime() + event.getPartialTick()) * 0.08F);
            int alpha = (int) (230 * pulse);
            draw(pose, camera, cam, top.add(0.0, 7.2, -0.4), font, buffers, "「" + oath + "」", (alpha << 24) | 0xFFE9A8,
                    (alpha << 24) | 0x3A2808, 0.04F);
        }
        CompoundTag q = state.getCompound("question");
        if (!q.isEmpty()) {
            ListTag choices = q.getList("choices", Tag.TAG_COMPOUND);
            for (int i = 0; i < choices.size(); i++) {
                CompoundTag c = choices.getCompound(i);
                Vec3 at = new Vec3(c.getDouble("x"), c.getDouble("y") + 3.2, c.getDouble("z"));
                if (at.distanceToSqr(cam) > 96 * 96) {
                    continue;
                }
                int color = c.contains("color") ? c.getInt("color") : 0xFFF2C94C;
                draw(pose, camera, cam, at, font, buffers, c.getString("label"), 0xF0000000 | (color & 0xFFFFFF), 0xF0101018, 0.06F);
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
