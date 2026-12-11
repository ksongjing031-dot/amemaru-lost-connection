package jp.amemaru.lostconnection.client;

import com.mojang.blaze3d.vertex.PoseStack;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.client.screen.BoardScreen;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * 寄せ書き（クライアント。12月7日）：寄せ書きの画面を開く・新しくする。大結晶のまわりに、刻まれたことばが光の文字になって浮かび、
 * ゆっくりのぼりながら結晶のまわりを回って消える（{@code town/MessageBoardService} が5秒ごとに一つ送る）。
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class BoardClient {
    /** 浮かぶ時間（ミリ秒）。 */
    static final long LIFE_MS = 9000;
    /** 結晶の真ん中からの半径（ブロック）。 */
    static final double RADIUS = 6.2;
    /** 一度に浮かべる上限。 */
    static final int MAX = 12;

    private static final List<Floating> FLOATS = new ArrayList<>();
    private static CompoundTag board = new CompoundTag();

    private record Floating(String text, String name, Vec3 center, double angle, double height, long start, double radius) {
    }

    private BoardClient() {
    }

    /** 寄せ書きの中身が届いた：画面を開くか、開いていれば新しくする。 */
    public static void onBoard(CompoundTag data) {
        board = data;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof BoardScreen screen) {
            screen.refresh();
        } else {
            minecraft.setScreen(new BoardScreen());
        }
    }

    public static CompoundTag board() {
        return board;
    }

    /** 大結晶のまわりに、ことばを一つ浮かべる。 */
    public static void onFloat(CompoundTag data) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        if (FLOATS.size() >= MAX) {
            FLOATS.remove(0);
        }
        double angle = minecraft.level.random.nextDouble() * Math.PI * 2.0;
        // 12月7日：最終決戦の問いかけでは、リンク・コアの球のまわり（半径 r）にも浮かべる
        double radius = data.contains("r") ? data.getDouble("r") : RADIUS;
        double height = radius > RADIUS ? -radius * 0.4 + minecraft.level.random.nextDouble() * radius * 0.8
                : 2.0 + minecraft.level.random.nextDouble() * 6.0;
        FLOATS.add(new Floating(data.getString("t"), data.getString("n"), new Vec3(data.getDouble("x"), data.getDouble("y"), data.getDouble("z")),
                angle, height, Util.getMillis(), radius));
    }

    public static void reset() {
        FLOATS.clear();
        board = new CompoundTag();
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || FLOATS.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.options.hideGui) {
            return;
        }
        long now = Util.getMillis();
        FLOATS.removeIf(f -> now - f.start() > LIFE_MS);
        Camera camera = event.getCamera();
        Vec3 cameraPos = camera.getPosition();
        PoseStack pose = event.getPoseStack();
        Font font = minecraft.font;
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        for (Floating f : FLOATS) {
            float age = (now - f.start()) / (float) LIFE_MS;
            // はじめの15%で浮かび上がり、終わりの25%で薄れる
            float alphaF = Math.min(Mth.clamp(age / 0.15F, 0.0F, 1.0F), Mth.clamp((1.0F - age) / 0.25F, 0.0F, 1.0F));
            int alpha = (int) (230 * alphaF);
            if (alpha < 8) {
                continue;
            }
            double a = f.angle() + age * 0.6;
            Vec3 at = f.center().add(Math.cos(a) * f.radius(), f.height() + age * 2.5, Math.sin(a) * f.radius());
            double far = Math.max(64.0, f.radius() * 6.0);
            if (at.distanceToSqr(cameraPos) > far * far) {
                continue;
            }
            // 遠いことば（リンク・コアのまわり）は、大きく書く
            float big = (float) Math.max(1.0, Math.sqrt(at.distanceToSqr(cameraPos)) / 24.0);
            draw(pose, camera, cameraPos, at, font, buffers, "「" + f.text() + "」", (alpha << 24) | 0xD8F2FF, (alpha << 24) | 0x16304A,
                    0.034F * big);
            draw(pose, camera, cameraPos, at.add(0.0, -0.42 * big, 0.0), font, buffers, "― " + f.name(), (alpha << 24) | 0x9CC4E4,
                    (alpha << 24) | 0x0C1828, 0.022F * big);
        }
        buffers.endBatch();
    }

    private static void draw(PoseStack pose, Camera camera, Vec3 cameraPos, Vec3 at, Font font, MultiBufferSource.BufferSource buffers,
                             String text, int color, int outline, float scale) {
        pose.pushPose();
        pose.translate(at.x - cameraPos.x, at.y - cameraPos.y, at.z - cameraPos.z);
        pose.mulPose(camera.rotation());
        pose.scale(-scale, -scale, scale);
        FormattedCharSequence sequence = Component.literal(text).getVisualOrderText();
        float width = font.width(sequence);
        font.drawInBatch8xOutline(sequence, -width / 2.0F, 0.0F, color, outline, pose.last().pose(), buffers, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /** 自動の確認の写真：大結晶のまわりに、ことばをいくつか浮かべる。 */
    public static void ciFloat(Vec3 center, String name, String text, double angle, double height) {
        FLOATS.add(new Floating(text, name, center, angle, height, Util.getMillis(), RADIUS));
    }
}
