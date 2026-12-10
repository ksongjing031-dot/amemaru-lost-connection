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
 * 20階「世界の中枢」の空（12月7日。階の定義の {@code environment.sky} が {@code nexus}）【補完】。
 *
 * <ul>
 *   <li>空：虚空の淡い灰白（上はうすい青灰、地平線はほとんど白、下は灰）。NULL の白に侵された中枢</li>
 *   <li>遠くの空に、大きな細い環が何本も、ゆっくり回る（リンク・コアの環の、ずっと外の影）。決戦の間は、ところどころ白く欠ける</li>
 *   <li>決戦が終わって（コアが再起動して）からは、空の色が少しあたたかくなり、環が金色に光る</li>
 * </ul>
 * リンク・コアの球そのものは、コアの間の上に {@link ClientFinale} が描く。
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT)
public final class NexusSky {
    private static final int RINGS = 7;
    private static final float[] TILTS = {0.18F, -0.36F, 0.58F, -0.12F, 0.84F, -0.66F, 0.3F};
    private static final float[] SPINS = {0.006F, -0.004F, 0.003F, -0.007F, 0.005F, -0.003F, 0.004F};

    private NexusSky() {
    }

    private static boolean on() {
        return "nexus".equals(ClientTowerEnv.sky());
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
        boolean reborn = "ended".equals(ClientFinale.stage()) && ClientFinale.rebooted();
        boolean battle = ClientFinale.running();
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
        float[] bands = {-1.5708F, -0.3F, -0.05F, 0.0F, 0.12F, 0.45F, 0.9F, 1.5708F};
        float warm = reborn ? 0.04F : 0.0F;
        float[][] colors = {
                {0.46F, 0.47F, 0.52F, 1.0F}, {0.62F, 0.63F, 0.68F, 1.0F}, {0.78F, 0.79F, 0.83F, 1.0F}, {0.88F + warm, 0.89F + warm * 0.6F, 0.92F, 1.0F},
                {0.84F + warm, 0.86F + warm * 0.5F, 0.9F, 1.0F}, {0.76F, 0.79F, 0.85F, 1.0F}, {0.68F, 0.72F, 0.8F, 1.0F}, {0.6F, 0.64F, 0.74F, 1.0F}};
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
        // 遠くの細い環（ふだんは灰の影。決戦の間は白く欠ける。再起動の後は金色に光る）
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int steps = 96;
        for (int k = 0; k < RINGS; k++) {
            float red = reborn ? 0.98F : 0.5F;
            float green = reborn ? 0.82F : 0.52F;
            float blue = reborn ? 0.48F : 0.58F;
            float alpha = reborn ? 0.5F : 0.28F;
            float tilt = TILTS[k];
            float spin = SPINS[k] * time * 6.0F + k * 0.9F;
            float width = 0.01F + 0.004F * (k % 3);
            float radius = 54.0F - k * 0.7F;
            for (int i = 0; i < steps; i++) {
                float t0 = i * Mth.TWO_PI / steps;
                float t1 = (i + 1) * Mth.TWO_PI / steps;
                float gap = battle ? (Mth.sin(t0 * 5.0F + k * 1.3F + time * 0.4F) > 0.55F ? 0.0F : 1.0F) : 1.0F;
                float a = alpha * gap;
                if (a <= 0.0F) {
                    continue;
                }
                ring(buffer, m, radius, tilt, spin, t0, -width, red, green, blue, a);
                ring(buffer, m, radius, tilt, spin, t1, -width, red, green, blue, a);
                ring(buffer, m, radius, tilt, spin, t1, width, red, green, blue, a);
                ring(buffer, m, radius, tilt, spin, t0, width, red, green, blue, a);
            }
        }
        tesselator.end();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void sphere(BufferBuilder buffer, Matrix4f m, float r, float yaw, float pitch, float[] c) {
        buffer.vertex(m, r * Mth.cos(pitch) * Mth.cos(yaw), r * Mth.sin(pitch), r * Mth.cos(pitch) * Mth.sin(yaw)).color(c[0], c[1], c[2], c[3])
                .endVertex();
    }

    private static void ring(BufferBuilder buffer, Matrix4f m, float r, float tilt, float spin, float t, float off, float red, float green,
                             float blue, float a) {
        float x = Mth.cos(t);
        float z = Mth.sin(t);
        float y1 = off * Mth.cos(tilt) - z * Mth.sin(tilt);
        float z1 = off * Mth.sin(tilt) + z * Mth.cos(tilt);
        float x2 = x * Mth.cos(spin) + z1 * Mth.sin(spin);
        float z2 = -x * Mth.sin(spin) + z1 * Mth.cos(spin);
        buffer.vertex(m, x2 * r, y1 * r, z2 * r).color(red, green, blue, Mth.clamp(a, 0.0F, 1.0F)).endVertex();
    }
}
