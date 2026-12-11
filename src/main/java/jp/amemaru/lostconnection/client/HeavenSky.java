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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/**
 * 16階「天空の回廊」の空（12月6日。階の定義の {@code environment.sky} が {@code heaven}）【補完】。17階「記憶の庭園」も、同じ雲の
 * 上の空（{@code garden}：世界の縁の壁は描かない・地平線が少し桃色・雲海の高さは {@link ClientGarden}・白さは白い花の野のそば）。
 *
 * <ul>
 *   <li>空：上は澄んだ青、地平線の近くは白く明るい。下半分は雲の白（足の下の暗い虚空を見せない）。高い所に、日の光のにじみ</li>
 *   <li>世界の縁（Phase 0-A 9章の16階・伏線4「世界の縁の方角を見ると、空が古代文字の壁で終わっている。壁の文字は一部だけ読める
 *       （観測範囲外）」）：東の空が、地平線から高い所まで、古代文字の刻まれた白い壁で終わっている（{@code textures/environment/
 *       world_edge.png}）。壁は空の一部なので、どこまで歩いても近づけない</li>
 *   <li>雲海：階の雲海の高さ（{@code sky.cloud_y}）に、ゆっくり流れる雲の面を2枚（{@code textures/environment/cloud_sea.png}）。
 *       落ちると、雲の中へ沈む</li>
 *   <li>白い空（ロストの侵食「空の一部が真っ白」）：白い空のそばでは、空と霧が白くなり、遠くが見えなくなる（{@link ClientSky#whiteness}）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class HeavenSky {
    private static final ResourceLocation EDGE = AmemaruMod.id("textures/environment/world_edge.png");
    private static final ResourceLocation CLOUDS = AmemaruMod.id("textures/environment/cloud_sea.png");
    private static final float WHITE_R = 0.96F;
    private static final float WHITE_G = 0.97F;
    private static final float WHITE_B = 0.99F;

    private HeavenSky() {
    }

    private static boolean on() {
        return "heaven".equals(ClientTowerEnv.sky()) || garden() || sanctum();
    }

    /** 12月7日（18階）：神域の神殿の空（雲の上の空。地平線が金色に明るい。世界の縁の壁はない）。 */
    private static boolean sanctum() {
        return "sanctum".equals(ClientTowerEnv.sky());
    }

    /** 12月6日（17階）：記憶の庭園の空（16階と同じ雲の上の空。世界の縁の壁はない。地平線が少し桃色）。 */
    private static boolean garden() {
        return "garden".equals(ClientTowerEnv.sky());
    }

    private static float whiteness() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return 0.0F;
        }
        if (sanctum()) {
            return 0.0F;
        }
        return garden() ? ClientGarden.whiteness(mc.player.getEyePosition()) * 0.6F : ClientSky.whiteness(mc.player.getEyePosition());
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!on()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            renderSky(event, minecraft);
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            renderClouds(event, minecraft);
        }
    }

    // ---------------------------------------------------------------- 空と世界の縁

    private static void renderSky(RenderLevelStageEvent event, Minecraft minecraft) {
        float white = whiteness();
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
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float r = 60.0F;
        int segments = 32;
        float[] rings = {-1.5708F, -0.5F, -0.12F, 0.0F, 0.1F, 0.35F, 0.8F, 1.5708F};
        float[][] colors = sanctum() ? new float[][]{
                {0.97F, 0.95F, 0.90F, 1.0F}, {0.99F, 0.96F, 0.90F, 1.0F}, {1.0F, 0.95F, 0.84F, 1.0F}, {1.0F, 0.92F, 0.74F, 1.0F},
                {0.94F, 0.92F, 0.86F, 1.0F}, {0.74F, 0.82F, 0.94F, 1.0F}, {0.56F, 0.70F, 0.92F, 1.0F}, {0.44F, 0.60F, 0.88F, 1.0F}}
                : garden() ? new float[][]{
                {0.95F, 0.93F, 0.96F, 1.0F}, {0.97F, 0.94F, 0.97F, 1.0F}, {0.99F, 0.95F, 0.97F, 1.0F}, {0.99F, 0.91F, 0.94F, 1.0F},
                {0.88F, 0.88F, 0.98F, 1.0F}, {0.68F, 0.78F, 0.96F, 1.0F}, {0.50F, 0.66F, 0.93F, 1.0F}, {0.40F, 0.56F, 0.88F, 1.0F}}
                : new float[][]{
                {0.93F, 0.95F, 0.99F, 1.0F}, {0.95F, 0.96F, 1.0F, 1.0F}, {0.97F, 0.98F, 1.0F, 1.0F}, {0.92F, 0.96F, 1.0F, 1.0F},
                {0.80F, 0.89F, 0.99F, 1.0F}, {0.62F, 0.78F, 0.97F, 1.0F}, {0.47F, 0.67F, 0.94F, 1.0F}, {0.38F, 0.58F, 0.90F, 1.0F}};
        for (int ring = 0; ring < rings.length - 1; ring++) {
            float[] c0 = whiten(colors[ring], white);
            float[] c1 = whiten(colors[ring + 1], white);
            for (int i = 0; i < segments; i++) {
                float a0 = i * Mth.TWO_PI / segments;
                float a1 = (i + 1) * Mth.TWO_PI / segments;
                vertex(buffer, m, r, a0, rings[ring], c0);
                vertex(buffer, m, r, a1, rings[ring], c0);
                vertex(buffer, m, r, a1, rings[ring + 1], c1);
                vertex(buffer, m, r, a0, rings[ring + 1], c1);
            }
        }
        tesselator.end();
        // 日の光のにじみ（南の高い所）
        RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
        buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        float sunYaw = Mth.HALF_PI;
        float sunPitch = 1.05F;
        int fan = 24;
        float glow = 0.42F * (1.0F - white);
        for (int i = 0; i < fan; i++) {
            float t0 = i * Mth.TWO_PI / fan;
            float t1 = (i + 1) * Mth.TWO_PI / fan;
            vertexA(buffer, m, 55.0F, sunYaw, sunPitch, 1.0F, 0.97F, 0.88F, glow);
            vertexA(buffer, m, 55.0F, sunYaw + Mth.cos(t0) * 0.32F, sunPitch + Mth.sin(t0) * 0.32F, 1.0F, 0.95F, 0.85F, 0.0F);
            vertexA(buffer, m, 55.0F, sunYaw + Mth.cos(t1) * 0.32F, sunPitch + Mth.sin(t1) * 0.32F, 1.0F, 0.95F, 0.85F, 0.0F);
        }
        tesselator.end();
        RenderSystem.defaultBlendFunc();
        if (garden() || sanctum()) {
            // 17階・18階の空には、世界の縁の壁はない（16階だけ。Phase 0-A 9章の16階・伏線4）
            RenderSystem.enableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            return;
        }
        // 世界の縁：東の空の、古代文字の壁（白い空の中では、白さに溶けて見えにくい）
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, EDGE);
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int strips = 24;
        float yawMin = -0.62F;
        float yawMax = 0.62F;
        float pitchMin = -0.1F;
        float pitchMax = 0.72F;
        float alpha = 0.96F * (1.0F - white * 0.85F);
        for (int i = 0; i < strips; i++) {
            float u0 = (float) i / strips;
            float u1 = (float) (i + 1) / strips;
            float a0 = Mth.lerp(u0, yawMin, yawMax);
            float a1 = Mth.lerp(u1, yawMin, yawMax);
            // 両はしは、空に溶けるように薄く
            float e0 = Math.min(1.0F, Math.min(u0, 1.0F - u0) * 8.0F);
            float e1 = Math.min(1.0F, Math.min(u1, 1.0F - u1) * 8.0F);
            vertexT(buffer, m, 56.0F, a0, pitchMin, u0, 1.0F, alpha * e0 * 0.6F);
            vertexT(buffer, m, 56.0F, a1, pitchMin, u1, 1.0F, alpha * e1 * 0.6F);
            vertexT(buffer, m, 56.0F, a1, pitchMax, u1, 0.0F, alpha * e1);
            vertexT(buffer, m, 56.0F, a0, pitchMax, u0, 0.0F, alpha * e0);
        }
        tesselator.end();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static float[] whiten(float[] c, float w) {
        return new float[]{Mth.lerp(w, c[0], WHITE_R), Mth.lerp(w, c[1], WHITE_G), Mth.lerp(w, c[2], WHITE_B), c[3]};
    }

    private static void vertex(BufferBuilder buffer, Matrix4f m, float r, float yaw, float pitch, float[] c) {
        buffer.vertex(m, r * Mth.cos(pitch) * Mth.cos(yaw), r * Mth.sin(pitch), r * Mth.cos(pitch) * Mth.sin(yaw)).color(c[0], c[1], c[2], c[3])
                .endVertex();
    }

    private static void vertexA(BufferBuilder buffer, Matrix4f m, float r, float yaw, float pitch, float red, float green, float blue, float a) {
        buffer.vertex(m, r * Mth.cos(pitch) * Mth.cos(yaw), r * Mth.sin(pitch), r * Mth.cos(pitch) * Mth.sin(yaw))
                .color(red, green, blue, Mth.clamp(a, 0.0F, 1.0F)).endVertex();
    }

    private static void vertexT(BufferBuilder buffer, Matrix4f m, float r, float yaw, float pitch, float u, float v, float a) {
        buffer.vertex(m, r * Mth.cos(pitch) * Mth.cos(yaw), r * Mth.sin(pitch), r * Mth.cos(pitch) * Mth.sin(yaw)).uv(u, v)
                .color(1.0F, 1.0F, 1.0F, Mth.clamp(a, 0.0F, 1.0F)).endVertex();
    }

    // ---------------------------------------------------------------- 雲海

    private static void renderClouds(RenderLevelStageEvent event, Minecraft minecraft) {
        double cloudY = sanctum() ? ClientSanctum.cloudWorldY() : garden() ? ClientGarden.cloudWorldY() : ClientSky.cloudWorldY();
        if (Double.isNaN(cloudY)) {
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        float time = (minecraft.level.getGameTime() + event.getPartialTick()) / 20.0F;
        PoseStack pose = event.getPoseStack();
        Matrix4f m = pose.last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, CLOUDS);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        double reach = Math.max(256.0, minecraft.options.getEffectiveRenderDistance() * 16.0 + 64.0);
        int tiles = 12;
        double step = reach * 2.0 / tiles;
        float[][] layers = {{0.0F, 96.0F, 0.6F, 0.9F}, {-3.0F, 64.0F, -0.9F, 0.75F}};
        for (float[] layer : layers) {
            double y = cloudY + layer[0] - cam.y;
            float scale = layer[1];
            float drift = time * layer[2];
            for (int ix = 0; ix < tiles; ix++) {
                for (int iz = 0; iz < tiles; iz++) {
                    double x0 = -reach + ix * step;
                    double z0 = -reach + iz * step;
                    double x1 = x0 + step;
                    double z1 = z0 + step;
                    float a00 = fade(x0, z0, reach) * layer[3];
                    float a10 = fade(x1, z0, reach) * layer[3];
                    float a11 = fade(x1, z1, reach) * layer[3];
                    float a01 = fade(x0, z1, reach) * layer[3];
                    cloud(buffer, m, x0, y, z0, cam, scale, drift, a00);
                    cloud(buffer, m, x1, y, z0, cam, scale, drift, a10);
                    cloud(buffer, m, x1, y, z1, cam, scale, drift, a11);
                    cloud(buffer, m, x0, y, z1, cam, scale, drift, a01);
                }
            }
        }
        tesselator.end();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static float fade(double x, double z, double reach) {
        double d = Math.sqrt(x * x + z * z) / reach;
        return (float) Mth.clamp(1.2 - d, 0.0, 1.0);
    }

    private static void cloud(BufferBuilder buffer, Matrix4f m, double x, double y, double z, Vec3 cam, float scale, float drift, float a) {
        float u = (float) ((x + cam.x) / scale + drift / scale);
        float v = (float) ((z + cam.z) / scale);
        buffer.vertex(m, (float) x, (float) y, (float) z).uv(u, v).color(1.0F, 1.0F, 1.0F, a).endVertex();
    }

    // ---------------------------------------------------------------- 白い空の霧

    @SubscribeEvent(priority = EventPriority.LOW, receiveCanceled = true)
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!on()) {
            return;
        }
        float w = whiteness();
        if (w <= 0.0F) {
            return;
        }
        event.setRed(Mth.lerp(w, event.getRed(), WHITE_R));
        event.setGreen(Mth.lerp(w, event.getGreen(), WHITE_G));
        event.setBlue(Mth.lerp(w, event.getBlue(), WHITE_B));
    }

    @SubscribeEvent(priority = EventPriority.LOW, receiveCanceled = true)
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (!on()) {
            return;
        }
        float w = whiteness();
        if (w <= 0.0F) {
            return;
        }
        float far = event.getFarPlaneDistance() * (1.0F - 0.75F * w);
        event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), far * 0.2F));
        event.setFarPlaneDistance(Math.max(16.0F, far));
        event.setCanceled(true);
    }
}
