package jp.amemaru.lostconnection.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import jp.amemaru.lostconnection.AmemaruMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/**
 * 19階「リンク・コアの守護領域」の空（12月7日。階の定義の {@code environment.sky} が {@code core}）【補完】。
 *
 * <ul>
 *   <li>空：虚空の暗い青。下は黒（外殻の下の虚空）</li>
 *   <li>巨大な同心円の環（Phase 0-A 9章の19階「巨大な同心円の環が回り」）：外殻のまわりを、傾いた8本の環がゆっくり回る。つながった
 *       循環路の数だけ、環が青白く光る（{@link ClientCore#litCount}）</li>
 *   <li>まん中の奥（北の空の高い所）に、リンク・コアの球がかすかに光る。中枢の扉が開くと、明るくなる</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class CoreSky {
    private static final int RINGS = 8;
    private static final float[] TILTS = {0.32F, -0.48F, 0.74F, -0.21F, 0.58F, -0.86F, 0.12F, 1.05F};
    private static final float[] SPINS = {0.010F, -0.007F, 0.005F, -0.012F, 0.008F, -0.004F, 0.011F, -0.006F};

    private CoreSky() {
    }

    private static boolean on() {
        return "core".equals(ClientTowerEnv.sky());
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!on() || event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        float time = (minecraft.level.getGameTime() + event.getPartialTick()) / 20.0F;
        PoseStack pose = event.getPoseStack();
        Matrix4f m = pose.last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        // 虚空の空（上は暗い青、地平線は少し明るい青、下は黒）
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float r = 60.0F;
        int segments = 32;
        float[] bands = {-1.5708F, -0.3F, -0.05F, 0.0F, 0.12F, 0.45F, 0.9F, 1.5708F};
        float[][] colors = {
                {0.01F, 0.01F, 0.02F, 1.0F}, {0.03F, 0.04F, 0.07F, 1.0F}, {0.07F, 0.09F, 0.15F, 1.0F}, {0.10F, 0.13F, 0.21F, 1.0F},
                {0.08F, 0.11F, 0.18F, 1.0F}, {0.05F, 0.07F, 0.13F, 1.0F}, {0.03F, 0.05F, 0.10F, 1.0F}, {0.02F, 0.03F, 0.07F, 1.0F}};
        for (int band = 0; band < bands.length - 1; band++) {
            for (int i = 0; i < segments; i++) {
                float a0 = i * Mth.TWO_PI / segments;
                float a1 = (i + 1) * Mth.TWO_PI / segments;
                sphere(buffer, m, r, a0, bands[band], colors[band]);
                sphere(buffer, m, r, a1, bands[band], colors[band]);
                sphere(buffer, m, r, a1, bands[band + 1], colors[band + 1]);
                sphere(buffer, m, r, a0, bands[band + 1], colors[band + 1]);
            }
        }
        tesselator.end();
        // ここから光（足し合わせる）
        RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
        int lit = ClientCore.litCount();
        boolean gate = ClientCore.coreGate();
        // リンク・コアの球（北の空の高い所）
        buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        float coreYaw = -Mth.HALF_PI;
        float corePitch = 0.42F;
        float glow = 0.22F + 0.05F * lit + (gate ? 0.3F : 0.0F);
        float pulse = 0.85F + 0.15F * Mth.sin(time * 1.3F);
        int fan = 28;
        for (int i = 0; i < fan; i++) {
            float t0 = i * Mth.TWO_PI / fan;
            float t1 = (i + 1) * Mth.TWO_PI / fan;
            for (float[] layer : new float[][]{{0.30F, 0.35F}, {0.12F, 1.0F}}) {
                float rad = layer[0];
                float a = Mth.clamp(glow * layer[1] * pulse, 0.0F, 1.0F);
                point(buffer, m, 55.0F, coreYaw, corePitch, 0.55F, 0.92F, 1.0F, a);
                point(buffer, m, 55.0F, coreYaw + Mth.cos(t0) * rad, corePitch + Mth.sin(t0) * rad, 0.35F, 0.6F, 1.0F, 0.0F);
                point(buffer, m, 55.0F, coreYaw + Mth.cos(t1) * rad, corePitch + Mth.sin(t1) * rad, 0.35F, 0.6F, 1.0F, 0.0F);
            }
        }
        tesselator.end();
        // 同心円の環（傾いて、ゆっくり回る）
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int steps = 96;
        for (int k = 0; k < RINGS; k++) {
            boolean bright = k < lit || gate;
            float red = bright ? 0.55F : 0.22F;
            float green = bright ? 0.9F : 0.26F;
            float blue = bright ? 1.0F : 0.36F;
            float alpha = bright ? 0.55F : 0.22F;
            float tilt = TILTS[k];
            float spin = SPINS[k] * time * 6.0F + k * 0.7F;
            float width = 0.012F + 0.004F * (k % 3);
            float radius = 52.0F - k * 0.8F;
            for (int i = 0; i < steps; i++) {
                float t0 = i * Mth.TWO_PI / steps;
                float t1 = (i + 1) * Mth.TWO_PI / steps;
                // 環のところどころが暗く切れている（多くは暗い）
                float gap = 0.5F + 0.5F * Mth.sin(t0 * 3.0F + k);
                float a = alpha * (bright ? 1.0F : gap);
                ring(buffer, m, radius, tilt, spin, t0, -width, red, green, blue, a);
                ring(buffer, m, radius, tilt, spin, t1, -width, red, green, blue, a);
                ring(buffer, m, radius, tilt, spin, t1, width, red, green, blue, a);
                ring(buffer, m, radius, tilt, spin, t0, width, red, green, blue, a);
            }
        }
        tesselator.end();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void sphere(BufferBuilder buffer, Matrix4f m, float r, float yaw, float pitch, float[] c) {
        buffer.vertex(m, r * Mth.cos(pitch) * Mth.cos(yaw), r * Mth.sin(pitch), r * Mth.cos(pitch) * Mth.sin(yaw)).color(c[0], c[1], c[2], c[3])
                .endVertex();
    }

    private static void point(BufferBuilder buffer, Matrix4f m, float r, float yaw, float pitch, float red, float green, float blue, float a) {
        buffer.vertex(m, r * Mth.cos(pitch) * Mth.cos(yaw), r * Mth.sin(pitch), r * Mth.cos(pitch) * Mth.sin(yaw))
                .color(red, green, blue, Mth.clamp(a, 0.0F, 1.0F)).endVertex();
    }

    /** 傾いた環の上の点（{@code tilt}：x の軸まわりの傾き・{@code spin}：y の軸まわりの回り・{@code off}：環の幅の向きのずれ）。 */
    private static void ring(BufferBuilder buffer, Matrix4f m, float r, float tilt, float spin, float t, float off, float red, float green,
                             float blue, float a) {
        float x = Mth.cos(t);
        float z = Mth.sin(t);
        float y = off;
        // x の軸まわりに傾ける
        float y1 = y * Mth.cos(tilt) - z * Mth.sin(tilt);
        float z1 = y * Mth.sin(tilt) + z * Mth.cos(tilt);
        // y の軸まわりに回す
        float x2 = x * Mth.cos(spin) + z1 * Mth.sin(spin);
        float z2 = -x * Mth.sin(spin) + z1 * Mth.cos(spin);
        buffer.vertex(m, x2 * r, y1 * r, z2 * r).color(red, green, blue, Mth.clamp(a, 0.0F, 1.0F)).endVertex();
    }
}
