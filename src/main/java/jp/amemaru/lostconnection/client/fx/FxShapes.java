package jp.amemaru.lostconnection.client.fx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import jp.amemaru.lostconnection.core.registry.ModParticles;
import jp.amemaru.lostconnection.particle.FxParticleOptions;
import jp.amemaru.lostconnection.particle.FxParticleType;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * 12月9日のご要望「エフェクトの使いまわしになっていて色しか変わらないので、プレイヤーとボスの両方に、もっと違うエフェクトを
 * 追加する」【補完】：形のちがう演出（クライアント専用）。{@link FxWorld} の形（陣・波紋・斬撃の弧・光の帯・稲妻・とげなど）に足す。
 *
 * <ul>
 *   <li>{@link ClawMarks}：3本の爪あと（相手の前に、こちらを向いて刻まれる）</li>
 *   <li>{@link Crescent}：飛ぶ三日月の刃（地面と平らか、傾けて。通ったあとに光の粒）</li>
 *   <li>{@link ImpactStar}：打撃の放射の光（ふくらんでから消える。白い芯を重ねる）</li>
 *   <li>{@link Vortex}：立ちのぼる渦（2〜3本のらせんの帯と、足もとの渦の紋）</li>
 *   <li>{@link Helix}：2点を結ぶ、からみ合う2本の糸</li>
 *   <li>{@link RuneRing}：紋字の輪が、重なって立ちのぼる</li>
 *   <li>{@link Tendrils}：地面から、うねる影の手（暗い色も見えるよう、光を足さずに描く）</li>
 *   <li>粒の道具：{@link #ripple}（間をおいて広がる波紋）・{@link #shatter}（かけらが割れて飛ぶ）・{@link #swirlParticles}（らせんに
 *       舞う花びら・羽根）・{@link #debris}（地面からはねる石）</li>
 * </ul>
 */
public final class FxShapes {
    private FxShapes() {
    }

    private static Vec3 forward(float yaw) {
        double rad = Math.toRadians(yaw);
        return new Vec3(-Math.sin(rad), 0.0, Math.cos(rad));
    }

    private static Vec3 side(float yaw) {
        double rad = Math.toRadians(yaw);
        return new Vec3(-Math.cos(rad), 0.0, -Math.sin(rad));
    }

    // ---------------------------------------------------------------- 爪あと

    /** 3本の爪あと：{@code yaw}（打った人の向き）に向かい合う面に、さっと刻まれて薄れる。 */
    public static final class ClawMarks extends FxWorld.Visual {
        private final FxWorld.Anchor anchor;
        private final float yaw;
        private final float size;
        private final int color;
        private final float roll;

        public ClawMarks(FxWorld.Anchor anchor, float yaw, float size, int color, int life, float roll) {
            super(life);
            this.anchor = anchor;
            this.yaw = yaw;
            this.size = size;
            this.color = color;
            this.roll = roll;
        }

        @Override
        public void render(FxDraw draw, ClientLevel level) {
            float partial = draw.partialTick();
            float t = age + partial;
            float grow = Mth.clamp(t / 3.0F, 0.0F, 1.0F);
            float a = fade(partial, 0, Math.max(4, life / 2));
            Vec3 center = anchor.get(level, partial).subtract(forward(yaw).scale(0.35));
            double r = Math.toRadians(roll);
            Vec3 u = side(yaw).scale(Math.cos(r)).add(0.0, Math.sin(r), 0.0);
            Vec3 v = new Vec3(0.0, Math.cos(r), 0.0).subtract(side(yaw).scale(Math.sin(r)));
            float h = size / 2.0F * (0.7F + 0.3F * grow);
            Vec3 du = u.scale(h);
            Vec3 dv = v.scale(h);
            VertexConsumer vc = draw.glow(FxTextures.CLAW);
            draw.quad(vc, center.subtract(du).add(dv), center.subtract(du).subtract(dv), center.add(du).subtract(dv), center.add(du).add(dv),
                    0.0F, 0.0F, grow, 1.0F, color, a);
            Vec3 du2 = du.scale(0.94);
            Vec3 dv2 = dv.scale(0.94);
            draw.quad(vc, center.subtract(du2).add(dv2), center.subtract(du2).subtract(dv2), center.add(du2).subtract(dv2),
                    center.add(du2).add(dv2), 0.0F, 0.0F, grow, 1.0F, 0xFFFFFF, a * 0.55F);
        }

        @Override
        protected boolean alive(ClientLevel level) {
            return anchor.present(level);
        }
    }

    // ---------------------------------------------------------------- 飛ぶ三日月

    /** 飛ぶ三日月の刃：{@code from} から {@code yaw} の向きへ、{@code distance} だけ飛ぶ。{@code tilt} は傾き（度。0で平ら）。 */
    public static final class Crescent extends FxWorld.Visual {
        private final Vec3 from;
        private final float yaw;
        private final float distance;
        private final float width;
        private final float tilt;
        private final int color;

        public Crescent(Vec3 from, float yaw, float distance, float width, float tilt, int color, int life) {
            super(life);
            this.from = from;
            this.yaw = yaw;
            this.distance = distance;
            this.width = width;
            this.tilt = tilt;
            this.color = color;
        }

        private Vec3 at(float t) {
            return from.add(forward(yaw).scale(distance * Mth.clamp(t / life, 0.0F, 1.0F)));
        }

        @Override
        protected void onTick(ClientLevel level) {
            Vec3 at = at(age);
            RandomSource random = level.random;
            for (int i = 0; i < 2; i++) {
                Vec3 s = side(yaw).scale((random.nextDouble() - 0.5) * width);
                FxBudget.add(level, Fx.glow(color, 0.12F, 10), at.x + s.x, at.y + s.y, at.z + s.z, 0.0, 0.01, 0.0);
            }
        }

        @Override
        public void render(FxDraw draw, ClientLevel level) {
            float partial = draw.partialTick();
            float t = age + partial;
            float a = fade(partial, 1, Math.max(3, life / 3));
            Vec3 center = at(t);
            Vec3 f = forward(yaw);
            double r = Math.toRadians(tilt);
            Vec3 s = side(yaw).scale(Math.cos(r)).add(0.0, Math.sin(r), 0.0);
            Vec3 half = s.scale(width / 2.0);
            Vec3 depth = f.scale(width / 4.0);
            VertexConsumer vc = draw.glow(FxTextures.CRESCENT);
            // 凸の側（テクスチャの上＝明るいふち）が進む向き
            draw.quad(vc, center.subtract(half).add(depth), center.subtract(half).subtract(depth), center.add(half).subtract(depth),
                    center.add(half).add(depth), 0.0F, 0.0F, 1.0F, 1.0F, color, a);
            draw.quad(vc, center.subtract(half.scale(0.9)).add(depth.scale(0.9)), center.subtract(half.scale(0.9)).subtract(depth.scale(0.9)),
                    center.add(half.scale(0.9)).subtract(depth.scale(0.9)), center.add(half.scale(0.9)).add(depth.scale(0.9)), 0.0F, 0.0F,
                    1.0F, 1.0F, 0xFFFFFF, a * 0.6F);
        }
    }

    // ---------------------------------------------------------------- 打撃の光

    /** 打撃の放射の光：はじめの数 tick で大きくなり、白い芯と重なって消える。 */
    public static final class ImpactStar extends FxWorld.Visual {
        private final FxWorld.Anchor anchor;
        private final float size;
        private final int color;
        private final float rotation;

        public ImpactStar(FxWorld.Anchor anchor, float size, int color, int life, float rotation) {
            super(life);
            this.anchor = anchor;
            this.size = size;
            this.color = color;
            this.rotation = rotation;
        }

        @Override
        public void render(FxDraw draw, ClientLevel level) {
            float partial = draw.partialTick();
            float t = age + partial;
            float grow = 1.0F - (float) Math.pow(1.0F - Mth.clamp(t / 3.0F, 0.0F, 1.0F), 3.0);
            float a = fade(partial, 0, Math.max(3, life - 2));
            Vec3 center = anchor.get(level, partial);
            VertexConsumer vc = draw.glow(FxTextures.BURST);
            draw.billboard(vc, center, size * (0.4F + 0.6F * grow), rotation, color, a);
            draw.billboard(vc, center, size * 0.55F * (0.4F + 0.6F * grow), rotation + 0.4F, 0xFFFFFF, a * 0.8F);
        }

        @Override
        protected boolean alive(ClientLevel level) {
            return anchor.present(level);
        }
    }

    // ---------------------------------------------------------------- 渦

    /** 立ちのぼる渦：{@code arms} 本のらせんの帯が回りながら昇り、足もとに渦の紋。 */
    public static final class Vortex extends FxWorld.Visual {
        private final FxWorld.Anchor anchor;
        private final float radius;
        private final float height;
        private final int color;
        private final int arms;
        private final float spin;

        public Vortex(FxWorld.Anchor anchor, float radius, float height, int color, int life, int arms, float spin) {
            super(life);
            this.anchor = anchor;
            this.radius = radius;
            this.height = height;
            this.color = color;
            this.arms = Math.max(1, arms);
            this.spin = spin;
        }

        @Override
        public void render(FxDraw draw, ClientLevel level) {
            float partial = draw.partialTick();
            float t = age + partial;
            float a = fade(partial, 3, Math.max(4, life / 3));
            float rise = Mth.clamp(t / 6.0F, 0.0F, 1.0F);
            Vec3 base = anchor.get(level, partial);
            VertexConsumer beam = draw.glow(FxTextures.BEAM);
            int steps = 14;
            for (int arm = 0; arm < arms; arm++) {
                Vec3[] points = new Vec3[steps + 1];
                for (int i = 0; i <= steps; i++) {
                    float k = i / (float) steps;
                    float angle = t * spin + arm * Mth.TWO_PI / arms + k * Mth.TWO_PI * 1.4F;
                    float r = radius * (0.45F + 0.55F * k);
                    points[i] = base.add(Mth.cos(angle) * r, k * height * rise, Mth.sin(angle) * r);
                }
                draw.polyline(beam, points, 0.22F, color, a * 0.9F);
                draw.polyline(beam, points, 0.07F, 0xFFFFFF, a * 0.7F);
            }
            draw.ground(draw.glow(FxTextures.SWIRL), base.add(0.0, 0.04, 0.0), radius * 1.15F, -t * spin * 1.3F, color, a * 0.8F);
        }

        @Override
        protected boolean alive(ClientLevel level) {
            return anchor.present(level);
        }
    }

    // ---------------------------------------------------------------- からみ合う糸

    /** 2点を結ぶ、からみ合う2本の糸（色はそれぞれ）。ねじれが少しずつ進む。 */
    public static final class Helix extends FxWorld.Visual {
        private final FxWorld.Anchor from;
        private final FxWorld.Anchor to;
        private final float radius;
        private final int color;
        private final int color2;
        private final float twist;

        public Helix(FxWorld.Anchor from, FxWorld.Anchor to, float radius, int color, int color2, int life, float twist) {
            super(life);
            this.from = from;
            this.to = to;
            this.radius = radius;
            this.color = color;
            this.color2 = color2;
            this.twist = twist;
        }

        @Override
        public void render(FxDraw draw, ClientLevel level) {
            float partial = draw.partialTick();
            float t = age + partial;
            Vec3 a = from.get(level, partial);
            Vec3 b = to.get(level, partial);
            Vec3 dir = b.subtract(a);
            double length = dir.length();
            if (length < 1.0E-3) {
                return;
            }
            Vec3 n = dir.scale(1.0 / length);
            Vec3 p = Math.abs(n.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
            Vec3 e1 = n.cross(p).normalize();
            Vec3 e2 = n.cross(e1).normalize();
            float alpha = fade(partial, 2, Math.max(4, life / 3));
            int steps = Mth.clamp((int) (length * 4), 8, 48);
            VertexConsumer vc = draw.glow(FxTextures.BEAM);
            for (int strand = 0; strand < 2; strand++) {
                Vec3[] points = new Vec3[steps + 1];
                for (int i = 0; i <= steps; i++) {
                    float k = i / (float) steps;
                    double angle = t * twist + k * length * 2.4 + strand * Math.PI;
                    double r = radius * Math.sin(Math.PI * k) * 0.8 + radius * 0.2;
                    points[i] = a.add(dir.scale(k)).add(e1.scale(Math.cos(angle) * r)).add(e2.scale(Math.sin(angle) * r));
                }
                draw.polyline(vc, points, 0.12F, strand == 0 ? color : color2, alpha);
            }
        }

        @Override
        protected boolean alive(ClientLevel level) {
            return from.present(level) && to.present(level);
        }
    }

    // ---------------------------------------------------------------- 紋字の輪

    /** 紋字の輪が {@code rings} 段、交互に逆回りしながら立ちのぼる。 */
    public static final class RuneRing extends FxWorld.Visual {
        private final FxWorld.Anchor anchor;
        private final float radius;
        private final float height;
        private final int color;
        private final int rings;
        private final float rise;

        public RuneRing(FxWorld.Anchor anchor, float radius, float height, int color, int life, int rings, float rise) {
            super(life);
            this.anchor = anchor;
            this.radius = radius;
            this.height = height;
            this.color = color;
            this.rings = Math.max(1, rings);
            this.rise = rise;
        }

        @Override
        public void render(FxDraw draw, ClientLevel level) {
            float partial = draw.partialTick();
            float t = age + partial;
            float a = fade(partial, 3, Math.max(5, life / 3));
            Vec3 base = anchor.get(level, partial);
            VertexConsumer vc = draw.glow(FxTextures.RUNE_RING);
            int segments = Mth.clamp((int) (radius * 10), 16, 48);
            for (int i = 0; i < rings; i++) {
                float y = 0.1F + i * height * 0.9F + t * rise;
                float r = radius * (1.0F - i * 0.18F);
                float spin = (i % 2 == 0 ? 1.0F : -1.0F) * t * 0.06F;
                draw.ringWall(vc, base.add(0.0, y, 0.0), r, height * 0.5F, segments, spin, Math.max(2.0F, r * 3.0F), color, a, a);
            }
        }

        @Override
        protected boolean alive(ClientLevel level) {
            return anchor.present(level);
        }
    }

    // ---------------------------------------------------------------- 影の手

    /** 地面からうねって伸びる影の手（{@code count} 本）。暗い色も見えるよう、光を足さずに描く。 */
    public static final class Tendrils extends FxWorld.Visual {
        private final Vec3 center;
        private final float radius;
        private final float height;
        private final int count;
        private final int color;
        private final float[] seeds;

        public Tendrils(Vec3 center, float radius, float height, int count, int color, int life, long seed) {
            super(life);
            this.center = center;
            this.radius = radius;
            this.height = height;
            this.count = Math.max(1, count);
            this.color = color;
            this.seeds = new float[this.count * 2];
            java.util.Random random = new java.util.Random(seed);
            for (int i = 0; i < seeds.length; i++) {
                seeds[i] = random.nextFloat();
            }
        }

        @Override
        public void render(FxDraw draw, ClientLevel level) {
            float partial = draw.partialTick();
            float t = age + partial;
            float up = Mth.clamp(t / 5.0F, 0.0F, 1.0F);
            float a = fade(partial, 1, Math.max(5, life / 3)) * 0.85F;
            VertexConsumer vc = draw.translucent(FxTextures.BEAM);
            int steps = 10;
            for (int i = 0; i < count; i++) {
                double angle = (i + seeds[i * 2] * 0.6) / count * Math.PI * 2.0;
                double r = radius * (0.5 + 0.5 * seeds[i * 2 + 1]);
                Vec3 root = center.add(Math.cos(angle) * r, 0.05, Math.sin(angle) * r);
                Vec3 inward = new Vec3(-Math.cos(angle), 0.0, -Math.sin(angle));
                Vec3[] points = new Vec3[steps + 1];
                for (int k = 0; k <= steps; k++) {
                    float q = k / (float) steps;
                    double wave = Math.sin(q * 5.0 + t * 0.35 + i) * 0.25 * q;
                    Vec3 sideways = new Vec3(-inward.z, 0.0, inward.x).scale(wave);
                    points[k] = root.add(inward.scale(q * q * r * 0.6)).add(0.0, q * height * up, 0.0).add(sideways);
                }
                draw.polyline(vc, points, 0.22F * (1.0F - 0.3F), color, a);
            }
        }
    }

    // ---------------------------------------------------------------- 粒と波紋の道具

    /** 間をおいて広がる波紋（{@code count} 重。音・こだま・静けさ）。{@code height} は輪の壁の高さ。 */
    public static void ripple(Vec3 center, float radius, int count, int gap, int color, int color2, float height) {
        for (int i = 0; i < count; i++) {
            int c = i % 2 == 0 ? color : color2;
            float r = radius * (1.0F + i * 0.12F);
            if (i == 0) {
                FxWorld.add(new FxWorld.Shockwave(center, 0.3F, r, 18, c, height, 0.75F));
            } else {
                FxWorld.later(i * gap, () -> FxWorld.add(new FxWorld.Shockwave(center, 0.3F, r, 18, c, height * 0.6F, 0.6F)));
            }
        }
    }

    /** かけらが割れて飛ぶ（氷・鏡・ガラス）。真ん中に星の光。 */
    public static void shatter(ClientLevel level, Vec3 at, int count, int color, int color2, float speed) {
        RandomSource random = level.random;
        for (int i = 0; i < count; i++) {
            Vec3 dir = Fx.randomDirection(random);
            double s = speed * (0.5 + random.nextDouble() * 0.7);
            int c = random.nextBoolean() ? color : color2;
            FxBudget.add(level, Fx.shard(c, 0.14F + random.nextFloat() * 0.1F, 18 + random.nextInt(10)), at.x, at.y, at.z, dir.x * s,
                    Math.abs(dir.y) * s + 0.05, dir.z * s);
        }
        FxWorld.add(new FxWorld.Flare(FxWorld.Anchor.at(at), 1.6F, color2, 6, FxTextures.STAR, 0.2F, 2));
    }

    /** らせんに舞う粒（花びら・羽根・紋字）：まわりから中へ回りこみ、昇る。 */
    public static void swirlParticles(ClientLevel level, FxParticleType type, Vec3 center, float radius, float height, int count, int color,
                                      int color2, float size, int life) {
        RandomSource random = level.random;
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double r = radius * (0.4 + random.nextDouble() * 0.6);
            double y = random.nextDouble() * height;
            double tangent = 0.08 + random.nextDouble() * 0.06;
            int c = random.nextBoolean() ? color : color2;
            FxBudget.add(level, FxParticleOptions.of(type, c, size * (0.8F + random.nextFloat() * 0.5F), life + random.nextInt(life / 2 + 1)),
                    center.x + Math.cos(angle) * r, center.y + y, center.z + Math.sin(angle) * r,
                    -Math.sin(angle) * tangent - Math.cos(angle) * 0.02, 0.03 + random.nextDouble() * 0.03,
                    Math.cos(angle) * tangent - Math.sin(angle) * 0.02);
        }
    }

    /** 地面からはねる石と土けむり。 */
    public static void debris(ClientLevel level, Vec3 at, float radius, int count, int stone, int dust) {
        RandomSource random = level.random;
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double r = random.nextDouble() * radius;
            double s = 0.12 + random.nextDouble() * 0.18;
            FxBudget.add(level, FxParticleOptions.of(ModParticles.SHARD.get(), stone, 0.16F + random.nextFloat() * 0.12F, 20 + random.nextInt(10)),
                    at.x + Math.cos(angle) * r, at.y + 0.1, at.z + Math.sin(angle) * r, Math.cos(angle) * s * 0.4, s, Math.sin(angle) * s * 0.4);
        }
        for (int i = 0; i < count / 2; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double r = radius * (0.6 + random.nextDouble() * 0.4);
            FxBudget.add(level, FxParticleOptions.of(ModParticles.SMOKE.get(), dust, 0.6F + random.nextFloat() * 0.5F, 24 + random.nextInt(12)),
                    at.x + Math.cos(angle) * r, at.y + 0.2, at.z + Math.sin(angle) * r, Math.cos(angle) * 0.03, 0.02, Math.sin(angle) * 0.03);
        }
    }
}
