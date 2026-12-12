package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.client.fx.Fx;
import jp.amemaru.lostconnection.client.fx.FxTextures;
import jp.amemaru.lostconnection.client.fx.FxWorld;
import jp.amemaru.lostconnection.client.fx.FxWorld.Anchor;
import jp.amemaru.lostconnection.core.registry.ModParticles;
import jp.amemaru.lostconnection.network.s2c.GearFxS2C;
import jp.amemaru.lostconnection.network.s2c.SkillFxS2C;
import jp.amemaru.lostconnection.network.s2c.SyncUniqueSkillsS2C;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * ユニーク武器の固有スキルと、装備の特殊効果の演出（11月28日のご指示「ユニーク武器や装備には特殊効果や特殊スキルをつけましょう」
 * 【補完】。クライアント専用）。
 *
 * <ul>
 *   <li>固有スキル：使った瞬間、武器が目を覚ます合図（足もとに武器の色の星の陣・手もとの光・星の輪）のあと、武器ごとの演出
 *       （大地の角・千年樹の根と花・水門の水柱・聖歌の波・翠の誓環・雪灯の拳・鏡の写し身・湖の波紋・近衛の氷槍（11月29日）・
 *       記憶の灯（11月30日）・炉心の火走り・結びの双打・全頁照合・同心の環・七星結び（12月1日）・見送りの風（12月6日）・
 *       花吹雪（12月7日））。</li>
 *   <li>特殊効果（{@link GearFxS2C}）：追加ダメージの衝撃の輪・二重の当たりの写しの刃・吸収の光の流れ・処刑の環・
 *       認証の盾と足もとの環。</li>
 * </ul>
 * <p>{@link SkillFx} は、職業のスキル（{@link JobFx}）で描かなかった演出をここに回す。演出の名前はどれも {@code unique_} で始まる。</p>
 */
public final class UniqueSkillFx {
    /** 認証（第七の門鍵）の足もとの環の印。 */
    private static final int TAG_WARD = 41;
    private static final int TAG_MARKER = SkillFx.TAG_MARKER;
    private static final int WHITE = 0xFFFFFF;
    private static final int VIOLET = 0xC8A0FF;
    private static final int BLOSSOM = 0xFFC2DC;
    private static final int BARK = 0x7A5A36;
    private static final int HEARTH = 0xFFB070;
    private static final int FROST = 0xCFEFFF;
    private static final int[] PRISM = {0xC8D8FF, 0xFFC8E8, 0xFFFFFF};
    /** 記憶の灯の、あたたかい白（11月30日：忘れじの鈴杖）。 */
    private static final int MEMORY = 0xFFF0C8;
    /** オーロラの緑（忘れじの鈴杖の帯）。 */
    private static final int AURORA_GREEN = 0x5ED8B2;
    /** 溶けた鉄の白い芯（12月1日：炉心の双刃）。 */
    private static final int MOLTEN = 0xFFE6B0;
    /** 煤の灰色（炉心の火走りの煙）。 */
    private static final int SOOT = 0x5A524A;
    /** ふいごの炉の青白い火（12月1日：双炉の拳甲。もう片方の金床の炉の火は、武器の色の赤）。 */
    private static final int BELLOWS_BLUE = 0x9ADFFF;
    /** 光の札の白（12月1日：索環の大魔導書。札の色は武器の色の青と、この白）。 */
    private static final int PAGE_WHITE = 0xE6F4FF;
    /** 同期の白（12月1日：同心の大剣。輪の色は武器の色の蒼と、この白）。 */
    private static final int SYNC_WHITE = 0xE6FFFB;
    /** 同心の環の、輪が脈を打つ間（tick。陣の効く間の1秒と同じ）。 */
    private static final int CONCENTRIC_BEAT = 20;
    /** 星の金（12月1日：星結びの弓。矢と星の光は武器の色の白。星はこの金）。 */
    private static final int STAR_GOLD = 0xFFE9A0;
    /** 結び直しの青緑（星結びの弓の、星と星を結ぶ糸。装備の特殊効果「結び手の刃」の光と同じ色）。 */
    private static final int RETIE_TEAL = 0x5FE8D0;
    /** 七星結びの矢が、次の敵へ跳ぶ間（tick。跳ね矢と同じ）。 */
    private static final int STAR_TIE_STEP = 2;
    /** 七星結びの、最後の星がともってから、糸と星が消えるまで（tick）。 */
    private static final int STAR_TIE_HOLD = 24;
    /** 追い風の淡い青緑（12月6日：風見の鈴杖。上昇気流と追い風の粒。武器の風の輪と同じ色）。 */
    private static final int WIND_TEAL = 0xA2E0EA;
    /** 見送りの風の、風の筋がらせんにのぼる間（tick）。 */
    private static final int WEATHERVANE_SWIRL = 18;
    /** 花びらのクリーム色（12月7日：返り花の双刃。花びらの色は武器の色の桃色と、この色と、薔薇の紅）。 */
    private static final int PETAL_CREAM = 0xFBF4E2;
    /** 薔薇の紅（花吹雪の花びら）。 */
    private static final int ROSE_RED = 0xD45A8C;
    /** 花吹雪の、斬る四度の間（tick。固有スキルの当たりの間と同じ）。 */
    private static final int REBLOOM_STEP = 3;
    /** 誓いの文の金（12月7日：誓痕の拳。手の甲の碑の文字と、誓いの糸。武器の色〈光輪のあたたかい白〉と合わせる）。 */
    private static final int OATH_GOLD = 0xE6BE58;
    /** 誓痕の構えの輪が、金の拳圧を外へ打つ間（tick。陣が敵を打つ1秒ごと）。 */
    private static final int OATH_SCAR_BEAT = 20;
    /** 循環路の光の糸の水色（12月7日：八路の大魔導書。灯る八つの路と、守り霊の光。武器の色〈青紫〉と合わせる）。 */
    private static final int PATH_AQUA = 0x8CF2FF;
    /** 八路の灯しの、路がひとつずつ灯る間（tick。固有スキルの当たりの間と同じ）。 */
    private static final int EIGHT_PATH_STEP = 2;
    /** 灯った路の盤が、光を外へ走らせる間（tick。陣が敵を打ち、仲間の悪い状態をほどく2秒ごと）。 */
    private static final int EIGHT_PATH_BEAT = 40;
    /**
     * 虹の十二の色（12月8日：虹環の誓剣。リンク・コアの十二の環が、再起動のあとに放つ虹色。武器の模様の十二の環と同じ順：赤から
     * 時計まわりに、橙・山吹・黄・若草・緑・青緑・空・青・藍・菫・桃）。
     */
    private static final int[] RAINBOW = {0xFF6B6B, 0xFF9A5A, 0xFFC45A, 0xFFE66B, 0xC8F06B, 0x7EE68A, 0x5FE0C8, 0x6BD4FF, 0x7FA8FF,
            0xA08CFF, 0xD08CFF, 0xFF8CD0};
    /** 十二環の誓いの、環がひとつずつ灯る間（tick）。 */
    private static final int RAINBOW_STEP = 2;
    /** 灯った環が、外へ脈を打つ間（tick。陣が敵を打って引きつけ、仲間を守る 0.8 秒ごと）。 */
    private static final int RAINBOW_PULSE = 16;

    private UniqueSkillFx() {
    }

    public static void reset() {
        ClientUniqueSkills.reset();
    }

    /** 演出の色（固有スキルの武器の色。わからなければ金）。 */
    private static int color(SkillFxS2C message) {
        SyncUniqueSkillsS2C.Entry entry = ClientUniqueSkills.entry(message.skillIndex());
        return entry == null ? 0xFFE08A : entry.color();
    }

    // ---------------------------------------------------------------- 放ったとき

    /** 放ったとき。固有スキルの演出なら描いて true。 */
    static boolean release(ClientLevel level, String fx, SkillFxS2C message, @Nullable Entity caster) {
        if (!fx.startsWith("unique_")) {
            return false;
        }
        int id = message.casterId();
        int color = color(message);
        Vec3 from = message.from();
        Vec3 to = message.to();
        float radius = message.radius();
        int ticks = message.ticks();
        int[] targets = message.targets();
        RandomSource random = level.random;
        awaken(level, id, caster, color);
        switch (fx) {
            case "unique_earth_horn" -> {
                // 大地の角が、刃の先から一直線に地面を突き破って立ち上がる
                FxWorld.add(new FxWorld.GroundCut(from, to, Math.max(1.2F, radius), color, 34, 8));
                long seed = random.nextLong();
                Vec3 dir = to.subtract(from);
                int count = Math.max(3, (int) (dir.length() / 1.3));
                for (int i = 1; i <= count; i++) {
                    Vec3 spot = from.add(dir.scale(i / (double) count));
                    long s = seed + i;
                    FxWorld.later(i, () -> {
                        FxWorld.add(new FxWorld.Spikes(spot, 0.7F, 5, 2.3F, color, 26, s));
                        SkillFx.debris(level, spot, 10);
                        Fx.fountain(level, ModParticles.SPARK.get(), spot, 6, color, 0.09F, 12, 0.5, 0.3);
                    });
                }
                FxWorld.later(count + 1, () -> {
                    FxWorld.add(new FxWorld.Shockwave(to, 0.5F, 3.5F, 16, color, 1.4F, 0.9F));
                    FxWorld.add(new FxWorld.Flare(Anchor.at(to.add(0.0, 1.0, 0.0)), 4.0F, color, 10, FxTextures.GLOW, 0.0F, 2));
                });
                SkillFx.hitSparks(level, targets, color, 12);
                FxWorld.shake(from, 10, 1.1F);
            }
            case "unique_millennium" -> {
                // 種の光が、杖の先から狙った地へ飛ぶ（着くと、根と花が開く）
                int delay = Math.max(4, ticks);
                FxWorld.add(new FxWorld.Sigil(Anchor.at(to), Math.max(1.0F, radius), FxTextures.SIGIL_ARCANE, color, delay + 8, 0.04F, 4,
                        0.75F)).tag(id, TAG_MARKER);
                FxWorld.add(new FxWorld.Beam(Anchor.at(from), Anchor.at(to.add(0.0, 0.3, 0.0)), 0.25F, FxTextures.BEAM, color, delay, 1.0F,
                        0.4F));
                Fx.line(level, ModParticles.PETAL.get(), from, to, 14, BLOSSOM, 0.16F, 22, 0.06);
            }
            case "unique_tide_chime" -> {
                // 弓の握りの水門が開き、水の輪が広がる（矢は水をまとって飛ぶ）
                Vec3 bow = from.add(to.subtract(from).normalize().scale(0.9));
                Fx.ring(level, ModParticles.BUBBLE.get(), bow, 0.7, 14, color, 0.2F, 14, 0.09, 0.0);
                FxWorld.add(new FxWorld.Flare(Anchor.at(bow), 2.2F, color, 7, FxTextures.GLOW, 0.0F, 1));
                FxWorld.add(new FxWorld.Beam(Anchor.at(bow), Anchor.at(bow.add(to.subtract(from).normalize().scale(6.0))), 0.3F,
                        FxTextures.BEAM, color, 6, 1.0F, 0.8F));
            }
            case "unique_hymn_bell" -> {
                // 大鈴の音が、金と紫の波になって三度広がる。音符と羽が舞い、仲間の上に光が降りる
                for (int k = 0; k < 3; k++) {
                    int ring = k;
                    FxWorld.later(1 + k * 5, () -> FxWorld.add(new FxWorld.Shockwave(from, 0.5F, Math.max(2.0F, radius), 18,
                            ring % 2 == 0 ? color : VIOLET, 1.6F, 0.8F)));
                }
                FxWorld.add(new FxWorld.Sigil(Anchor.at(from), Math.max(1.5F, radius * 0.6F), FxTextures.SIGIL_STAR, color, 30, 0.03F, 6,
                        0.8F));
                for (int i = 0; i < 14; i++) {
                    double a = random.nextDouble() * Math.PI * 2.0;
                    double r = random.nextDouble() * Math.max(1.0, radius * 0.8);
                    jp.amemaru.lostconnection.client.fx.FxBudget.add(level, ParticleTypes.NOTE, from.x + Math.cos(a) * r, from.y + 1.6 + random.nextDouble(), from.z + Math.sin(a) * r,
                            random.nextInt(24) / 24.0, 0.0, 0.0);
                }
                Fx.fountain(level, ModParticles.FEATHER.get(), from, 16, 0xEEE2FF, 0.25F, 40, 0.25, 0.6);
                for (int target : targets) {
                    FxWorld.add(new FxWorld.Flare(Anchor.center(target, new Vec3(0.0, 0.6, 0.0)), 1.6F, color, 14, FxTextures.STAR, 0.3F, 3));
                    Entity ally = level.getEntity(target);
                    if (ally != null) {
                        Fx.converge(level, ModParticles.GLOW.get(), ally.position().add(0.0, ally.getBbHeight() * 0.5, 0.0), 1.2, 8, color, 0.2F,
                                12);
                    }
                }
            }
            case "unique_jade_oath" -> {
                // 翠の誓環：足もとに誓いの陣と光の壁。中の仲間の上に盾の印
                int life = ticks > 0 ? ticks : 120;
                FxWorld.add(new FxWorld.Rim(from, Math.max(1.5F, radius), 1.2F, color, life, 0.6F));
                FxWorld.add(new FxWorld.Sigil(Anchor.at(from), Math.max(1.5F, radius), FxTextures.SIGIL_OATH, color, life, 0.02F, 8, 0.55F));
                FxWorld.add(new FxWorld.Emitter(Anchor.at(from), life, p -> {
                    if (level.random.nextInt(3) == 0) {
                        Fx.ring(level, ModParticles.SHARD.get(), p.add(0.0, 0.3, 0.0), Math.max(1.5, radius) * 0.95, 2, color, 0.2F, 20, 0.0,
                                0.05);
                    }
                }));
                for (int target : targets) {
                    Entity ally = level.getEntity(target);
                    float height = ally == null ? 1.8F : ally.getBbHeight();
                    FxWorld.add(new FxWorld.Flare(Anchor.entity(target, new Vec3(0.0, height + 0.6, 0.0)), 1.1F, color, 24, FxTextures.SHIELD,
                            0.0F, 3));
                }
                FxWorld.shake(from, 5, 0.5F);
            }
            case "unique_snowlight" -> {
                // 雪灯の拳：暖炉の火の色と雪の白の拳の光が、前へ何度も走る。最後に氷の棘
                Vec3 dir = to.subtract(from);
                double length = Math.max(1.0, dir.length());
                Vec3 look = dir.scale(1.0 / length);
                Vec3 side = new Vec3(-look.z, 0.0, look.x);
                for (int k = 0; k < 6; k++) {
                    int hit = k;
                    FxWorld.later(1 + k * 3, () -> {
                        double reach = 1.2 + level.random.nextDouble() * length * 0.7;
                        double off = (level.random.nextDouble() - 0.5) * 1.6;
                        Vec3 p = from.add(look.scale(reach)).add(side.scale(off)).add(0.0, 1.0 + level.random.nextDouble() * 0.4, 0.0);
                        FxWorld.add(new FxWorld.Flare(Anchor.at(p), 1.5F, hit % 2 == 0 ? HEARTH : WHITE, 5, FxTextures.STAR, 0.6F, 1));
                        Fx.burst(level, ModParticles.SNOW.get(), p, 8, WHITE, 0.14F, 16, 0.35);
                    });
                }
                long seed = random.nextLong();
                FxWorld.later(19, () -> {
                    FxWorld.add(new FxWorld.Shockwave(to, 0.3F, Math.max(1.5F, radius * 0.8F), 12, FROST, 0.8F, 0.8F));
                    FxWorld.add(new FxWorld.Spikes(to, 0.8F, 6, 1.4F, FROST, 30, seed));
                    Fx.burst(level, ModParticles.SNOW.get(), to.add(0.0, 0.8, 0.0), 24, WHITE, 0.16F, 24, 0.5);
                });
                SkillFx.hitSparks(level, targets, HEARTH, 10);
            }
            case "unique_mirror_moon" -> {
                // 鏡月の写し身：元いた所に鏡の残像が割れて散り、相手のまわりを三色の刃が三度走る
                FxWorld.add(new FxWorld.Flare(Anchor.at(from.add(0.0, 1.0, 0.0)), 2.2F, color, 10, FxTextures.GLOW, 0.0F, 1));
                Fx.burst(level, ModParticles.SHARD.get(), from.add(0.0, 1.0, 0.0), 18, color, 0.14F, 16, 0.45);
                for (int target : targets) {
                    for (int k = 0; k < 3; k++) {
                        int cut = k;
                        FxWorld.later(1 + k * 4, () -> {
                            float yaw = level.random.nextFloat() * 360.0F;
                            float tilt = (cut - 1) * 40.0F;
                            FxWorld.add(new FxWorld.Slash(Anchor.center(target, Vec3.ZERO), yaw, tilt, 1.3F, 0.5F, -80.0F, 80.0F, 8, 3,
                                    PRISM[cut % PRISM.length]));
                            Entity enemy = level.getEntity(target);
                            if (enemy != null) {
                                Fx.burst(level, ModParticles.SHARD.get(), enemy.position().add(0.0, enemy.getBbHeight() * 0.55, 0.0), 8,
                                        PRISM[cut % PRISM.length], 0.12F, 12, 0.5);
                            }
                        });
                    }
                }
            }
            case "unique_still_lake" -> {
                // 静湖の真珠：狙った地の上に真珠の光が灯り、湖面の陣が広がる（落ちると波紋）
                int delay = Math.max(4, ticks);
                FxWorld.add(new FxWorld.Sigil(Anchor.at(to), Math.max(1.0F, radius), FxTextures.SIGIL_FROST, color, delay + 6, 0.02F, 4, 0.7F))
                        .tag(id, TAG_MARKER);
                FxWorld.add(new FxWorld.Flare(Anchor.at(to.add(0.0, 3.0, 0.0)), 1.8F, 0xF4F8FF, delay, FxTextures.GLOW, 0.0F, delay));
                Fx.line(level, ModParticles.GLOW.get(), from, to.add(0.0, 3.0, 0.0), 10, color, 0.14F, 14, 0.02);
            }
            case "unique_index_rain" -> {
                // 索環の大魔導書（12月1日）：本の上で管理機の目が開き、千の頁が光の札になって舞い上がる。狙った地に索引の陣が灯る
                // （着くと、札が四度ふりそそぐ）
                int delay = Math.max(4, ticks);
                FxWorld.add(new FxWorld.Sigil(Anchor.at(to), Math.max(1.0F, radius), FxTextures.SIGIL_ARCANE, color, delay + 18, 0.03F, 4,
                        0.7F)).tag(id, TAG_MARKER);
                Vec3 book = from.add(0.0, 0.4, 0.0);
                FxWorld.add(new FxWorld.Flare(Anchor.at(book.add(0.0, 1.2, 0.0)), 2.0F, color, 10, FxTextures.STAR, 0.4F, 2));
                Fx.fountain(level, ModParticles.GLOW.get(), book, 24, PAGE_WHITE, 0.16F, 26, 0.35, 0.9);
                Fx.line(level, ModParticles.GLOW.get(), book.add(0.0, 2.0, 0.0), to.add(0.0, 6.0, 0.0), 14, color, 0.14F, 18, 0.04);
            }
            case "unique_silver_crown" -> {
                // 銀冠の王弓（11月29日）：弓の前に霜の紋章が光り、氷槍が一直線に走る。少し遅れて（2つ目の当たりと同じ 0.6 秒）、
                // 線にそって、足もとから氷槍の列が近い順に突き上がる
                Vec3 dir = to.subtract(from);
                double length = Math.max(1.0, dir.length());
                Vec3 look = dir.scale(1.0 / length);
                Vec3 bow = from.add(look.scale(0.9));
                FxWorld.add(new FxWorld.Flare(Anchor.at(bow), 2.4F, color, 8, FxTextures.STAR, 0.4F, 1));
                Fx.ring(level, ModParticles.SNOW.get(), bow, 0.8, 16, WHITE, 0.18F, 14, 0.08, 0.0);
                FxWorld.add(new FxWorld.Beam(Anchor.at(bow), Anchor.at(to), 0.35F, FxTextures.BEAM, FROST, 8, 1.0F, 0.9F));
                Fx.line(level, ModParticles.SNOW.get(), bow, to, (int) Math.min(40.0, length * 2.0), WHITE, 0.14F, 18, 0.05);
                long seed = random.nextLong();
                int count = Math.max(3, (int) (length / 2.0));
                for (int i = 1; i <= count; i++) {
                    Vec3 spot = groundBelow(level, from.add(dir.scale(i / (double) count)));
                    if (spot == null) {
                        continue;   // 下に地面がない所（崖の向こう・空の上）には出さない
                    }
                    long s = seed + i;
                    int tint = i % 2 == 0 ? FROST : color;
                    FxWorld.later(10 + i, () -> {
                        FxWorld.add(new FxWorld.Spikes(spot, 0.6F, 4, 2.0F, tint, 24, s));
                        Fx.burst(level, ModParticles.SNOW.get(), spot.add(0.0, 0.6, 0.0), 8, WHITE, 0.12F, 14, 0.35);
                    });
                }
                SkillFx.hitSparks(level, targets, FROST, 10);
                FxWorld.shake(from, 6, 0.6F);
            }
            case "unique_never_forget" -> {
                // 忘れじの鈴杖（11月30日）：鈴の音が、緑と紫のオーロラの輪になって二度広がり、足もとに灯の陣。
                // 届いた仲間の胸に、記憶の灯（あたたかい白い光）がともり、まわりに記憶の欠片が集まって、上へのぼる
                for (int k = 0; k < 2; k++) {
                    int tint = k == 0 ? AURORA_GREEN : color;
                    FxWorld.later(1 + k * 6, () -> FxWorld.add(new FxWorld.Shockwave(from, 0.5F, Math.max(2.5F, radius), 20, tint, 1.5F,
                            0.8F)));
                }
                FxWorld.add(new FxWorld.Sigil(Anchor.at(from), Math.max(1.5F, radius * 0.5F), FxTextures.SIGIL_STAR, MEMORY, 34, 0.025F, 6,
                        0.75F));
                FxWorld.add(new FxWorld.Flare(Anchor.center(id, new Vec3(0.0, 1.2, 0.0)), 2.2F, MEMORY, 12, FxTextures.GLOW, 0.0F, 2));
                Fx.ring(level, ModParticles.GLOW.get(), from.add(0.0, 0.3, 0.0), Math.max(1.5, radius * 0.4), 18, AURORA_GREEN, 0.2F, 24,
                        0.04, 0.05);
                for (int target : targets) {
                    FxWorld.add(new FxWorld.Flare(Anchor.center(target, new Vec3(0.0, 0.5, 0.0)), 1.4F, MEMORY, 30, FxTextures.GLOW, 0.0F,
                            6));
                    Entity ally = level.getEntity(target);
                    if (ally != null) {
                        Vec3 chest = ally.position().add(0.0, ally.getBbHeight() * 0.6, 0.0);
                        Fx.converge(level, ModParticles.GLOW.get(), chest, 1.4, 10, MEMORY, 0.18F, 14);
                        Fx.fountain(level, ModParticles.STAR.get(), chest, 6, color, 0.16F, 30, 0.2, 0.35);
                    }
                }
            }
            case "unique_core_fire" -> {
                // 炉心の双刃（12月1日）：手もとで双刃が交差して炉の色に光り（X の二つの斬撃）、刃の炉心から溶けた鉄が線路のように
                // 一直線に地を走る（赤橙の帯と白い芯）。線の上の敵に火花。少し遅れて（2つ目の当たりと同じ 0.7 秒）、線にそって
                // 近い順に火の粉が噴き上がり、煤の煙が残る
                Vec3 dir = to.subtract(from);
                double length = Math.max(1.0, dir.length());
                float yaw = SkillFx.yawOf(dir);
                for (int k = 0; k < 2; k++) {
                    float tilt = k == 0 ? 40.0F : -40.0F;
                    FxWorld.add(new FxWorld.Slash(Anchor.entity(id, new Vec3(0.0, 1.1, 0.0)), yaw, tilt, 1.5F, 0.5F, -70.0F, 70.0F, 9,
                            3, k == 0 ? color : MOLTEN));
                }
                FxWorld.add(new FxWorld.Flare(Anchor.entity(id, new Vec3(0.0, 1.0, 0.0)), 2.0F, MOLTEN, 8, FxTextures.GLOW, 0.0F, 1));
                Vec3 start = from.add(dir.scale(Math.min(1.0, 0.8 / length)));
                FxWorld.add(new FxWorld.GroundCut(start, to, Math.max(1.0F, radius * 0.8F), color, 40, 8));
                FxWorld.add(new FxWorld.GroundCut(start, to, Math.max(0.4F, radius * 0.25F), MOLTEN, 30, 7));
                Fx.line(level, ModParticles.SPARK.get(), start.add(0.0, 0.2, 0.0), to.add(0.0, 0.2, 0.0), (int) Math.min(40.0, length * 3.0),
                        color, 0.1F, 16, 0.12);
                SkillFx.hitSparks(level, targets, color, 12);
                int count = Math.max(3, (int) (length / 1.6));
                for (int i = 1; i <= count; i++) {
                    Vec3 spot = groundBelow(level, from.add(dir.scale(i / (double) count)));
                    if (spot == null) {
                        continue;   // 下に地面がない所には出さない
                    }
                    int tint = i % 2 == 0 ? MOLTEN : color;
                    FxWorld.later(12 + i, () -> {
                        FxWorld.add(new FxWorld.Pillar(Anchor.at(spot), 0.45F, 1.8F, tint, 12));
                        Fx.fountain(level, ModParticles.SPARK.get(), spot.add(0.0, 0.2, 0.0), 8, tint, 0.1F, 16, 0.45, 0.35);
                        Fx.fountain(level, ModParticles.SMOKE.get(), spot.add(0.0, 0.4, 0.0), 3, SOOT, 0.3F, 30, 0.08, 0.05);
                    });
                }
                FxWorld.shake(from, 6, 0.7F);
            }
            case "unique_twin_forge" -> {
                // 双炉の拳甲（12月1日）：前へ踏みこむ道に、青と赤の二本の火の筋。打った所で、左右の拳の光（青白いふいごの炉と
                // 赤い金床の炉）が同時に開き、衝撃の輪と火花。少し遅れて（2つ目の当たりと同じ 0.6 秒）、拳の跡から青と赤の
                // 二本の火の柱が噴き上がり、煤の煙が残る
                Vec3 dir = to.subtract(from);
                double length = Math.max(1.0, dir.length());
                Vec3 look = dir.scale(1.0 / length);
                Vec3 side = new Vec3(-look.z, 0.0, look.x);
                Vec3 hit = to;
                if (targets.length > 0) {
                    Entity target = level.getEntity(targets[0]);
                    if (target != null) {
                        hit = target.position();
                    }
                }
                Vec3 at = hit;
                FxWorld.add(new FxWorld.GroundCut(from.add(side.scale(0.35)), at.add(side.scale(0.35)), 0.5F, BELLOWS_BLUE, 24, 6));
                FxWorld.add(new FxWorld.GroundCut(from.subtract(side.scale(0.35)), at.subtract(side.scale(0.35)), 0.5F, color, 24, 6));
                FxWorld.later(3, () -> {
                    Vec3 chest = at.add(0.0, 1.1, 0.0);
                    FxWorld.add(new FxWorld.Flare(Anchor.at(chest.add(side.scale(0.45))), 2.2F, BELLOWS_BLUE, 7, FxTextures.STAR, 0.5F, 1));
                    FxWorld.add(new FxWorld.Flare(Anchor.at(chest.subtract(side.scale(0.45))), 2.2F, color, 7, FxTextures.STAR, 0.5F, 1));
                    FxWorld.add(new FxWorld.Shockwave(at, 0.3F, 2.6F, 12, color, 0.9F, 0.85F));
                    Fx.burst(level, ModParticles.SPARK.get(), chest, 18, MOLTEN, 0.1F, 14, 0.55);
                });
                SkillFx.hitSparks(level, targets, color, 12);
                FxWorld.later(12, () -> {
                    for (int k = 0; k < 2; k++) {
                        int tint = k == 0 ? BELLOWS_BLUE : color;
                        Vec3 spot = at.add(side.scale(k == 0 ? 0.6 : -0.6));
                        FxWorld.add(new FxWorld.Pillar(Anchor.at(spot), 0.55F, 2.6F, tint, 14));
                        Fx.fountain(level, ModParticles.SPARK.get(), spot.add(0.0, 0.2, 0.0), 10, tint, 0.1F, 18, 0.45, 0.4);
                        Fx.fountain(level, ModParticles.SMOKE.get(), spot.add(0.0, 0.5, 0.0), 3, SOOT, 0.3F, 30, 0.08, 0.05);
                    }
                    FxWorld.shake(at, 7, 0.8F);
                });
            }
            case "unique_concentric" -> {
                // 同心の大剣（12月1日）：大剣を地に突き立てると、鍔の三つの輪が、大きさの違う三つの蒼い輪になって足もとから
                // 広がる（内から外へ、少しずつ遅れて）。輪が届いた仲間と持ち主のあいだに、細い同期の糸が張られ、仲間（自分も）の
                // 胸に盾の印。そのあと（障壁と同じ 8 秒）、持ち主の足もとに、逆向きに回る三重の輪がついてまわり、陣が敵を打つ
                // 1秒ごとに、外へ脈を打つ
                int life = ticks > 0 ? ticks : 160;
                float wave = Math.max(2.0F, radius);
                float zone = Math.max(2.0F, radius * 0.75F);
                for (int k = 0; k < 3; k++) {
                    int ring = k;
                    FxWorld.later(1 + k * 3, () -> FxWorld.add(new FxWorld.Shockwave(from, 0.4F, wave * (0.6F + 0.2F * ring), 16,
                            ring == 1 ? SYNC_WHITE : color, 1.2F, 0.85F)));
                }
                FxWorld.add(new FxWorld.Flare(Anchor.center(id, new Vec3(0.0, 0.4, 0.0)), 2.6F, SYNC_WHITE, 10, FxTextures.GLOW, 0.0F, 2));
                Fx.burst(level, ModParticles.GLOW.get(), from.add(0.0, 0.3, 0.0), 14, color, 0.18F, 16, 0.4);
                for (int k = 0; k < 3; k++) {
                    FxWorld.add(new FxWorld.Sigil(Anchor.entity(id, new Vec3(0.0, 0.03 + 0.01 * k, 0.0)), zone * (0.45F + 0.275F * k),
                            FxTextures.RING, k == 1 ? SYNC_WHITE : color, life, k % 2 == 0 ? 0.03F : -0.04F, 8, 0.5F));
                }
                int[] beat = {0};
                FxWorld.add(new FxWorld.Emitter(Anchor.entity(id, Vec3.ZERO), life, p -> {
                    if (++beat[0] % CONCENTRIC_BEAT == 0) {
                        FxWorld.add(new FxWorld.Shockwave(p, zone * 0.3F, zone, 10, color, 0.6F, 0.6F));
                        Fx.ring(level, ModParticles.GLOW.get(), p.add(0.0, 0.3, 0.0), zone, 12, color, 0.16F, 12, 0.02, 0.04);
                    }
                }));
                int link = Math.min(life, 40);
                for (int target : targets) {
                    if (target != id) {
                        FxWorld.add(new FxWorld.Beam(Anchor.center(id, new Vec3(0.0, 0.2, 0.0)), Anchor.center(target, new Vec3(0.0, 0.2, 0.0)),
                                0.06F, FxTextures.BEAM, color, link, 1.0F, 0.6F));
                    }
                    FxWorld.add(new FxWorld.Flare(Anchor.center(target, new Vec3(0.0, 0.5, 0.0)), 1.4F, SYNC_WHITE, 20, FxTextures.SHIELD,
                            0.0F, 4));
                }
                FxWorld.shake(from, 6, 0.6F);
            }
            case "unique_star_tie" -> {
                // 星結びの弓（12月1日）：弓の前で白い星が光り、光の矢が敵から敵へ跳ぶ（跳ね矢と同じ 2 tick ずつ。targets は跳んだ順）。
                // 跳んだ先の敵の上に金の星がともり、前の星とのあいだに、青緑の細い光の糸が残る。最後の星がともると、結ばれた星が
                // いっせいに白く強く光って弾け、少しして糸と星が消える
                FxWorld.add(new FxWorld.Flare(Anchor.at(from), 1.8F, color, 8, FxTextures.STAR, 0.6F, 1));
                Fx.burst(level, ModParticles.STAR.get(), from, 10, STAR_GOLD, 0.14F, 14, 0.25);
                int last = Math.max(0, targets.length - 1);
                int hold = 1 + last * STAR_TIE_STEP + STAR_TIE_HOLD;
                Anchor prev = Anchor.at(from);
                for (int i = 0; i < targets.length; i++) {
                    int target = targets[i];
                    int at = 1 + i * STAR_TIE_STEP;
                    Anchor start = prev;
                    Anchor star = Anchor.center(target, new Vec3(0.0, 0.4, 0.0));
                    boolean tie = i > 0;
                    FxWorld.later(at, () -> {
                        FxWorld.add(new FxWorld.Beam(start, star, 0.14F, FxTextures.BEAM, color, 5, 1.0F, 0.6F).extend(2));
                        if (tie) {
                            FxWorld.add(new FxWorld.Beam(start, star, 0.05F, FxTextures.BEAM, RETIE_TEAL, hold - at, 1.0F, 0.4F));
                        }
                        FxWorld.add(new FxWorld.Flare(star, 1.3F, STAR_GOLD, hold - at, FxTextures.STAR, 0.15F, 3));
                        SkillFx.hitSparks(level, new int[]{target}, color, 8);
                    });
                    prev = star;
                }
                FxWorld.later(1 + last * STAR_TIE_STEP + 2, () -> {
                    for (int target : targets) {
                        Entity enemy = level.getEntity(target);
                        if (enemy != null) {
                            Vec3 p = enemy.position().add(0.0, enemy.getBbHeight() * 0.5 + 0.4, 0.0);
                            FxWorld.add(new FxWorld.Flare(Anchor.at(p), 2.6F, 0xFFFFFF, 8, FxTextures.STAR, 0.5F, 1));
                            Fx.burst(level, ModParticles.STAR.get(), p, 8, STAR_GOLD, 0.14F, 16, 0.3);
                        }
                    }
                });
            }
            case "unique_weathervane" -> {
                // 風見の鈴杖（12月6日）：鈴杖を高く掲げると、頭の上で日の玉が光り、足もとから淡い青緑の追い風の輪と、武器の色
                // （光の橋の淡い金）の輪が広がる。持ち主のまわりを、二本の風の筋がらせんにのぼり（上昇気流）、白い羽根が舞う。
                // 届いた仲間（自分も）へ淡い金の風の帯が流れ、仲間の背から前へ追い風の粒が吹きぬけ、胸に受け止める風の光がともる
                FxWorld.add(new FxWorld.Flare(Anchor.center(id, new Vec3(0.0, 1.6, 0.0)), 2.6F, color, 12, FxTextures.STAR, 0.6F, 2));
                for (int k = 0; k < 2; k++) {
                    int tint = k == 0 ? WIND_TEAL : color;
                    FxWorld.later(1 + k * 5, () -> FxWorld.add(new FxWorld.Shockwave(from, 0.5F, Math.max(2.5F, radius), 18, tint, 1.4F,
                            0.8F)));
                }
                int[] swirl = {0};
                FxWorld.add(new FxWorld.Emitter(Anchor.entity(id, Vec3.ZERO), WEATHERVANE_SWIRL, p -> {
                    int t = swirl[0]++;
                    for (int arm = 0; arm < 2; arm++) {
                        double a = t * 0.55 + arm * Math.PI;
                        double r = 1.3 - t * 0.02;
                        Vec3 at = p.add(Math.cos(a) * r, 0.15 + t * 0.11, Math.sin(a) * r);
                        Fx.add(level, Fx.glow(arm == 0 ? WIND_TEAL : color, 0.16F, 14), at,
                                new Vec3(-Math.sin(a) * 0.05, 0.03, Math.cos(a) * 0.05));
                    }
                }));
                Fx.fountain(level, ModParticles.FEATHER.get(), from.add(0.0, 0.3, 0.0), 12, WHITE, 0.22F, 40, 0.3, 0.5);
                for (int target : targets) {
                    if (target != id) {
                        FxWorld.add(new FxWorld.Beam(Anchor.center(id, new Vec3(0.0, 0.6, 0.0)), Anchor.center(target, new Vec3(0.0, 0.2, 0.0)),
                                0.07F, FxTextures.BEAM, color, 12, 1.0F, 0.5F));
                    }
                    FxWorld.add(new FxWorld.Flare(Anchor.center(target, new Vec3(0.0, 0.5, 0.0)), 1.5F, color, 24, FxTextures.GLOW, 0.0F, 4));
                    Entity ally = level.getEntity(target);
                    if (ally != null) {
                        Vec3 look = Vec3.directionFromRotation(0.0F, ally.getYRot());
                        Vec3 back = ally.position().add(0.0, ally.getBbHeight() * 0.55, 0.0).subtract(look.scale(0.9));
                        Fx.scatter(level, ModParticles.GLOW.get(), back, 0.35, 10, WIND_TEAL, 0.14F, 12, 0.6, look.scale(0.3));
                    }
                }
            }
            case "unique_rebloom" -> {
                // 返り花の双刃（12月7日）：双刃を交差させて身をひるがえすと、まわりを花びらの刃が四度めぐり（武器の色の桃色と
                // クリーム色の円い斬撃）、足もとから花びらの輪が広がる。刃の先のつぼみがひらくように、頭の上で桃色の光が咲く。
                // そのあと、花吹雪（陣の間）が持ち主について舞い、紅・桃色・クリーム色の花びらが、らせんに渦を巻く
                FxWorld.add(new FxWorld.Flare(Anchor.center(id, new Vec3(0.0, 1.2, 0.0)), 2.4F, color, 12, FxTextures.STAR, 0.5F, 2));
                for (int k = 0; k < 4; k++) {
                    int cut = k;
                    FxWorld.later(1 + k * REBLOOM_STEP, () -> {
                        float yaw = cut * 90.0F + level.random.nextFloat() * 30.0F;
                        float tilt = (cut % 2 == 0 ? 1 : -1) * (12.0F + cut * 6.0F);
                        FxWorld.add(new FxWorld.Slash(Anchor.entity(id, new Vec3(0.0, 1.0, 0.0)), yaw, tilt, Math.max(2.0F, radius * 0.6F),
                                0.45F, -170.0F, 170.0F, 8, 3, cut % 2 == 0 ? color : PETAL_CREAM));
                        Entity self = level.getEntity(id);
                        if (self != null) {
                            Fx.ring(level, ModParticles.PETAL.get(), self.position().add(0.0, 0.9 + cut * 0.15, 0.0), 1.6 + cut * 0.4, 10,
                                    cut % 2 == 0 ? ROSE_RED : color, 0.18F, 22, 0.12, 0.02);
                        }
                    });
                }
                FxWorld.add(new FxWorld.Shockwave(from, 0.5F, Math.max(2.5F, radius), 16, color, 1.2F, 0.8F));
                SkillFx.hitSparks(level, targets, color, 10);
                for (int target : targets) {
                    Entity enemy = level.getEntity(target);
                    if (enemy != null) {
                        Fx.burst(level, ModParticles.PETAL.get(), enemy.position().add(0.0, enemy.getBbHeight() * 0.6, 0.0), 8, ROSE_RED,
                                0.16F, 20, 0.25);
                    }
                }
                // 花吹雪：陣の間（ticks）、持ち主のまわりを花びらが渦を巻いて舞う
                int life = Math.max(20, ticks);
                float storm = Math.max(2.5F, radius);
                int[] swirl = {0};
                FxWorld.add(new FxWorld.Emitter(Anchor.entity(id, Vec3.ZERO), life, p -> {
                    int t = swirl[0]++;
                    if (t % 2 != 0) {
                        return;
                    }
                    for (int arm = 0; arm < 3; arm++) {
                        double a = t * 0.18 + arm * (Math.PI * 2.0 / 3.0);
                        double r = storm * (0.55 + 0.35 * Math.sin(t * 0.07 + arm));
                        Vec3 at = p.add(Math.cos(a) * r, 0.3 + ((t * 0.05 + arm * 0.6) % 2.2), Math.sin(a) * r);
                        int tint = arm == 0 ? ROSE_RED : (arm == 1 ? color : PETAL_CREAM);
                        Fx.add(level, jp.amemaru.lostconnection.particle.FxParticleOptions.of(ModParticles.PETAL.get(), tint, 0.2F, 26), at,
                                new Vec3(-Math.sin(a) * 0.09, -0.01, Math.cos(a) * 0.09));
                    }
                }));
            }
            case "unique_eight_paths" -> {
                // 八路の大魔導書（12月7日）：魔導書をひらくと、胸の前で武器の色（青紫）の光がはじけ、足もとに八つの路の盤（八路の
                // 魔法陣と、水色の外の環）が広がる。外の環の泉から中の結節へ、八つの路が光の糸の水色で、ひとつずつ灯る（固有スキルの
                // 当たりの間ごと。灯るたびに、外のはしの泉が光り、火花が散る）。八つそろうと、まん中の結節が強く光り、輪が外へ広がる。
                // そのあと（陣の間）、灯った路と盤が持ち主についてまわり、2秒ごとに光が結節から外へ走る（陣が敵を打ち、仲間の悪い状態を
                // ほどく）。持ち主のまわりを、循環路の守り霊の淡い光が、尾を引いてめぐる。盤と路は、持ち主の向きによらず同じ向き
                int life = ticks > 0 ? ticks : 160;
                float outer = Math.max(2.5F, radius * 6.0F / 8.0F);
                float inner = outer * 0.28F;
                FxWorld.add(new FxWorld.Flare(Anchor.center(id, new Vec3(0.0, 0.4, 0.0)), 2.4F, color, 10, FxTextures.STAR, 0.5F, 2));
                FxWorld.add(new FxWorld.Sigil(Anchor.entity(id, new Vec3(0.0, 0.04, 0.0)), outer * 1.12F, FxTextures.SIGIL_PATHS, color,
                        life + 20, 0.0F, 8, 0.55F).noInner());
                FxWorld.add(new FxWorld.Sigil(Anchor.entity(id, new Vec3(0.0, 0.03, 0.0)), outer * 1.18F, FxTextures.RING, PATH_AQUA,
                        life + 20, -0.015F, 8, 0.35F).noInner());
                for (int k = 0; k < 8; k++) {
                    int path = k;
                    FxWorld.later(1 + path * EIGHT_PATH_STEP, () -> {
                        double a = Math.toRadians(-67.5 + path * 45.0);
                        Vec3 out = new Vec3(Math.cos(a) * outer, 0.12, Math.sin(a) * outer);
                        Vec3 in = new Vec3(Math.cos(a) * inner, 0.12, Math.sin(a) * inner);
                        int keep = Math.max(10, life - path * EIGHT_PATH_STEP);
                        FxWorld.add(new FxWorld.Beam(Anchor.entity(id, out), Anchor.entity(id, in), 0.14F, FxTextures.BEAM, PATH_AQUA, keep,
                                1.0F, -0.8F));
                        FxWorld.add(new FxWorld.Flare(Anchor.entity(id, out.add(0.0, 0.1, 0.0)), 0.9F, PATH_AQUA, keep, FxTextures.GLOW,
                                0.0F, 3));
                        Entity self = level.getEntity(id);
                        if (self != null) {
                            Fx.burst(level, ModParticles.SPARK.get(), self.position().add(out).add(0.0, 0.2, 0.0), 6, PATH_AQUA, 0.12F, 10,
                                    0.1);
                        }
                    });
                }
                int lit = 1 + 8 * EIGHT_PATH_STEP;
                FxWorld.later(lit, () -> {
                    FxWorld.add(new FxWorld.Flare(Anchor.entity(id, new Vec3(0.0, 0.3, 0.0)), 1.8F, color, 16, FxTextures.STAR, 0.4F, 3));
                    Entity self = level.getEntity(id);
                    if (self != null) {
                        FxWorld.add(new FxWorld.Shockwave(self.position(), inner, outer * 1.2F, 14, PATH_AQUA, 0.9F, 0.8F));
                    }
                });
                SkillFx.hitSparks(level, targets, PATH_AQUA, 8);
                int[] beat = {0};
                FxWorld.add(new FxWorld.Emitter(Anchor.entity(id, Vec3.ZERO), life, p -> {
                    int t = beat[0]++;
                    double s = t * 0.16;
                    Vec3 wisp = p.add(Math.cos(s) * outer * 0.55, 1.6 + Math.sin(t * 0.11) * 0.25, Math.sin(s) * outer * 0.55);
                    Fx.add(level, Fx.glow(WHITE, 0.22F, 8), wisp, Vec3.ZERO);
                    Fx.add(level, Fx.glow(PATH_AQUA, 0.14F, 14), wisp, new Vec3(0.0, -0.01, 0.0));
                    if (t > lit && t % EIGHT_PATH_BEAT == 0) {
                        FxWorld.add(new FxWorld.Shockwave(p, inner, outer, 12, PATH_AQUA, 0.6F, 0.6F));
                        for (int k = 0; k < 8; k++) {
                            double a = Math.toRadians(-67.5 + k * 45.0);
                            Fx.add(level, Fx.glow(PATH_AQUA, 0.18F, 10), p.add(Math.cos(a) * inner, 0.2, Math.sin(a) * inner),
                                    new Vec3(Math.cos(a) * (outer - inner) / 10.0, 0.0, Math.sin(a) * (outer - inner) / 10.0));
                        }
                    }
                }));
            }
            case "unique_oath_scar" -> {
                // 誓痕の拳（12月7日）：拳を胸の前で合わせると、胸の前で金の光がはじけ、手の甲の碑の文字が灯るように、金の粒が
                // 持ち主のまわりを縦にのぼる。足もとに誓いの紋（金）と、武器の色（光輪のあたたかい白）の輪が広がる。届いた仲間
                // （自分も）とのあいだに金の誓いの糸が張られ、仲間の胸に盾の印。そのあと（構えの間）、足もとの誓いの紋がゆっくり
                // 回りながらついてまわり、1秒ごとに金の拳圧を外へ打つ（構えの輪の半径は、届く半径 7 のうちの 5）
                int life = ticks > 0 ? ticks : 160;
                float zone = Math.max(2.0F, radius * 5.0F / 7.0F);
                FxWorld.add(new FxWorld.Flare(Anchor.center(id, new Vec3(0.0, 0.5, 0.0)), 2.2F, OATH_GOLD, 10, FxTextures.STAR, 0.5F, 2));
                FxWorld.add(new FxWorld.Flare(Anchor.center(id, new Vec3(0.0, 0.5, 0.0)), 3.2F, color, 6, FxTextures.GLOW, 0.0F, 1));
                for (int k = 0; k < 2; k++) {
                    int tint = k == 0 ? OATH_GOLD : color;
                    FxWorld.later(1 + k * 4, () -> FxWorld.add(new FxWorld.Shockwave(from, 0.4F, Math.max(2.5F, radius), 16, tint, 1.2F,
                            0.85F)));
                }
                int[] rise = {0};
                FxWorld.add(new FxWorld.Emitter(Anchor.entity(id, Vec3.ZERO), 16, p -> {
                    int t = rise[0]++;
                    for (int k = 0; k < 4; k++) {
                        double a = k * (Math.PI / 2.0) + t * 0.12;
                        Vec3 at = p.add(Math.cos(a) * 0.9, 0.1 + t * 0.14, Math.sin(a) * 0.9);
                        Fx.add(level, Fx.glow(k % 2 == 0 ? OATH_GOLD : color, 0.15F, 12), at, new Vec3(0.0, 0.04, 0.0));
                    }
                }));
                FxWorld.add(new FxWorld.Sigil(Anchor.entity(id, new Vec3(0.0, 0.04, 0.0)), zone, FxTextures.SIGIL_OATH, OATH_GOLD, life, 0.015F,
                        8, 0.6F));
                FxWorld.add(new FxWorld.Sigil(Anchor.entity(id, new Vec3(0.0, 0.03, 0.0)), zone * 1.05F, FxTextures.RING, color, life, -0.02F,
                        8, 0.45F));
                int[] beat = {0};
                FxWorld.add(new FxWorld.Emitter(Anchor.entity(id, Vec3.ZERO), life, p -> {
                    if (++beat[0] % OATH_SCAR_BEAT == 0) {
                        FxWorld.add(new FxWorld.Shockwave(p, zone * 0.25F, zone, 10, OATH_GOLD, 0.7F, 0.7F));
                        Fx.ring(level, ModParticles.SPARK.get(), p.add(0.0, 0.4, 0.0), zone * 0.9, 12, OATH_GOLD, 0.1F, 10, 0.04, 0.03);
                    }
                }));
                int link = Math.min(life, 40);
                for (int target : targets) {
                    if (target != id) {
                        FxWorld.add(new FxWorld.Beam(Anchor.center(id, new Vec3(0.0, 0.4, 0.0)), Anchor.center(target, new Vec3(0.0, 0.3, 0.0)),
                                0.06F, FxTextures.BEAM, OATH_GOLD, link, 1.0F, 0.6F));
                    }
                    FxWorld.add(new FxWorld.Flare(Anchor.center(target, new Vec3(0.0, 0.5, 0.0)), 1.4F, OATH_GOLD, 20, FxTextures.SHIELD,
                            0.0F, 4));
                }
                FxWorld.shake(from, 5, 0.5F);
            }
            case "unique_rainbow_rings" -> {
                // 虹環の誓剣（12月8日）：誓剣を胸の前に立てると、胸の前で武器の色（暁の淡い橙）の光がはじけ、足もとに十二の環の陣
                // （外の輪に十二の小さな環）が広がる。鍔のコアの球から、十二の環がひとつずつ虹の十二の色で灯り、持ち主のまわりの
                // 十二の向き（赤から時計まわり）に広がる（灯るたびに、その色の火花）。十二そろうと、胸の前のコアが白く強く光り、
                // 輪が外へ広がって、届いた仲間（自分も）の胸に光の帳の印と、持ち主からの細い光の糸。そのあと（陣の間）、十二の色の
                // 光が持ち主のまわりをめぐり、0.8秒ごとに、めぐる色の輪が外へ脈を打つ（陣が敵を打って引きつけ、中の仲間を守る）。
                // 陣と環は、持ち主の向きによらず同じ向き
                int life = ticks > 0 ? ticks : 192;
                float zone = Math.max(2.5F, radius * 0.6F);
                FxWorld.add(new FxWorld.Flare(Anchor.center(id, new Vec3(0.0, 0.4, 0.0)), 2.4F, color, 10, FxTextures.STAR, 0.5F, 2));
                Fx.burst(level, ModParticles.GLOW.get(), from.add(0.0, 1.0, 0.0), 12, color, 0.16F, 14, 0.3);
                FxWorld.add(new FxWorld.Sigil(Anchor.entity(id, new Vec3(0.0, 0.04, 0.0)), zone * 1.15F, FxTextures.SIGIL_RINGS, color,
                        life + 20, 0.012F, 8, 0.55F).noInner());
                for (int k = 0; k < 12; k++) {
                    int ring = k;
                    FxWorld.later(1 + ring * RAINBOW_STEP, () -> {
                        double a = Math.toRadians(-90.0 + ring * 30.0);
                        Vec3 at = new Vec3(Math.cos(a) * zone, 1.0, Math.sin(a) * zone);
                        int keep = Math.max(10, life - ring * RAINBOW_STEP);
                        FxWorld.add(new FxWorld.Flare(Anchor.entity(id, at), 0.8F, RAINBOW[ring], keep, FxTextures.RING, 0.25F, 3));
                        FxWorld.add(new FxWorld.Beam(Anchor.center(id, new Vec3(0.0, 0.1, 0.0)), Anchor.entity(id, at), 0.05F,
                                FxTextures.BEAM, RAINBOW[ring], 8, 1.0F, 0.8F));
                        Entity self = level.getEntity(id);
                        if (self != null) {
                            Fx.burst(level, ModParticles.SPARK.get(), self.position().add(at), 5, RAINBOW[ring], 0.12F, 10, 0.1);
                        }
                    });
                }
                int lit = 1 + 12 * RAINBOW_STEP;
                FxWorld.later(lit, () -> {
                    FxWorld.add(new FxWorld.Flare(Anchor.center(id, new Vec3(0.0, 0.3, 0.0)), 2.0F, WHITE, 16, FxTextures.STAR, 0.4F, 3));
                    Entity self = level.getEntity(id);
                    if (self != null) {
                        FxWorld.add(new FxWorld.Shockwave(self.position(), 0.5F, zone * 1.3F, 14, color, 1.0F, 0.8F));
                    }
                });
                int link = Math.min(life, 40);
                for (int target : targets) {
                    if (target != id) {
                        FxWorld.later(lit, () -> FxWorld.add(new FxWorld.Beam(Anchor.center(id, new Vec3(0.0, 0.3, 0.0)),
                                Anchor.center(target, new Vec3(0.0, 0.3, 0.0)), 0.06F, FxTextures.BEAM, color, link, 1.0F, 0.6F)));
                    }
                    FxWorld.later(lit, () -> FxWorld.add(new FxWorld.Flare(Anchor.center(target, new Vec3(0.0, 0.5, 0.0)), 1.4F, color, 20,
                            FxTextures.SHIELD, 0.0F, 4)));
                }
                int[] beat = {0};
                FxWorld.add(new FxWorld.Emitter(Anchor.entity(id, Vec3.ZERO), life, p -> {
                    int t = beat[0]++;
                    for (int k = 0; k < 12; k += 3) {
                        double a = t * 0.12 + Math.toRadians(k * 30.0);
                        Vec3 orb = p.add(Math.cos(a) * zone * 0.8, 1.0 + Math.sin(t * 0.09 + k) * 0.3, Math.sin(a) * zone * 0.8);
                        int hue = RAINBOW[(k + t / 8) % 12];
                        Fx.add(level, Fx.glow(hue, 0.16F, 10), orb, Vec3.ZERO);
                    }
                    if (t > lit && t % RAINBOW_PULSE == 0) {
                        int hue = RAINBOW[(t / RAINBOW_PULSE) % 12];
                        FxWorld.add(new FxWorld.Shockwave(p, zone * 0.3F, zone, 12, hue, 0.6F, 0.6F));
                        Fx.ring(level, ModParticles.GLOW.get(), p.add(0.0, 0.3, 0.0), zone, 12, hue, 0.14F, 12, 0.02, 0.04);
                    }
                }));
                FxWorld.shake(from, 5, 0.5F);
            }
            default -> {
                Fx.burst(level, ModParticles.STAR.get(), to, 16, color, 0.25F, 14, 0.25);
            }
        }
        return true;
    }

    /** その点の下の地面（6ブロックまで下を見る。なければ null）。氷槍の列を足もとから出す（11月29日）。 */
    @Nullable
    private static Vec3 groundBelow(ClientLevel level, Vec3 point) {
        net.minecraft.core.BlockPos.MutableBlockPos pos = net.minecraft.core.BlockPos.containing(point).mutable();
        for (int i = 0; i < 6 && pos.getY() > level.getMinBuildHeight(); i++) {
            net.minecraft.core.BlockPos below = pos.below();
            if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
                return new Vec3(point.x, pos.getY(), point.z);
            }
            pos.move(0, -1, 0);
        }
        return null;
    }

    /** 武器が目を覚ます合図（どの固有スキルにも出す）。 */
    private static void awaken(ClientLevel level, int id, @Nullable Entity caster, int color) {
        FxWorld.add(new FxWorld.Sigil(Anchor.entity(id, Vec3.ZERO), 1.5F, FxTextures.SIGIL_STAR, color, 16, 0.08F, 3, 0.85F));
        FxWorld.add(new FxWorld.Flare(Anchor.center(id, new Vec3(0.0, 0.3, 0.0)), 2.4F, color, 8, FxTextures.STAR, 0.4F, 2));
        if (caster != null) {
            Fx.ring(level, ModParticles.STAR.get(), caster.position().add(0.0, 0.2, 0.0), 1.0, 14, color, 0.22F, 18, 0.06, 0.04);
        }
    }

    // ---------------------------------------------------------------- 着いたとき

    static boolean impact(ClientLevel level, String fx, SkillFxS2C message) {
        if (!fx.startsWith("unique_")) {
            return false;
        }
        int id = message.casterId();
        int color = color(message);
        Vec3 at = message.to();
        float radius = Math.max(1.0F, message.radius());
        int ticks = message.ticks();
        RandomSource random = level.random;
        FxWorld.removeIf(v -> v.owner == id && v.tag == TAG_MARKER);
        switch (fx) {
            case "unique_millennium" -> {
                // 根が輪になって突き出し、花びらが噴き上がる。陣の間、花と光が舞いつづける
                FxWorld.add(new FxWorld.Shockwave(at, 0.4F, radius * 1.2F, 14, color, 1.0F, 0.9F));
                long seed = random.nextLong();
                for (int k = 0; k < 10; k++) {
                    double a = k / 10.0 * Math.PI * 2.0;
                    Vec3 spot = at.add(Math.cos(a) * radius * 0.7, 0.0, Math.sin(a) * radius * 0.7);
                    FxWorld.add(new FxWorld.Spikes(spot, 0.4F, 3, 1.6F, k % 2 == 0 ? BARK : color, 40, seed + k));
                }
                Fx.fountain(level, ModParticles.PETAL.get(), at, 30, BLOSSOM, 0.2F, 40, 0.5, 0.6);
                FxWorld.add(new FxWorld.Pillar(Anchor.at(at), radius * 0.35F, 5.0F, color, 18));
                int life = ticks > 0 ? ticks : 100;
                FxWorld.add(new FxWorld.Emitter(Anchor.at(at), life, p -> {
                    if (level.random.nextInt(2) == 0) {
                        Fx.scatter(level, ModParticles.PETAL.get(), p, radius, 2, BLOSSOM, 0.16F, 30, 0.4, new Vec3(0.0, 0.03, 0.0));
                        Fx.scatter(level, ModParticles.GLOW.get(), p, radius, 1, color, 0.14F, 24, 0.2, new Vec3(0.0, 0.05, 0.0));
                    }
                }));
                FxWorld.shake(at, 5, 0.5F);
            }
            case "unique_tide_chime" -> {
                // 着いた所で、水門が開いたような水柱と波
                FxWorld.add(new FxWorld.Shockwave(at, 0.3F, radius * 1.3F, 14, color, 1.2F, 0.9F));
                FxWorld.add(new FxWorld.Dome(Anchor.at(at), radius * 0.8F, color, 12, true, 0.35F, 3));
                FxWorld.add(new FxWorld.Pillar(Anchor.at(at), 0.8F, 4.0F, color, 12));
                Fx.fountain(level, ModParticles.BUBBLE.get(), at, 40, color, 0.22F, 26, 0.7, 0.8);
                Fx.burst(level, ModParticles.SPARK.get(), at.add(0.0, 0.5, 0.0), 14, WHITE, 0.09F, 10, 0.6);
                FxWorld.shake(at, 6, 0.8F);
            }
            case "unique_still_lake" -> {
                // 真珠が落ち、湖の波紋が三重に広がる
                for (int k = 0; k < 3; k++) {
                    int ring = k;
                    FxWorld.later(1 + k * 5, () -> FxWorld.add(new FxWorld.Shockwave(at, 0.3F, radius * (0.6F + 0.25F * ring), 20, color, 0.6F,
                            0.85F)));
                }
                FxWorld.add(new FxWorld.Flare(Anchor.at(at.add(0.0, 0.6, 0.0)), 5.0F, 0xF4F8FF, 8, FxTextures.GLOW, 0.0F, 1));
                FxWorld.add(new FxWorld.Dome(Anchor.at(at), radius * 0.6F, color, 14, true, 0.3F, 4));
                Fx.fountain(level, ModParticles.BUBBLE.get(), at, 30, color, 0.2F, 24, 0.6, 1.0);
                FxWorld.shake(at, 8, 1.0F);
            }
            case "unique_index_rain" -> {
                // 千の頁の光の札が、四度ふりそそぐ（ダメージの4つの当たりと同じ 0.2 秒ずつ）。札が落ちた所に小さな光の輪と光の粒。
                // 最後に、陣のまわりに大きな光の輪
                long seed = random.nextLong();
                for (int wave = 0; wave < 4; wave++) {
                    int waveIndex = wave;
                    FxWorld.later(waveIndex * 4, () -> {
                        RandomSource rand = RandomSource.create(seed + waveIndex);
                        for (int k = 0; k < 7; k++) {
                            double angle = rand.nextDouble() * Math.PI * 2.0;
                            double dist = Math.sqrt(rand.nextDouble()) * radius;
                            Vec3 spot = at.add(Math.cos(angle) * dist, 0.1, Math.sin(angle) * dist);
                            Vec3 top = spot.add((rand.nextDouble() - 0.5) * 1.5, 6.0 + rand.nextDouble() * 2.0, (rand.nextDouble() - 0.5) * 1.5);
                            int tint = k % 3 == 0 ? PAGE_WHITE : color;
                            FxWorld.add(new FxWorld.Meteor(top, spot, 5, 0.35F, tint, () -> {
                                FxWorld.add(new FxWorld.Shockwave(spot, 0.1F, 0.9F, 8, tint, 0.5F, 0.85F));
                                Fx.burst(level, ModParticles.GLOW.get(), spot.add(0.0, 0.2, 0.0), 4, tint, 0.12F, 10, 0.2);
                            }));
                        }
                    });
                }
                FxWorld.later(14, () -> {
                    FxWorld.add(new FxWorld.Shockwave(at, 0.3F, radius * 1.15F, 16, color, 0.9F, 0.85F));
                    FxWorld.add(new FxWorld.Flare(Anchor.at(at.add(0.0, 0.6, 0.0)), 4.0F, PAGE_WHITE, 10, FxTextures.GLOW, 0.0F, 2));
                    FxWorld.shake(at, 6, 0.7F);
                });
            }
            default -> {
                FxWorld.add(new FxWorld.Shockwave(at, 0.3F, radius, 12, color, 0.8F, 0.8F));
                Fx.burst(level, ModParticles.STAR.get(), at, 16, color, 0.25F, 14, 0.3);
            }
        }
        return true;
    }

    /** 陣が働いたときなど（{@code TRIGGER}）。 */
    static boolean trigger(ClientLevel level, String fx, SkillFxS2C message) {
        if (!fx.startsWith("unique_")) {
            return false;
        }
        int color = color(message);
        Vec3 at = message.to();
        Fx.burst(level, ModParticles.GLOW.get(), at, 6, color, 0.2F, 10, 0.15);
        return true;
    }

    // ---------------------------------------------------------------- 装備の特殊効果

    public static void gear(GearFxS2C message) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        Entity target = level.getEntity(message.targetId());
        Entity source = level.getEntity(message.sourceId());
        int color = message.color();
        switch (message.kind()) {
            case EXTRA -> {
                if (target == null) {
                    return;
                }
                Vec3 c = center(target);
                FxWorld.add(new FxWorld.Shockwave(target.position(), 0.3F, 1.6F, 10, color, 0.9F, 0.9F));
                FxWorld.add(new FxWorld.Flare(Anchor.at(c), 1.8F, color, 6, FxTextures.STAR, 0.5F, 1));
                Fx.burst(level, ModParticles.SPARK.get(), c, 12, color, 0.1F, 12, 0.6);
            }
            case DOUBLE -> {
                if (target == null) {
                    return;
                }
                float yaw = level.random.nextFloat() * 360.0F;
                FxWorld.add(new FxWorld.Slash(Anchor.center(target.getId(), Vec3.ZERO), yaw, 30.0F, 1.2F, 0.45F, -70.0F, 70.0F, 7, 2, color));
                Fx.burst(level, ModParticles.SHARD.get(), center(target), 10, color, 0.12F, 12, 0.45);
            }
            case DRAIN -> {
                if (target == null || source == null) {
                    return;
                }
                FxWorld.add(new FxWorld.Beam(Anchor.center(target.getId(), Vec3.ZERO), Anchor.center(source.getId(), Vec3.ZERO), 0.15F,
                        FxTextures.BEAM, color, 8, 1.0F, 0.2F));
                Fx.line(level, ModParticles.GLOW.get(), center(target), center(source), 10, color, 0.16F, 14, 0.02);
                FxWorld.add(new FxWorld.Flare(Anchor.center(source.getId(), Vec3.ZERO), 1.4F, color, 8, FxTextures.GLOW, 0.0F, 2));
            }
            case EXECUTE -> {
                if (target == null) {
                    return;
                }
                FxWorld.add(new FxWorld.Sigil(Anchor.entity(target.getId(), Vec3.ZERO), Math.max(0.8F, target.getBbWidth() * 1.2F),
                        FxTextures.SIGIL_OATH, color, 14, 0.15F, 2, 0.9F));
                FxWorld.add(new FxWorld.Flare(Anchor.entity(target.getId(), new Vec3(0.0, target.getBbHeight() + 0.5, 0.0)), 1.2F, color, 12,
                        FxTextures.STAR, 0.3F, 2));
            }
            case WARD -> {
                if (target == null) {
                    return;
                }
                FxWorld.add(new FxWorld.Flare(Anchor.center(target.getId(), Vec3.ZERO), 2.0F, color, 8, FxTextures.SHIELD, 0.0F, 2));
            }
            case WARD_ON -> {
                int id = message.sourceId();
                FxWorld.removeIf(v -> v.owner == id && v.tag == TAG_WARD);
                if (source == null) {
                    return;
                }
                // 付けている人の足もとに、ゆっくり回る翠の陣と、立ちのぼる粒（認証が働いている間）
                FxWorld.add(new FxWorld.Sigil(Anchor.entity(id, new Vec3(0.0, 0.02, 0.0)), 1.1F, FxTextures.SIGIL_OATH, color, 20 * 60 * 30,
                        0.02F, 6, 0.35F)).tag(id, TAG_WARD);
                FxWorld.add(new FxWorld.Emitter(Anchor.entity(id, Vec3.ZERO), 20 * 60 * 30, p -> {
                    if (level.random.nextInt(4) == 0) {
                        Fx.ring(level, ModParticles.RUNE.get(), p.add(0.0, 0.1, 0.0), 0.9, 2, color, 0.16F, 24, 0.0, 0.03);
                    }
                })).tag(id, TAG_WARD);
                FxWorld.add(new FxWorld.Shockwave(source.position(), 0.3F, 8.0F, 20, color, 0.8F, 0.6F));
            }
            case WARD_OFF -> {
                int id = message.sourceId();
                FxWorld.removeIf(v -> v.owner == id && v.tag == TAG_WARD);
            }
            case BELL_RING -> {
                if (target == null) {
                    return;
                }
                // 12月7日：鐘の余韻（23章のユニーク「呼び戻しの鐘」）。回復した相手の足もとで、鐘の音のように輪が広がり、そのあと
                // 5秒、淡い青白の光の輪が地に残る（輪のふちに、ときどき光の粒がのぼる）
                Vec3 at = target.position();
                float radius = (float) jp.amemaru.lostconnection.equipment.GearEffects.BELL_RING_RADIUS;
                int life = 100;
                FxWorld.add(new FxWorld.Shockwave(at.add(0.0, 0.05, 0.0), 0.4F, radius, 14, color, 1.0F, 0.8F));
                FxWorld.add(new FxWorld.Sigil(Anchor.at(at.add(0.0, 0.03, 0.0)), radius, FxTextures.RING, color, life, 0.0F, 6, 0.55F));
                FxWorld.add(new FxWorld.Sigil(Anchor.at(at.add(0.0, 0.04, 0.0)), radius * 0.62F, FxTextures.SIGIL_STAR, color, life, 0.03F, 8,
                        0.32F));
                FxWorld.add(new FxWorld.Emitter(Anchor.at(at), life, p -> {
                    if (level.random.nextInt(3) == 0) {
                        Fx.ring(level, ModParticles.GLOW.get(), p.add(0.0, 0.15, 0.0), radius, 3, color, 0.14F, 26, 0.0, 0.03);
                    }
                }));
                level.playLocalSound(at.x, at.y, at.z, net.minecraft.sounds.SoundEvents.BELL_RESONATE, net.minecraft.sounds.SoundSource.PLAYERS,
                        0.35F, 1.8F, false);
            }
        }
    }

    private static Vec3 center(Entity entity) {
        return entity.position().add(0.0, entity.getBbHeight() * 0.55, 0.0);
    }
}
