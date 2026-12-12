package jp.amemaru.lostconnection.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.client.fx.FxDraw;
import jp.amemaru.lostconnection.client.fx.FxTextures;
import jp.amemaru.lostconnection.client.fx.FxWorld;
import jp.amemaru.lostconnection.core.registry.ModParticles;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.network.s2c.BossImpactS2C;
import jp.amemaru.lostconnection.particle.FxParticleOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 20階の NULL の技の演出（12月9日のご要望「NULLの攻撃が少し見ずらい」「NULLの攻撃が地味、もっと攻撃のモーションやエフェクトを
 * 追加する」【補完】）。
 *
 * <p>コアの間は白い床と白い空（霧の色も淡い）。ほかのボスの演出（光を足し合わせる描き方）は、白の上では溶けて見えない。NULL の演出は、
 * ふつうの半透明で、墨の黒（NULL の∅の紋の色）・切れた糸の紅・光輪の濃い金で描く。形は NULL の姿（切れた糸・壊れた環・∅の紋）から：</p>
 * <ul>
 *   <li>白い指：墨の弧の斬撃と、指先から散る糸。断ちの白線：床を走る墨の切れ目と、立ち上がる刃の膜。溜めの間は、糸が線の先へ張る</li>
 *   <li>零の輪：輪が閉じる墨の波と、床の∅の紋。全断絶：溜めの間、NULL からみなへ糸が張り、打つと紅に弾けて切れる</li>
 *   <li>零化の波：溜めの間、NULL の下に∅の紋が広がる。打つと、墨の波と壁がコアの間いっぱいに広がる</li>
 *   <li>糸の雨：空から一本ずつ糸が降りてきて、墨のしぶきと短い糸の棘。ほどけの環：体に巻きつく糸、内へ・外へ振りほどかれる糸</li>
 *   <li>断ちの十字：床を横切る墨の十字の切れ目。ひとりの印：足もとの輪と、数える紅の弧と、頭の上の∅。零の格子：升ごとの墨の柱</li>
 * </ul>
 */
public final class NullFx {
    /** 墨（∅の紋の黒。少し紫）。 */
    static final int INK = 0x16131C;
    /** うすい墨。 */
    static final int INK_SOFT = 0x3A3644;
    /** 切れた糸の紅。 */
    static final int CUT = 0xC81A32;
    /** 光輪の金（白い床の上でも見える、濃い金）。 */
    static final int GOLD = 0xB08A2A;
    /** 塗りつぶしの素材（予兆と同じ、少しむらのある面）。 */
    private static final ResourceLocation SOLID = AmemaruMod.id("textures/fx/telegraph.png");

    private NullFx() {
    }

    /** 技の演出（{@link BossImpactFx} から。NULL の技は、すべてここで描く）。 */
    public static void play(ClientLevel level, BossImpactS2C m) {
        Vec3 at = m.at();
        float size = m.size();
        float yaw = m.yaw();
        switch (m.skill()) {
            case "finger", "finger_back" -> finger(level, at, yaw, size, m.arg(), "finger_back".equals(m.skill()));
            case "line", "line_chain" -> line(level, at, yaw, size, m.arg(), "line_chain".equals(m.skill()));
            case "line_cast" -> FxWorld.add(new Links(m.entityId(), List.of(at.add(dirOf(yaw).scale(size))), new int[0], Math.max(10, (int) m.arg()),
                    false));
            case "rings" -> ring(level, at, size);
            case "all_sever_cast" -> FxWorld.add(new Links(m.entityId(), List.of(), playerIdsNear(level, at, size), Math.max(10, (int) m.arg()),
                    true));
            case "all_sever" -> snap(level, at, size);
            case "zero_wave_cast" -> waveCast(at, size, Math.max(10, (int) m.arg()));
            case "zero_wave" -> wave(level, at, size);
            case "barrier" -> barrier(m.entityId(), at);
            case "thread_rain_cast" -> rainCast(level, m.entityId(), at);
            case "thread_fall" -> FxWorld.add(new Fall(at, size, Math.max(8, (int) m.arg())));
            case "thread_rain" -> threadLand(level, at, size);
            case "unravel_cast" -> FxWorld.add(new Coil(m.entityId(), at, size, Math.max(10, (int) m.arg())));
            case "unravel_in" -> unravelIn(level, at, size);
            case "unravel_out" -> unravelOut(level, at, m.arg(), size);
            case "sever_cross_cast" -> FxWorld.add(new Decal(at, FxTextures.ZERO_SIGN, 1.0F, 4.0F, 10, Math.max(10, (int) m.arg()), INK, 0.55F,
                    0.0F, (float) Math.toRadians(-yaw)));
            case "sever_cross" -> cross(level, at, yaw, size, m.arg());
            case "lone_mark_on" -> FxWorld.add(new Mark(m.entityId(), size, Math.max(10, (int) m.arg())));
            case "lone_mark" -> lone(level, at, size);
            case "zero_grid_cast" -> FxWorld.add(new Decal(at, FxTextures.ZERO_SIGN, 2.0F, 9.0F, 20, Math.max(10, (int) m.arg()), INK, 0.6F,
                    0.02F, 0.0F));
            case "zero_grid" -> grid(level, at, size, m.arg());
            case "tier" -> tier(level, m.entityId(), at, Math.round(size));
            // 12月10日：零の刻【補完】
            case "zero_hour_cast" -> hourCast(m.entityId(), at, size, Math.max(20, (int) m.arg()));
            case "zero_hour_knot" -> FxWorld.add(new Knot(at, size, Math.max(10, (int) m.arg())));
            case "zero_hour_warn" -> {
                FxWorld.add(new Decal(at, FxTextures.RING, size * 1.35F, size, 6, 20, CUT, 0.9F, 0.0F, 0.0F));
                FxWorld.add(new Decal(at, FxTextures.RING, size * 1.15F, size * 0.9F, 4, 12, CUT, 0.7F, 0.0F, 0.0F));
                sparks(level, at.add(0.0, 0.8, 0.0), 6, CUT);
            }
            case "zero_hour_untie" -> untie(level, at, size);
            case "zero_hour_hold" -> {
                FxWorld.add(new Wall(at, size, size * 1.8F, 3.2F, 22, GOLD, 0.75F));
                FxWorld.add(new Decal(at, FxTextures.RING, size, size * 2.2F, 10, 26, GOLD, 0.9F, 0.0F, 0.0F));
            }
            case "zero_hour" -> hourStrike(level, at, size);
            default -> {
            }
        }
    }

    /**
     * 12月9日：NULL の投影体（段階1の四つの環。白い床）の技の、白い床でも見える墨の下敷き。ほかの演出（環ごとの色と形）は
     * そのまま重ねる（{@link BossImpactFx}）。
     */
    public static void underlay(ClientLevel level, BossImpactS2C m) {
        Vec3 at = m.at();
        float size = Math.max(1.0F, m.size());
        switch (m.shape()) {
            case AmemaruMob.TELEGRAPH_CONE -> {
                float half = (m.arg() <= 0.0F ? 120.0F : m.arg()) / 2.0F;
                FxWorld.add(new Arc(at.add(0.0, 1.0, 0.0), m.yaw(), 6.0F, size * 0.95F, 1.2F, -half, half, 12, 4, INK));
            }
            case AmemaruMob.TELEGRAPH_LINE -> FxWorld.add(new Cut(at, at.add(dirOf(m.yaw()).scale(size)), m.arg() <= 0.0F ? 1.5F : m.arg(), 1.2F, 6,
                    20));
            case AmemaruMob.TELEGRAPH_CIRCLE -> {
                FxWorld.add(new Decal(at, FxTextures.RING, 1.0F, size * 1.05F, 8, 18, INK, 0.8F, 0.0F, 0.0F));
                FxWorld.add(new Decal(at, FxTextures.INK, size * 0.3F, size * 0.7F, 4, 24, INK, 0.55F, 0.0F, 0.0F));
            }
            default -> FxWorld.add(new Decal(at, FxTextures.INK, 1.0F, Math.min(size, 4.0F), 4, 20, INK, 0.6F, 0.0F, 0.0F));
        }
        smoke(level, at.add(0.0, 0.5, 0.0), 6, INK, Math.min(size, 4.0F) * 0.5F);
    }

    // ---------------------------------------------------------------- 技ごと

    private static void finger(ClientLevel level, Vec3 at, float yaw, float reach, float angle, boolean back) {
        float half = Math.max(10.0F, angle) / 2.0F;
        Vec3 c = at.add(0.0, 1.1, 0.0);
        float from = back ? half : -half;
        float to = back ? -half : half;
        FxWorld.add(new Arc(c, yaw, back ? -6.0F : 8.0F, reach * 0.95F, 1.5F, from, to, 12, 4, INK));
        FxWorld.add(new Arc(c.add(0.0, 0.25, 0.0), yaw, back ? 10.0F : -10.0F, reach * 0.7F, 0.5F, from * 0.9F, to * 0.9F, 10, 3, CUT));
        // 指先から散る糸（扇の先へ）
        List<Vec3> tips = new ArrayList<>();
        RandomSource random = level.random;
        for (int i = 0; i < 5; i++) {
            float a = yaw + (random.nextFloat() * 2.0F - 1.0F) * half;
            tips.add(at.add(dirOf(a).scale(reach * (0.6 + random.nextDouble() * 0.4))).add(0.0, 0.05, 0.0));
        }
        FxWorld.add(new Lash(at.add(0.0, 1.6, 0.0), tips, 0.5F, 4, 14, INK_SOFT));
        smoke(level, at.add(dirOf(yaw).scale(reach * 0.6)).add(0.0, 0.6, 0.0), 8, INK, reach * 0.3F);
    }

    private static void line(ClientLevel level, Vec3 at, float yaw, float length, float width, boolean chain) {
        Vec3 dir = dirOf(yaw);
        Vec3 end = at.add(dir.scale(length));
        FxWorld.add(new Cut(at, end, Math.max(1.0F, width), chain ? 1.6F : 2.4F, 6, 22));
        // 線にそって、墨の粒と紅の火の粉
        for (int i = 1; i <= 6; i++) {
            Vec3 p = at.add(dir.scale(length * i / 7.0)).add(0.0, 0.4, 0.0);
            smoke(level, p, 2, INK, 0.5F);
            sparks(level, p, 1, CUT);
        }
        FxWorld.add(new Decal(end, FxTextures.INK, 0.5F, Math.max(1.4F, width * 0.9F), 4, 30, INK, 0.75F, 0.0F, (float) Math.toRadians(yaw)));
    }

    private static void ring(ClientLevel level, Vec3 at, float radius) {
        // 輪が閉じる（外から内へ寄る墨の輪）と、床の∅
        FxWorld.add(new Decal(at, FxTextures.RING, radius * 1.3F, radius * 0.35F, 8, 16, INK, 0.85F, 0.0F, 0.0F));
        FxWorld.add(new Decal(at, FxTextures.ZERO_SIGN, radius * 0.6F, radius * 1.05F, 5, 30, INK, 0.7F, 0.0F, 0.6F));
        FxWorld.add(new Wall(at, radius * 1.1F, radius * 0.4F, 1.6F, 12, INK_SOFT, 0.6F));
        smoke(level, at.add(0.0, 0.4, 0.0), 8, INK, radius * 0.5F);
    }

    /** 全断絶が打った：張られた糸が紅に弾けて切れる（コアの間の人のところで）。 */
    private static void snap(ClientLevel level, Vec3 at, float radius) {
        for (Vec3 p : playersNear(level, at, radius)) {
            FxWorld.add(new Arc(p.add(0.0, 1.0, 0.0), level.random.nextFloat() * 360.0F, 70.0F, 1.2F, 0.35F, -70.0F, 70.0F, 10, 3, CUT));
            sparks(level, p.add(0.0, 1.0, 0.0), 6, CUT);
            smoke(level, p.add(0.0, 1.0, 0.0), 4, INK, 0.4F);
        }
        FxWorld.add(new Decal(at, FxTextures.ZERO_SIGN, 3.0F, 7.0F, 6, 26, INK, 0.7F, 0.0F, 0.0F));
        FxWorld.shake(at, 8, 0.4F);
    }

    /** 零化の波の溜め：NULL の下に∅の紋が広がり、ゆっくり回る。 */
    private static void waveCast(Vec3 at, float radius, int ticks) {
        FxWorld.add(new Decal(at, FxTextures.ZERO_SIGN, 2.0F, Math.min(radius * 0.35F, 12.0F), ticks, ticks + 6, INK, 0.65F, 0.01F, 0.0F));
        FxWorld.add(new Decal(at, FxTextures.RING, 1.0F, Math.min(radius * 0.4F, 14.0F), ticks, ticks + 6, GOLD, 0.6F, -0.02F, 0.0F));
    }

    /** 零化の波：墨の波と壁が、コアの間いっぱいに2重に広がる。 */
    private static void wave(ClientLevel level, Vec3 at, float radius) {
        FxWorld.add(new Wall(at, 2.0F, radius, 3.2F, 28, INK, 0.7F));
        FxWorld.add(new Decal(at, FxTextures.RING, 2.0F, radius * 1.05F, 26, 30, INK, 0.9F, 0.0F, 0.0F));
        FxWorld.later(6, () -> FxWorld.add(new Wall(at, 1.0F, radius * 0.9F, 1.8F, 24, CUT, 0.5F)));
        FxWorld.add(new Decal(at, FxTextures.ZERO_SIGN, 8.0F, 14.0F, 6, 34, INK, 0.75F, 0.0F, 0.0F));
        FxWorld.shake(at, 16, 1.0F);
        smoke(level, at.add(0.0, 0.6, 0.0), 24, INK, 6.0F);
    }

    /** 零化の障壁：NULL の下に、金の∅と墨の輪。 */
    private static void barrier(int entityId, Vec3 at) {
        FxWorld.add(new Decal(at, FxTextures.ZERO_SIGN, 2.0F, 5.0F, 10, 60, GOLD, 0.75F, 0.01F, 0.0F));
        FxWorld.add(new Wall(at, 4.5F, 5.0F, 2.6F, 30, INK_SOFT, 0.5F));
        FxWorld.add(new Sign(entityId, 2.4F, 40, GOLD));
    }

    /** 12月10日：零の刻の始まり：NULL の下に、逆に回る∅の紋と金の輪（数え終えるまで）。頭の前に金の∅。 */
    private static void hourCast(int entityId, Vec3 at, float reach, int ticks) {
        FxWorld.add(new Decal(at, FxTextures.ZERO_SIGN, 3.0F, Math.min(reach * 0.3F, 11.0F), 20, ticks, INK, 0.55F, -0.015F, 0.0F));
        FxWorld.add(new Decal(at, FxTextures.RING, 2.0F, Math.min(reach * 0.35F, 13.0F), 20, ticks, GOLD, 0.55F, 0.01F, 0.0F));
        FxWorld.add(new Sign(entityId, 2.6F, 50, GOLD));
        FxWorld.shake(at, 8, 0.35F);
    }

    /** 12月10日：結び目がほどけた：紅の糸が弾けて切れ、墨が散る。 */
    private static void untie(ClientLevel level, Vec3 at, float radius) {
        RandomSource random = level.random;
        for (int i = 0; i < 2; i++) {
            FxWorld.add(new Arc(at.add(0.0, 0.9 + i * 0.5, 0.0), random.nextFloat() * 360.0F, 50.0F, radius * 0.9F, 0.4F, -80.0F, 80.0F, 12, 3, CUT));
        }
        FxWorld.add(new Wall(at, radius, radius * 1.5F, 1.6F, 12, CUT, 0.55F));
        FxWorld.add(new Decal(at, FxTextures.INK, radius * 0.5F, radius * 1.1F, 4, 26, INK, 0.6F, 0.0F, random.nextFloat() * 6.28F));
        smoke(level, at.add(0.0, 0.5, 0.0), 8, INK, radius * 0.5F);
        sparks(level, at.add(0.0, 1.0, 0.0), 8, CUT);
    }

    /** 12月10日：零の刻を数え終えた：墨の波と紅の波が、コアの間いっぱいに広がる。 */
    private static void hourStrike(ClientLevel level, Vec3 at, float reach) {
        FxWorld.add(new Wall(at, 2.0F, reach, 4.2F, 30, INK, 0.8F));
        FxWorld.later(5, () -> FxWorld.add(new Wall(at, 1.0F, reach * 0.95F, 2.4F, 26, CUT, 0.55F)));
        FxWorld.add(new Decal(at, FxTextures.ZERO_SIGN, 10.0F, 18.0F, 8, 36, INK, 0.8F, 0.0F, 0.0F));
        FxWorld.shake(at, 18, 1.2F);
        smoke(level, at.add(0.0, 0.6, 0.0), 24, INK, 7.0F);
    }

    /** 糸の雨の始まり：NULL の手から、空へ何本も糸が放られる。 */
    private static void rainCast(ClientLevel level, int entityId, Vec3 at) {
        List<Vec3> tips = new ArrayList<>();
        RandomSource random = level.random;
        for (int i = 0; i < 10; i++) {
            double a = random.nextDouble() * Math.PI * 2.0;
            double r = 4.0 + random.nextDouble() * 10.0;
            tips.add(at.add(Math.cos(a) * r, 14.0 + random.nextDouble() * 4.0, Math.sin(a) * r));
        }
        FxWorld.add(new Lash(at.add(0.0, 4.5, 0.0), tips, 0.35F, 8, 22, INK_SOFT));
        FxWorld.add(new Sign(entityId, 1.6F, 22, INK));
    }

    /** 糸がひとつ降りた：墨のしぶきと、床から短い糸の棘。 */
    private static void threadLand(ClientLevel level, Vec3 at, float radius) {
        FxWorld.add(new Decal(at, FxTextures.INK, radius * 0.6F, radius * 1.25F, 3, 34, INK, 0.85F, 0.0F, level.random.nextFloat() * 6.28F));
        List<Vec3> tips = new ArrayList<>();
        RandomSource random = level.random;
        for (int i = 0; i < 4; i++) {
            double a = random.nextDouble() * Math.PI * 2.0;
            tips.add(at.add(Math.cos(a) * radius * 0.6, 1.2 + random.nextDouble() * 0.8, Math.sin(a) * radius * 0.6));
        }
        FxWorld.add(new Lash(at.add(0.0, 0.05, 0.0), tips, 0.18F, 2, 12, INK));
        sparks(level, at.add(0.0, 0.3, 0.0), 3, CUT);
        smoke(level, at.add(0.0, 0.3, 0.0), 4, INK, radius * 0.4F);
    }

    /** ほどけの環の内の円：糸が内から外へ、鞭のように振りほどかれる。 */
    private static void unravelIn(ClientLevel level, Vec3 at, float radius) {
        List<Vec3> tips = new ArrayList<>();
        for (int i = 0; i < 14; i++) {
            double a = i * Math.PI * 2.0 / 14.0 + level.random.nextDouble() * 0.2;
            tips.add(at.add(Math.cos(a) * radius, 0.1, Math.sin(a) * radius));
        }
        FxWorld.add(new Lash(at.add(0.0, 2.4, 0.0), tips, 0.4F, 4, 16, INK));
        FxWorld.add(new Decal(at, FxTextures.RING, 1.0F, radius * 1.05F, 6, 18, INK, 0.85F, 0.0F, 0.0F));
        FxWorld.add(new Decal(at, FxTextures.SWIRL, radius * 0.5F, radius * 0.95F, 6, 20, INK_SOFT, 0.45F, 0.08F, 0.0F));
        FxWorld.shake(at, 6, 0.4F);
    }

    /** ほどけの環の外の輪：内のふちから、墨の波と糸の壁がコアの間のふちまで広がる。 */
    private static void unravelOut(ClientLevel level, Vec3 at, float inner, float outer) {
        FxWorld.add(new Wall(at, inner, outer, 2.2F, 22, INK, 0.65F));
        FxWorld.add(new Decal(at, FxTextures.RING, inner, outer * 1.03F, 20, 24, INK, 0.85F, 0.0F, 0.0F));
        FxWorld.add(new Wall(at, inner, inner + 0.2F, 3.0F, 18, CUT, 0.45F));
        FxWorld.shake(at, 10, 0.6F);
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI * 2.0 / 10.0;
            smoke(level, at.add(Math.cos(a) * (inner + 2.0), 0.5, Math.sin(a) * (inner + 2.0)), 2, INK, 0.6F);
        }
    }

    /** 断ちの十字：床を横切る、墨の十字の切れ目（2本）。 */
    private static void cross(ClientLevel level, Vec3 at, float yaw, float reach, float width) {
        for (int k = 0; k < 2; k++) {
            Vec3 dir = dirOf(yaw + k * 90.0F);
            FxWorld.add(new Cut(at.subtract(dir.scale(reach)), at.add(dir.scale(reach)), Math.max(1.0F, width), 2.0F, 8, 24));
        }
        FxWorld.add(new Decal(at, FxTextures.ZERO_SIGN, 2.0F, 4.5F, 4, 26, CUT, 0.7F, 0.0F, (float) Math.toRadians(-yaw)));
        FxWorld.shake(at, 8, 0.5F);
        smoke(level, at.add(0.0, 0.6, 0.0), 10, INK, 3.0F);
    }

    /** ひとりの印が弾けた：印のついた人のまわりへ、墨の波と紅の糸。 */
    private static void lone(ClientLevel level, Vec3 at, float radius) {
        FxWorld.add(new Wall(at, 0.6F, radius, 2.4F, 14, INK, 0.7F));
        FxWorld.add(new Decal(at, FxTextures.RING, 0.6F, radius * 1.05F, 10, 16, CUT, 0.8F, 0.0F, 0.0F));
        List<Vec3> tips = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI * 2.0 / 8.0;
            tips.add(at.add(Math.cos(a) * radius, 0.1, Math.sin(a) * radius));
        }
        FxWorld.add(new Lash(at.add(0.0, 1.2, 0.0), tips, 0.3F, 3, 14, CUT));
        sparks(level, at.add(0.0, 1.0, 0.0), 8, CUT);
        FxWorld.shake(at, 6, 0.5F);
    }

    /** 零の格子：打たれた升ごとに、墨の柱が立って消える。 */
    private static void grid(ClientLevel level, Vec3 at, float radius, float arg) {
        float cell = Math.max(2.0F, Math.abs(arg));
        int parity = arg < 0.0F ? 1 : 0;
        FxWorld.add(new Pillars(at, radius, cell, parity, 16));
        FxWorld.shake(at, 10, 0.7F);
        smoke(level, at.add(0.0, 0.6, 0.0), 12, INK, radius * 0.4F);
    }

    /** 段が上がった（後半・終盤）：NULL の前に∅、床に広がる∅と金の輪。 */
    private static void tier(ClientLevel level, int entityId, Vec3 at, int tier) {
        FxWorld.add(new Sign(entityId, tier >= 3 ? 3.2F : 2.4F, 50, tier >= 3 ? CUT : INK));
        FxWorld.add(new Decal(at, FxTextures.ZERO_SIGN, 3.0F, tier >= 3 ? 16.0F : 11.0F, 20, 50, INK, 0.7F, 0.0F, 0.0F));
        FxWorld.add(new Decal(at, FxTextures.RING, 2.0F, tier >= 3 ? 20.0F : 14.0F, 24, 40, GOLD, 0.7F, 0.0F, 0.0F));
        FxWorld.shake(at, 10, 0.5F);
    }

    // ---------------------------------------------------------------- 道具

    /** 向き（度。体の向きと同じ決まり）の、前への向き（xz）。 */
    static Vec3 dirOf(float yaw) {
        double r = Math.toRadians(yaw);
        return new Vec3(-Math.sin(r), 0.0, Math.cos(r));
    }

    /** まわりの人の足もと（{@code radius} のうち。演出の場所）。 */
    private static List<Vec3> playersNear(ClientLevel level, Vec3 at, float radius) {
        List<Vec3> out = new ArrayList<>();
        double r = Math.max(4.0, radius) + 2.0;
        for (Player p : level.players()) {
            if (!p.isSpectator() && Math.hypot(p.getX() - at.x, p.getZ() - at.z) <= r && Math.abs(p.getY() - at.y) < 8.0) {
                out.add(p.position());
            }
        }
        return out;
    }

    /** まわりの人（エンティティの番号。糸を張る先）。 */
    private static int[] playerIdsNear(ClientLevel level, Vec3 at, float radius) {
        List<Integer> ids = new ArrayList<>();
        double r = Math.max(4.0, radius) + 2.0;
        for (Player p : level.players()) {
            if (!p.isSpectator() && Math.hypot(p.getX() - at.x, p.getZ() - at.z) <= r && Math.abs(p.getY() - at.y) < 8.0) {
                ids.add(p.getId());
            }
        }
        return ids.stream().mapToInt(Integer::intValue).toArray();
    }

    /** 墨の粒（ふつうの半透明の煙。白い床の上で見える）。 */
    private static void smoke(ClientLevel level, Vec3 at, int count, int rgb, float spread) {
        RandomSource random = level.random;
        for (int i = 0; i < count; i++) {
            jp.amemaru.lostconnection.client.fx.FxBudget.add(level, FxParticleOptions.of(ModParticles.SMOKE.get(), rgb, 0.35F + random.nextFloat() * 0.3F, 18 + random.nextInt(12)),
                    at.x + (random.nextDouble() - 0.5) * spread * 2.0, at.y + random.nextDouble() * 0.6, at.z + (random.nextDouble() - 0.5) * spread * 2.0,
                    (random.nextDouble() - 0.5) * 0.04, 0.02 + random.nextDouble() * 0.03, (random.nextDouble() - 0.5) * 0.04);
        }
    }

    /** 紅の火の粉（煙の粒を小さく）。 */
    private static void sparks(ClientLevel level, Vec3 at, int count, int rgb) {
        RandomSource random = level.random;
        for (int i = 0; i < count; i++) {
            Vec3 v = new Vec3(random.nextDouble() - 0.5, random.nextDouble() * 0.6, random.nextDouble() - 0.5).normalize().scale(0.12);
            jp.amemaru.lostconnection.client.fx.FxBudget.add(level, FxParticleOptions.of(ModParticles.SMOKE.get(), rgb, 0.16F + random.nextFloat() * 0.1F, 10 + random.nextInt(6)),
                    at.x, at.y, at.z, v.x, v.y, v.z);
        }
    }

    // ---------------------------------------------------------------- 形

    /** 床の模様（墨のしぶき・∅の紋・輪）：{@code grow} tick で広がりながら現れ、後半で消えていく。{@code spin} は1 tick に回るラジアン。 */
    static final class Decal extends FxWorld.Visual {
        private final Vec3 center;
        private final ResourceLocation texture;
        private final float from;
        private final float to;
        private final int grow;
        private final int color;
        private final float alpha;
        private final float spin;
        private final float rotation;

        Decal(Vec3 center, ResourceLocation texture, float from, float to, int grow, int life, int color, float alpha, float spin,
              float rotation) {
            super(life);
            this.center = center.add(0.0, 0.07, 0.0);
            this.texture = texture;
            this.from = from;
            this.to = to;
            this.grow = Math.max(1, grow);
            this.color = color;
            this.alpha = alpha;
            this.spin = spin;
            this.rotation = rotation;
        }

        @Override
        public void render(FxDraw draw, ClientLevel level) {
            float partial = draw.partialTick();
            float t = age + partial;
            float p = Mth.clamp(t / grow, 0.0F, 1.0F);
            float eased = 1.0F - (1.0F - p) * (1.0F - p);
            float radius = Mth.lerp(eased, from, to);
            float a = alpha * fade(partial, 2, Math.max(4, life / 2));
            draw.ground(draw.translucent(texture), center, radius, rotation + t * spin, color, a);
        }
    }

    /** 立ちのぼる輪の壁：半径 {@code from} から {@code to} へ広がりながら、低くなって消える。 */
    static final class Wall extends FxWorld.Visual {
        private final Vec3 center;
        private final float from;
        private final float to;
        private final float height;
        private final int color;
        private final float alpha;

        Wall(Vec3 center, float from, float to, float height, int life, int color, float alpha) {
            super(life);
            this.center = center.add(0.0, 0.04, 0.0);
            this.from = from;
            this.to = to;
            this.height = height;
            this.color = color;
            this.alpha = alpha;
        }

        @Override
        public void render(FxDraw draw, ClientLevel level) {
            float p = progress(draw.partialTick());
            float eased = 1.0F - (1.0F - p) * (1.0F - p);
            float radius = Mth.lerp(eased, from, to);
            float a = alpha * (1.0F - p * p);
            int segments = Mth.clamp((int) (radius * 3.0F), 16, 96);
            draw.ringWall(draw.translucent(FxTextures.WALL), center, radius, height * (1.0F - p * 0.6F), segments, 0.0F, Math.max(1.0F, radius),
                    color, a, 0.0F);
        }
    }

    /** 床を走る一直線の切れ目（墨の帯と紅の芯）と、そこから立ち上がって消える刃の膜。{@code sweep} tick で端まで走る。 */
    static final class Cut extends FxWorld.Visual {
        private final Vec3 from;
        private final Vec3 to;
        private final float width;
        private final float sheet;
        private final int sweep;

        Cut(Vec3 from, Vec3 to, float width, float sheet, int sweep, int life) {
            super(life);
            this.from = from.add(0.0, 0.08, 0.0);
            this.to = to.add(0.0, 0.08, 0.0);
            this.width = width;
            this.sheet = sheet;
            this.sweep = Math.max(1, sweep);
        }

        @Override
        public void render(FxDraw draw, ClientLevel level) {
            float partial = draw.partialTick();
            float t = age + partial;
            float run = Mth.clamp(t / sweep, 0.0F, 1.0F);
            float a = fade(partial, 0, Math.max(4, life - sweep));
            Vec3 head = from.lerp(to, 1.0F - (1.0F - run) * (1.0F - run));
            Vec3 dir = to.subtract(from);
            if (dir.lengthSqr() < 1.0E-6) {
                return;
            }
            Vec3 side = new Vec3(-dir.z, 0.0, dir.x).normalize();
            float len = (float) head.subtract(from).length();
            // 床の墨の帯（太い）と紅の芯（細い）
            ground(draw, draw.translucent(FxTextures.BEAM), from, head, side, width * 1.2F, len, INK, 0.9F * a);
            ground(draw, draw.translucent(FxTextures.BEAM), from.add(0.0, 0.01, 0.0), head.add(0.0, 0.01, 0.0), side, width * 0.35F, len, CUT,
                    0.85F * a);
            // 立ち上がる刃の膜（下ほど濃い）
            float rise = sheet * Mth.clamp(t / (sweep + 2.0F), 0.0F, 1.0F) * (1.0F - 0.5F * Mth.clamp((t - sweep) / Math.max(1.0F, life - sweep), 0.0F, 1.0F));
            if (rise > 0.05F) {
                VertexConsumer vc = draw.translucent(FxTextures.WALL);
                draw.quad(vc, from, from.add(0.0, rise, 0.0), head.add(0.0, rise, 0.0), head, 0.0F, 1.0F, Math.max(1.0F, len / 4.0F), 0.0F,
                        INK_SOFT, 0.55F * a);
            }
        }

        private static void ground(FxDraw draw, VertexConsumer vc, Vec3 a0, Vec3 a1, Vec3 side, float width, float length, int rgb, float alpha) {
            Vec3 s = side.scale(width / 2.0);
            draw.quad(vc, a0.add(s), a0.subtract(s), a1.subtract(s), a1.add(s), 0.0F, 0.0F, Math.max(1.0F, length / 3.0F), 1.0F, rgb, alpha);
        }
    }

    /** 弧の斬撃（墨の弧。{@link FxWorld.Slash} の、白い床でも見える形）。 */
    static final class Arc extends FxWorld.Visual {
        private final Vec3 center;
        private final float yaw;
        private final float tilt;
        private final float radius;
        private final float width;
        private final float start;
        private final float end;
        private final int sweep;
        private final int color;

        Arc(Vec3 center, float yaw, float tilt, float radius, float width, float start, float end, int life, int sweep, int color) {
            super(life);
            this.center = center;
            this.yaw = yaw;
            this.tilt = tilt;
            this.radius = radius;
            this.width = width;
            this.start = start;
            this.end = end;
            this.sweep = Math.max(1, sweep);
            this.color = color;
        }

        @Override
        public void render(FxDraw draw, ClientLevel level) {
            float partial = draw.partialTick();
            float t = age + partial;
            float swept = Mth.clamp(t / sweep, 0.0F, 1.0F);
            float head = start + (end - start) * (1.0F - (1.0F - swept) * (1.0F - swept));
            float fadeOut = Mth.clamp((life - t) / Math.max(1.0F, life - sweep), 0.0F, 1.0F);
            float tail = start + (head - start) * Mth.clamp((t - sweep) / Math.max(1.0F, life - sweep), 0.0F, 1.0F) * 0.7F;
            int segments = Mth.clamp((int) (Math.abs(head - tail) / 6.0F), 4, 48);
            draw.arc(draw.translucent(FxTextures.SLASH), center, radius, width, yaw, tilt, tail, head, segments, color, 0.35F * fadeOut, fadeOut);
        }
    }

    /** 一点から、何本もの糸が鞭のように伸びる（{@code grow} tick で先まで伸び、たわみながら消える）。 */
    static final class Lash extends FxWorld.Visual {
        private final Vec3 root;
        private final List<Vec3> tips;
        private final float width;
        private final int grow;
        private final int color;
        private final float[] seeds;

        Lash(Vec3 root, List<Vec3> tips, float width, int grow, int life, int color) {
            super(life);
            this.root = root;
            this.tips = List.copyOf(tips);
            this.width = width;
            this.grow = Math.max(1, grow);
            this.color = color;
            this.seeds = new float[this.tips.size()];
            java.util.Random random = new java.util.Random((long) (root.x * 31 + root.z * 17));
            for (int i = 0; i < seeds.length; i++) {
                seeds[i] = random.nextFloat() * 6.28F;
            }
        }

        @Override
        public void render(FxDraw draw, ClientLevel level) {
            float partial = draw.partialTick();
            float t = age + partial;
            float reach = Mth.clamp(t / grow, 0.0F, 1.0F);
            float a = fade(partial, 0, Math.max(4, life / 2)) * 0.9F;
            VertexConsumer vc = draw.translucent(FxTextures.THREAD);
            int steps = 8;
            for (int i = 0; i < tips.size(); i++) {
                Vec3 tip = root.lerp(tips.get(i), reach);
                Vec3 span = tip.subtract(root);
                Vec3 side = new Vec3(-span.z, 0.0, span.x);
                side = side.lengthSqr() < 1.0E-6 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
                Vec3[] points = new Vec3[steps + 1];
                for (int k = 0; k <= steps; k++) {
                    float q = k / (float) steps;
                    double sag = Math.sin(q * Math.PI) * (0.6 + 0.3 * Math.sin(t * 0.5F + seeds[i])) * Math.min(1.0, span.length() * 0.08);
                    points[k] = root.lerp(tip, q).add(side.scale(Math.sin(q * 3.0 + seeds[i] + t * 0.4) * 0.25 * q)).add(0.0, sag, 0.0);
                }
                draw.polyline(vc, points, width, color, a);
            }
        }
    }

    /** 空から降りてくる一本の糸（{@code ticks} で床に届く。印の真ん中へ）。 */
    static final class Fall extends FxWorld.Visual {
        private static final double HEIGHT = 14.0;
        private final Vec3 ground;
        private final float radius;
        private final int ticks;

        Fall(Vec3 ground, float radius, int ticks) {
            super(ticks + 6);
            this.ground = ground.add(0.0, 0.05, 0.0);
            this.radius = radius;
            this.ticks = Math.max(1, ticks);
        }

        @Override
        public void render(FxDraw draw, ClientLevel level) {
            float partial = draw.partialTick();
            float t = age + partial;
            float p = Mth.clamp(t / ticks, 0.0F, 1.0F);
            float a = fade(partial, 3, 6);
            Vec3 top = ground.add(0.0, HEIGHT, 0.0);
            // 先は、はじめはゆっくり、最後に速く落ちる
            Vec3 tip = top.lerp(ground, p * p);
            draw.beam(draw.translucent(FxTextures.THREAD), top, tip, 0.22F, 0.0F, 3.0F, INK, 0.15F * a, 0.9F * a);
            // 糸の先の、紅の針
            draw.billboard(draw.translucent(FxTextures.GLOW), tip, 0.5F + 0.4F * p, 0.0F, CUT, 0.8F * a);
            // 床の印の真ん中に、だんだん濃くなる墨の点
            draw.ground(draw.translucent(FxTextures.INK), ground, radius * 0.35F * (0.4F + 0.6F * p), 0.0F, INK, 0.5F * p * a);
        }
    }

    /**
     * NULL から、決まった所（線の先）と人（エンティティの番号。人について動く）へ張られる糸。だんだん張りつめ、{@code redden} なら
     * 最後に紅くなる（全断絶の溜め・断ちの白線の溜め）。
     */
    static final class Links extends FxWorld.Visual {
        private final int source;
        private final List<Vec3> points;
        private final int[] targets;
        private final boolean redden;

        Links(int source, List<Vec3> points, int[] targets, int life, boolean redden) {
            super(life);
            this.source = source;
            this.points = List.copyOf(points);
            this.targets = targets.clone();
            this.redden = redden;
        }

        @Override
        public void render(FxDraw draw, ClientLevel level) {
            Entity body = level.getEntity(source);
            if (body == null) {
                return;
            }
            float partial = draw.partialTick();
            float t = age + partial;
            float p = progress(partial);
            float a = fade(partial, 4, 3) * 0.85F;
            Vec3 from = body.getPosition(partial).add(0.0, body.getBbHeight() * 0.55, 0.0);
            List<Vec3> ends = new ArrayList<>(points);
            for (int id : targets) {
                Entity target = level.getEntity(id);
                if (target != null) {
                    ends.add(target.getPosition(partial));
                }
            }
            VertexConsumer vc = draw.translucent(FxTextures.THREAD);
            int color = redden && p > 0.75F ? CUT : INK;
            int steps = 10;
            for (int i = 0; i < ends.size(); i++) {
                Vec3 to = ends.get(i).add(0.0, redden ? 1.0 : 0.1, 0.0);
                Vec3 span = to.subtract(from);
                Vec3 side = new Vec3(-span.z, 0.0, span.x);
                side = side.lengthSqr() < 1.0E-6 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
                // はじめは大きくたわみ、張りつめるほど震えが小さく速くなる
                double slack = (1.0 - p) * Math.min(2.0, span.length() * 0.12);
                double shake = 0.05 + 0.1 * p;
                Vec3[] thread = new Vec3[steps + 1];
                for (int k = 0; k <= steps; k++) {
                    float q = k / (float) steps;
                    double hang = -Math.sin(q * Math.PI) * slack;
                    double tremble = Math.sin(q * Math.PI) * Math.sin(t * (1.0 + 2.0 * p) + i) * shake;
                    thread[k] = from.lerp(to, q).add(side.scale(tremble)).add(0.0, hang, 0.0);
                }
                draw.polyline(vc, thread, 0.16F + 0.08F * p, color, a);
            }
        }

        @Override
        protected boolean alive(ClientLevel level) {
            return level.getEntity(source) != null;
        }
    }

    /** 人についた印（ひとりの印）：足もとの墨の輪と、満ちていく紅の弧、頭の上の∅。人について動く。 */
    static final class Mark extends FxWorld.Visual {
        private final int entityId;
        private final float radius;

        Mark(int entityId, float radius, int life) {
            super(life);
            this.entityId = entityId;
            this.radius = radius;
        }

        @Override
        public void render(FxDraw draw, ClientLevel level) {
            Entity entity = level.getEntity(entityId);
            if (entity == null) {
                return;
            }
            float partial = draw.partialTick();
            float t = age + partial;
            float p = progress(partial);
            float a = fade(partial, 4, 2);
            Vec3 feet = entity.getPosition(partial).add(0.0, 0.08, 0.0);
            // 足もと：うすく塗った輪の中と、ふちの墨の輪
            draw.ground(draw.translucent(SOLID), feet, radius * 0.7F, 0.0F, INK, 0.16F * a);
            draw.ground(draw.translucent(FxTextures.RING), feet, radius * 1.04F, t * 0.02F, INK, 0.9F * a);
            // 満ちていく紅の弧（満ちたら弾ける）
            float end = 360.0F * p;
            if (end > 2.0F) {
                draw.arc(draw.translucent(FxTextures.BEAM), feet.add(0.0, 0.02, 0.0), radius, 0.35F, 0.0F, 0.0F, 0.0F, end, Mth.clamp((int) (end / 8.0F), 2, 45),
                        CUT, 0.9F * a, 0.9F * a);
            }
            // 頭の上の∅（打つ前は速く脈打つ）
            float pulse = 0.85F + 0.15F * Mth.sin(t * (0.3F + 0.9F * p));
            Vec3 head = entity.getPosition(partial).add(0.0, entity.getBbHeight() + 0.9, 0.0);
            draw.billboard(draw.translucent(FxTextures.ZERO_SIGN), head, 0.9F * pulse, 0.0F, p > 0.7F ? CUT : INK, 0.95F * a);
        }

        @Override
        protected boolean alive(ClientLevel level) {
            return level.getEntity(entityId) != null;
        }
    }

    /** 零の格子：打たれた色の升ごとに、床から墨の柱が立ち、沈んで消える。 */
    static final class Pillars extends FxWorld.Visual {
        private final Vec3 center;
        private final float radius;
        private final float cell;
        private final int parity;

        Pillars(Vec3 center, float radius, float cell, int parity, int life) {
            super(life);
            this.center = center.add(0.0, 0.05, 0.0);
            this.radius = radius;
            this.cell = cell;
            this.parity = parity;
        }

        @Override
        public void render(FxDraw draw, ClientLevel level) {
            float p = progress(draw.partialTick());
            float height = 2.2F * Mth.sin(Mth.clamp(p * 1.6F, 0.0F, 1.0F) * Mth.PI * 0.5F) * (1.0F - p * 0.7F);
            float a = (1.0F - p) * 0.75F;
            VertexConsumer wall = draw.translucent(FxTextures.WALL);
            VertexConsumer floor = draw.translucent(SOLID);
            int n = (int) Math.ceil(radius / cell) + 1;
            float limit = radius / cell;
            float half = cell / 2.0F - 0.2F;
            for (int i = -n; i <= n; i++) {
                for (int j = -n; j <= n; j++) {
                    if (Math.floorMod(i + j, 2) != parity || i * i + j * j > limit * limit) {
                        continue;
                    }
                    double cx = center.x + i * cell;
                    double cz = center.z + j * cell;
                    double y = center.y;
                    Vec3 c00 = new Vec3(cx - half, y, cz - half);
                    Vec3 c10 = new Vec3(cx + half, y, cz - half);
                    Vec3 c11 = new Vec3(cx + half, y, cz + half);
                    Vec3 c01 = new Vec3(cx - half, y, cz + half);
                    draw.quad(floor, c00, c01, c11, c10, 0.0F, 0.0F, 1.0F, 1.0F, INK, a * 0.55F);
                    if (height > 0.05F) {
                        Vec3 up = new Vec3(0.0, height, 0.0);
                        draw.quad(wall, c00, c00.add(up), c10.add(up), c10, 0.0F, 1.0F, 1.0F, 0.0F, INK, a);
                        draw.quad(wall, c10, c10.add(up), c11.add(up), c11, 0.0F, 1.0F, 1.0F, 0.0F, INK, a);
                        draw.quad(wall, c11, c11.add(up), c01.add(up), c01, 0.0F, 1.0F, 1.0F, 0.0F, INK, a);
                        draw.quad(wall, c01, c01.add(up), c00.add(up), c00, 0.0F, 1.0F, 1.0F, 0.0F, INK, a);
                    }
                }
            }
        }
    }

    /** 体に巻きつく糸（ほどけの環の溜め）：NULL のまわりを、何本もの糸がらせんに巻いて締まっていく。 */
    static final class Coil extends FxWorld.Visual {
        private final int source;
        private final Vec3 fallback;
        private final float radius;

        Coil(int source, Vec3 fallback, float radius, int life) {
            super(life);
            this.source = source;
            this.fallback = fallback;
            this.radius = Math.max(2.0F, Math.min(6.0F, radius * 0.4F));
        }

        @Override
        public void render(FxDraw draw, ClientLevel level) {
            float partial = draw.partialTick();
            float t = age + partial;
            float p = progress(partial);
            float a = fade(partial, 6, 2) * 0.85F;
            Entity body = level.getEntity(source);
            Vec3 base = body == null ? fallback : body.getPosition(partial);
            float height = body == null ? 5.0F : body.getBbHeight();
            float r = radius * (1.0F - 0.55F * p);
            VertexConsumer vc = draw.translucent(FxTextures.THREAD);
            int steps = 24;
            for (int k = 0; k < 3; k++) {
                Vec3[] points = new Vec3[steps + 1];
                for (int i = 0; i <= steps; i++) {
                    float q = i / (float) steps;
                    double ang = q * Math.PI * 4.0 + t * 0.25 + k * Math.PI * 2.0 / 3.0;
                    points[i] = base.add(Math.cos(ang) * r, q * height * 0.9, Math.sin(ang) * r);
                }
                draw.polyline(vc, points, 0.2F, k == 0 && p > 0.6F ? CUT : INK, a);
            }
        }
    }

    /** 浮かぶ∅（NULL の胸の前。段が上がった・零化の障壁・糸の雨）。NULL について動く。 */
    /**
     * 12月10日：零の刻の金の結び目（{@code life} tick、同じ大きさで立ち、ゆっくり脈打つ）。白い床の上でも、遠くから見えるように、
     * 金の低い壁と、床の金の輪。
     */
    static final class Knot extends FxWorld.Visual {
        private final Vec3 center;
        private final float radius;

        Knot(Vec3 center, float radius, int life) {
            super(life);
            this.center = center.add(0.0, 0.05, 0.0);
            this.radius = radius;
        }

        @Override
        public void render(FxDraw draw, ClientLevel level) {
            float partial = draw.partialTick();
            float t = age + partial;
            float pulse = 0.75F + 0.25F * Mth.sin(t * 0.35F);
            float a = fade(partial, 4, 6);
            int segments = Mth.clamp((int) (radius * 6.0F), 24, 64);
            draw.ringWall(draw.translucent(FxTextures.WALL), center, radius, 2.4F, segments, t * 0.01F, Math.max(1.0F, radius), GOLD,
                    0.6F * a * pulse, 0.0F);
            draw.ground(draw.translucent(FxTextures.RING), center.add(0.0, 0.02, 0.0), radius * 1.03F, t * 0.02F, GOLD, 0.85F * a);
        }
    }

    static final class Sign extends FxWorld.Visual {
        private final int source;
        private final float size;
        private final int color;

        Sign(int source, float size, int life, int color) {
            super(life);
            this.source = source;
            this.size = size;
            this.color = color;
        }

        @Override
        public void render(FxDraw draw, ClientLevel level) {
            Entity body = level.getEntity(source);
            if (body == null) {
                return;
            }
            float partial = draw.partialTick();
            float t = age + partial;
            float grow = Mth.clamp(t / 6.0F, 0.0F, 1.0F);
            float a = fade(partial, 0, Math.max(6, life / 2));
            Vec3 front = body.getPosition(partial).add(dirOf(body.getYRot()).scale(body.getBbWidth() * 0.7))
                    .add(0.0, body.getBbHeight() * 0.62, 0.0);
            draw.billboard(draw.translucent(FxTextures.ZERO_SIGN), front, size * (0.5F + 0.5F * grow), 0.0F, color, 0.9F * a);
        }

        @Override
        protected boolean alive(ClientLevel level) {
            return level.getEntity(source) != null;
        }
    }
}
