package jp.amemaru.lostconnection.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * 地面の予兆（当たる所）を描く。敵の体のまわりの予兆（{@link AmemaruMobRenderer}）と、地面の印（{@link GroundMarkerRenderer}）で使う。
 *
 * <p>形はどれも同じ見せ方：うすい赤で当たる所を塗り、ふちを濃くし、打つときに向かって明るい線が進む（いつ来るかが分かる）。
 * 座標は描く所の真ん中（足もと）から。前は +z。</p>
 */
public final class TelegraphDraw {
    private static final ResourceLocation TEXTURE = AmemaruMod.id("textures/fx/telegraph.png");
    private static final int COLOR = 0xFF4A3A;
    /** 青の印（みんなで集まって受ける所。11月24日）。 */
    public static final int SHARE_COLOR = 0x48C8FF;
    /** 今描く色（{@link #withColor} の間だけ変わる。描くのは描画のスレッドだけ）。 */
    private static int color = COLOR;
    private static final int SEGMENTS = 32;
    /** 12月9日：白い床の上で描いているか（{@link #inked} の間だけ。描くのは描画のスレッドだけ）。 */
    private static boolean ink;
    /** 白い床の上の予兆の下に敷く、影の色（暗い葡萄色）。 */
    public static final int INK_SHADOW = 0x1C0E16;
    /** 白い床の上の予兆の赤（ふつうの赤より濃く、少し青みをさした赤）。 */
    public static final int INK_RED = 0xE81830;

    private TelegraphDraw() {
    }

    /**
     * 12月9日のご要望「NULLの攻撃が少し見ずらい」：白い床（20階「世界の中枢」の白い虚空）の上の予兆を描く。うすい赤は、白い床の上では
     * うすい桃色にしか見えない。まず当たる所に暗い影を敷き（ふちの外には細い黒い線）、その上に濃い赤で描く。{@code on} が false なら、
     * ふつうに描く。
     */
    public static void inked(boolean on, Runnable draw) {
        if (!on) {
            draw.run();
            return;
        }
        boolean before = ink;
        int beforeColor = color;
        ink = true;
        if (color == COLOR) {
            color = INK_RED;
        }
        try {
            draw.run();
        } finally {
            ink = before;
            color = beforeColor;
        }
    }

    /** 影を敷く（予兆の少し下に、暗い色で）。 */
    private static void shadow(PoseStack poseStack, Runnable pass) {
        int before = color;
        color = INK_SHADOW;
        poseStack.pushPose();
        poseStack.translate(0.0F, -0.02F, 0.0F);
        try {
            pass.run();
        } finally {
            poseStack.popPose();
            color = before;
        }
    }

    /** 影の輪（半径 r0〜r1 を暗く塗り、ふちを、もっと暗く太く。外に細い線がはみ出す）。 */
    private static void shadowRing(VertexConsumer consumer, PoseStack poseStack, float r0, float r1, int alpha) {
        int segments = Math.max(SEGMENTS, Math.min(96, Math.round(r1 * 2.0F)));
        int edge = Math.min(255, alpha + 30);
        for (int i = 0; i < segments; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / segments);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / segments);
            wedge(consumer, poseStack, a0, a1, r0, r1, Math.round(alpha * 0.5F));
            wedge(consumer, poseStack, a0, a1, Math.max(r0, r1 - 0.35F), r1 + 0.16F, edge);
            if (r0 > 0.0F) {
                wedge(consumer, poseStack, a0, a1, Math.max(0.0F, r0 - 0.16F), Math.min(r1, r0 + 0.35F), edge);
            }
        }
    }

    /**
     * 12月9日：浮かぶ敵（20階の NULL は∅の紋の3マス上に浮かぶ）の足もとから、下の床までの高さ（見つからなければ 0）。予兆は床に描く
     * （宙に描くと、下からは横から見た薄い線にしか見えない）。重さのない（浮かぶ・飛ぶ）敵だけ。水の中は {@link #waterLift} にまかせる。
     */
    public static float groundDrop(Entity entity) {
        if (!entity.isNoGravity() || entity.onGround() || entity.isInWater()) {
            return 0.0F;
        }
        Level level = entity.level();
        double y = entity.getY();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Mth.floor(entity.getX()), Mth.floor(y + 0.01), Mth.floor(entity.getZ()));
        for (int i = 0; i <= AmemaruMob.TELEGRAPH_DROP_MAX; i++) {
            FluidState fluid = level.getFluidState(pos);
            if (!fluid.isEmpty()) {
                double top = pos.getY() + fluid.getHeight(level, pos);
                if (top <= y + 0.01) {
                    return (float) Math.max(0.0, y - top);
                }
            }
            BlockState state = level.getBlockState(pos);
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                double top = pos.getY() + shape.max(Direction.Axis.Y);
                if (top <= y + 0.01) {
                    return (float) Math.max(0.0, y - top);
                }
            }
            pos.move(Direction.DOWN);
        }
        return 0.0F;
    }

    /** その間だけ色を変えて描く。 */
    public static void withColor(int rgb, Runnable draw) {
        int before = color;
        color = rgb;
        try {
            draw.run();
        } finally {
            color = before;
        }
    }

    /** 青の印の内向きの矢じり（真ん中へ集まれ）。外の輪のすぐ内側に4つ、回りながら少しずつ真ん中へ寄る。 */
    public static void gatherArrows(VertexConsumer consumer, PoseStack poseStack, float radius, float age, int alpha) {
        float spin = age * 0.03F;
        float pull = (age * 0.05F) % 1.0F;
        for (int i = 0; i < 4; i++) {
            float a = spin + (float) (i * Math.PI / 2.0);
            float r1 = radius * (0.85F - 0.35F * pull);
            float r0 = Math.max(0.2F, r1 - radius * 0.22F);
            wedge(consumer, poseStack, a - 0.22F, a, r0, r1, alpha);
            wedge(consumer, poseStack, a, a + 0.22F, r0, r1, alpha);
        }
    }

    /**
     * 足もとが水なら、予兆を水面の高さに描くための持ち上げ（Phase 8 その2：3階の浅い水の中でも、予兆の円や線が見えるように）。
     */
    public static float waterLift(net.minecraft.world.entity.Entity entity) {
        net.minecraft.world.level.Level level = entity.level();
        net.minecraft.core.BlockPos feet = net.minecraft.core.BlockPos.containing(entity.getX(), entity.getY() + 0.05, entity.getZ());
        float lift = 0.0F;
        for (int i = 0; i < 3; i++) {
            net.minecraft.core.BlockPos at = feet.above(i);
            net.minecraft.world.level.material.FluidState fluid = level.getFluidState(at);
            if (fluid.isEmpty()) {
                break;
            }
            lift = (float) (at.getY() + fluid.getHeight(level, at) - entity.getY());
        }
        return Math.max(0.0F, lift);
    }

    public static VertexConsumer consumer(MultiBufferSource buffer) {
        return buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
    }

    /** 濃さ（0〜255）。打つときが近いほど濃く、少し脈打つ。 */
    public static int alpha(float progress, float age) {
        float pulse = 0.5F + 0.5F * Mth.sin(age * 0.6F);
        return Math.round((0.38F + 0.45F * progress + 0.15F * pulse) * 255.0F);
    }

    /** まっすぐな帯（幅 {@code width}・長さ {@code length}。前へ）。明るい線が手前から奥へ進む。 */
    public static void band(VertexConsumer consumer, PoseStack poseStack, float width, float length, float progress, int alpha) {
        float half = width / 2.0F;
        if (ink) {
            int edge = Math.min(255, alpha + 30);
            shadow(poseStack, () -> {
                quad(consumer, poseStack, -half, 0.0F, half, length, Math.round(alpha * 0.5F));
                quad(consumer, poseStack, -half - 0.16F, 0.0F, -half + 0.3F, length, edge);
                quad(consumer, poseStack, half - 0.3F, 0.0F, half + 0.16F, length, edge);
                quad(consumer, poseStack, -half - 0.16F, Math.max(0.0F, length - 0.3F), half + 0.16F, length + 0.16F, edge);
            });
        }
        quad(consumer, poseStack, -half, 0.0F, half, length, alpha);
        float sweep = length * progress;
        quad(consumer, poseStack, -half, Math.max(0.0F, sweep - 0.4F), half, sweep, Math.min(255, alpha + 60));
        // ふち
        quad(consumer, poseStack, -half, 0.0F, -half + 0.12F, length, Math.min(255, alpha + 40));
        quad(consumer, poseStack, half - 0.12F, 0.0F, half, length, Math.min(255, alpha + 40));
    }

    /** 円（半径 {@code radius}）。明るい輪が真ん中から広がる。 */
    public static void circle(VertexConsumer consumer, PoseStack poseStack, float radius, float progress, int alpha) {
        if (ink) {
            shadow(poseStack, () -> shadowRing(consumer, poseStack, 0.0F, radius, alpha));
        }
        for (int i = 0; i < SEGMENTS; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / SEGMENTS);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / SEGMENTS);
            float inner = radius * progress;
            wedge(consumer, poseStack, a0, a1, Math.max(0.0F, inner - 0.3F), inner, Math.min(255, alpha + 60));
            wedge(consumer, poseStack, a0, a1, radius - 0.2F, radius, alpha);
            wedge(consumer, poseStack, a0, a1, 0.0F, radius - 0.2F, alpha / 3);
        }
    }

    /**
     * 部屋のほぼ全体が打たれる所（11月28日：ボスの大技）。広い所をうすく塗り、ふちを濃くし、外から内へ3本の輪が寄ってくる
     * （打つときが近いほど速く、濃く）。
     */
    public static void field(VertexConsumer consumer, PoseStack poseStack, float radius, float progress, float age, int alpha) {
        if (ink) {
            shadow(poseStack, () -> shadowRing(consumer, poseStack, 0.0F, radius, Math.round(alpha * 0.5F)));
        }
        int segments = Math.max(SEGMENTS, Math.min(96, Math.round(radius * 2.0F)));
        float speed = 0.012F + 0.03F * progress;
        for (int i = 0; i < segments; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / segments);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / segments);
            wedge(consumer, poseStack, a0, a1, 0.0F, radius - 0.3F, alpha / 6);
            wedge(consumer, poseStack, a0, a1, radius - 0.3F, radius, Math.min(255, alpha + 30));
            for (int k = 0; k < 3; k++) {
                float t = 1.0F - ((age * speed + k / 3.0F) % 1.0F);
                float r = radius * t;
                if (r > 0.6F) {
                    wedge(consumer, poseStack, a0, a1, r - 0.35F, r, Math.round(alpha * 0.7F));
                }
            }
        }
    }

    /** 前の扇形（開き {@code angleDegrees}・半径 {@code radius}）。明るい弧が手前から広がる。 */
    public static void cone(VertexConsumer consumer, PoseStack poseStack, float angleDegrees, float radius, float progress, int alpha) {
        float half = (float) Math.toRadians(Mth.clamp(angleDegrees, 5.0F, 360.0F) / 2.0F);
        // 前（+z）は wedge の角度で 90度
        float start = (float) (Math.PI / 2.0) - half;
        int segments = Math.max(4, Math.round(SEGMENTS * (half * 2.0F) / (float) (Math.PI * 2.0)) + 2);
        float step = half * 2.0F / segments;
        float inner = radius * progress;
        if (ink) {
            int edge = Math.min(255, alpha + 30);
            float side = 0.3F / Math.max(1.0F, radius);
            shadow(poseStack, () -> {
                for (int i = 0; i < segments; i++) {
                    float a0 = start + step * i;
                    wedge(consumer, poseStack, a0, a0 + step, 0.0F, radius, Math.round(alpha * 0.5F));
                    wedge(consumer, poseStack, a0, a0 + step, Math.max(0.0F, radius - 0.35F), radius + 0.16F, edge);
                }
                wedge(consumer, poseStack, start - side * 0.5F, start + side, 0.0F, radius + 0.16F, edge);
                wedge(consumer, poseStack, start + half * 2.0F - side, start + half * 2.0F + side * 0.5F, 0.0F, radius + 0.16F, edge);
            });
        }
        for (int i = 0; i < segments; i++) {
            float a0 = start + step * i;
            float a1 = a0 + step;
            wedge(consumer, poseStack, a0, a1, Math.max(0.0F, inner - 0.3F), inner, Math.min(255, alpha + 60));
            wedge(consumer, poseStack, a0, a1, radius - 0.2F, radius, alpha);
            wedge(consumer, poseStack, a0, a1, 0.0F, radius - 0.2F, alpha / 3);
        }
        // 両がわのふち（細い扇で線にする）
        float edge = 0.12F / Math.max(1.0F, radius);
        wedge(consumer, poseStack, start, start + edge, 0.0F, radius, Math.min(255, alpha + 40));
        wedge(consumer, poseStack, start + half * 2.0F - edge, start + half * 2.0F, 0.0F, radius, Math.min(255, alpha + 40));
    }

    /**
     * 12月9日（20階の NULL の「ほどけの環」）：輪（内の半径 {@code inner}〜外の半径 {@code outer}）。輪の内側の円は打たれない。
     * 明るい輪が、内のふちから外へ広がる。
     */
    public static void donut(VertexConsumer consumer, PoseStack poseStack, float inner, float outer, float progress, int alpha) {
        if (ink) {
            shadow(poseStack, () -> shadowRing(consumer, poseStack, inner, outer, alpha));
        }
        int segments = Math.max(SEGMENTS, Math.min(96, Math.round(outer * 2.0F)));
        float sweep = inner + (outer - inner) * progress;
        for (int i = 0; i < segments; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / segments);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / segments);
            wedge(consumer, poseStack, a0, a1, inner, outer, alpha / 3);
            wedge(consumer, poseStack, a0, a1, inner, inner + 0.25F, Math.min(255, alpha + 40));
            wedge(consumer, poseStack, a0, a1, outer - 0.2F, outer, alpha);
            wedge(consumer, poseStack, a0, a1, Math.max(inner, sweep - 0.3F), sweep, Math.min(255, alpha + 60));
        }
    }

    /**
     * 12月9日（20階の NULL の「零の格子」）：市松の升目。半径 {@code radius} の円の中の、一辺 {@code cell} の升のうち、
     * {@code parity}（0 か 1）の升だけ（升 (i, j) の真ん中は (i×cell, j×cell)。i＋j を2で割った余りが parity の升。真ん中が円の中の升）。
     * 升は世界の東西南北にそろえる（回さない）。打たれる升を塗り、ふちを濃くし、升の真ん中から四角が広がる。
     */
    public static void grid(VertexConsumer consumer, PoseStack poseStack, float radius, float cell, int parity, float progress, int alpha) {
        float size = Math.max(1.0F, cell);
        int n = (int) Math.ceil(radius / size) + 1;
        float limit = radius / size;
        float half = size / 2.0F;
        float gap = Math.min(0.25F, size * 0.05F);
        int edge = Math.min(255, alpha + 30);
        for (int i = -n; i <= n; i++) {
            for (int j = -n; j <= n; j++) {
                if (Math.floorMod(i + j, 2) != parity || i * i + j * j > limit * limit) {
                    continue;
                }
                float cx = i * size;
                float cz = j * size;
                float x0 = cx - half + gap;
                float x1 = cx + half - gap;
                float z0 = cz - half + gap;
                float z1 = cz + half - gap;
                if (ink) {
                    shadow(poseStack, () -> {
                        quad(consumer, poseStack, x0, z0, x1, z1, Math.round(alpha * 0.5F));
                        quad(consumer, poseStack, x0 - 0.16F, z0 - 0.16F, x1 + 0.16F, z0 + 0.3F, edge);
                        quad(consumer, poseStack, x0 - 0.16F, z1 - 0.3F, x1 + 0.16F, z1 + 0.16F, edge);
                        quad(consumer, poseStack, x0 - 0.16F, z0 + 0.3F, x0 + 0.3F, z1 - 0.3F, edge);
                        quad(consumer, poseStack, x1 - 0.3F, z0 + 0.3F, x1 + 0.16F, z1 - 0.3F, edge);
                    });
                }
                quad(consumer, poseStack, x0, z0, x1, z1, alpha / 3);
                quad(consumer, poseStack, x0, z0, x1, z0 + 0.2F, alpha);
                quad(consumer, poseStack, x0, z1 - 0.2F, x1, z1, alpha);
                quad(consumer, poseStack, x0, z0 + 0.2F, x0 + 0.2F, z1 - 0.2F, alpha);
                quad(consumer, poseStack, x1 - 0.2F, z0 + 0.2F, x1, z1 - 0.2F, alpha);
                float g = (half - gap) * progress;
                if (g > 0.3F) {
                    quad(consumer, poseStack, cx - g, cz - g, cx + g, cz - g + 0.25F, Math.min(255, alpha + 60));
                    quad(consumer, poseStack, cx - g, cz + g - 0.25F, cx + g, cz + g, Math.min(255, alpha + 60));
                    quad(consumer, poseStack, cx - g, cz - g + 0.25F, cx - g + 0.25F, cz + g - 0.25F, Math.min(255, alpha + 60));
                    quad(consumer, poseStack, cx + g - 0.25F, cz - g + 0.25F, cx + g, cz + g - 0.25F, Math.min(255, alpha + 60));
                }
            }
        }
    }

    /** 地面に平らな四角（x0〜x1、奥行き z0〜z1）。 */
    public static void quad(VertexConsumer consumer, PoseStack poseStack, float x0, float z0, float x1, float z1, int alpha) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        vertex(consumer, matrix, normal, x0, z0, 0.0F, 0.0F, alpha);
        vertex(consumer, matrix, normal, x0, z1, 0.0F, 1.0F, alpha);
        vertex(consumer, matrix, normal, x1, z1, 1.0F, 1.0F, alpha);
        vertex(consumer, matrix, normal, x1, z0, 1.0F, 0.0F, alpha);
    }

    /** 地面に扇形の帯（半径 r0〜r1、角度 a0〜a1。角度 0 が +x、90度が +z）。 */
    public static void wedge(VertexConsumer consumer, PoseStack poseStack, float a0, float a1, float r0, float r1, int alpha) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        vertex(consumer, matrix, normal, Mth.cos(a0) * r0, Mth.sin(a0) * r0, 0.0F, 0.0F, alpha);
        vertex(consumer, matrix, normal, Mth.cos(a0) * r1, Mth.sin(a0) * r1, 0.0F, 1.0F, alpha);
        vertex(consumer, matrix, normal, Mth.cos(a1) * r1, Mth.sin(a1) * r1, 1.0F, 1.0F, alpha);
        vertex(consumer, matrix, normal, Mth.cos(a1) * r0, Mth.sin(a1) * r0, 1.0F, 0.0F, alpha);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal, float x, float z, float u, float v, int alpha) {
        consumer.vertex(matrix, x, 0.0F, z)
                .color((color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF, Mth.clamp(alpha, 0, 255))
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(0xF000F0)
                .normal(normal, 0.0F, 1.0F, 0.0F)
                .endVertex();
    }
}
