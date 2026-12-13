package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.client.fx.Fx;
import jp.amemaru.lostconnection.client.fx.FxShapes;
import jp.amemaru.lostconnection.client.fx.FxTextures;
import jp.amemaru.lostconnection.client.fx.FxWorld;
import jp.amemaru.lostconnection.client.fx.FxWorld.Anchor;
import jp.amemaru.lostconnection.core.registry.ModParticles;
import jp.amemaru.lostconnection.network.s2c.SkillFxS2C;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Set;

/**
 * 12月13日のご意見「ウィザード改善（エフェクトをもっとド派手にする）」（クライアント専用）。
 *
 * <ul>
 *   <li>ウィザードのどの魔法にも重ねる「華」：放つと手もとに星の光と紋字の輪、着弾すると外へ広がる魔力の波と星の粒。
 *       大きな魔法（{@link #GRAND}）は、空に魔法陣が開き、画面も少し揺れる。</li>
 *   <li>Lv32〜90 の8つの魔法（星座の矢・天球の檻・超新星・銀河の奔流・氷槍の雨・雷龍・永久凍土・天雷・終焉）の演出。</li>
 * </ul>
 *
 * <p>粒と形はすべて {@code Fx}・{@code FxWorld} を通すので、設定の「演出の量」（{@code FxBudget}）が効く。</p>
 */
final class WizardFx {
    private static final int WHITE = 0xFFFFFF;
    private static final int GOLD = 0xFFD27A;
    private static final int GOLD_LIGHT = 0xFFF2A8;
    private static final int VIOLET = 0xB57CFF;
    private static final int MANA = 0x9FD0FF;
    private static final int NOVA = 0xFFB0E8;
    private static final int COSMOS = 0x6A4CFF;
    private static final int ICE = 0xBFF2FF;
    private static final int FROST = 0x7FD8FF;
    private static final int THUNDER = 0xFFF2A0;
    private static final int STORM = 0xD8B0FF;

    /** 大きな魔法（空に魔法陣が開き、画面が揺れる）。 */
    private static final Set<String> GRAND = Set.of("wizard_meteor_shower", "wizard_starfall", "wizard_ice_garden", "wizard_thunderbolt",
            "wizard_absolute_zero", "wizard_blizzard", "wizard_supernova", "wizard_galactic_torrent", "wizard_final_thunder",
            "wizard_eternal_frost", "wizard_celestial_sphere");

    private WizardFx() {
    }

    private static boolean frosty(String fx) {
        return fx.contains("frost") || fx.contains("ice") || fx.contains("blizzard") || fx.contains("zero") || fx.contains("icicle");
    }

    private static boolean stormy(String fx) {
        return fx.contains("thunder") || fx.contains("lightning");
    }

    private static int tint(String fx) {
        return frosty(fx) ? FROST : stormy(fx) ? STORM : VIOLET;
    }

    // ================================================================ どの魔法にも重ねる華

    /** 放ったとき：手もとの星の光・足もとの紋字の輪・舞いあがる紋字。大きな魔法は、頭の上に魔法陣が開く。 */
    static void flourishRelease(ClientLevel level, String fx, SkillFxS2C message, @Nullable Entity caster) {
        if (caster == null) {
            return;
        }
        int id = caster.getId();
        int color = tint(fx);
        Vec3 feet = caster.position();
        Vec3 hand = caster.position().add(0.0, caster.getBbHeight() * 0.7, 0.0).add(caster.getLookAngle().scale(0.6));
        FxWorld.add(new FxWorld.Flare(Anchor.at(hand), 1.7F, color, 7, FxTextures.STAR, 0.5F, 1));
        FxWorld.add(new FxWorld.Flare(Anchor.at(hand), 1.0F, WHITE, 4, FxTextures.GLOW, 0.0F, 1));
        FxWorld.add(new FxShapes.RuneRing(Anchor.at(feet), 1.2F, 0.6F, color, 14, 2, 0.07F));
        Fx.burst(level, ModParticles.RUNE.get(), hand, 6, color, 0.3F, 18, 0.12);
        Fx.ring(level, ModParticles.GLOW.get(), feet.add(0.0, 0.1, 0.0), 0.8, 12, color, 0.25F, 14, 0.12, 0.03);
        if (GRAND.contains(fx)) {
            Vec3 above = feet.add(0.0, caster.getBbHeight() + 2.2, 0.0);
            FxWorld.add(new FxWorld.Sigil(Anchor.at(above), 2.4F, frosty(fx) ? FxTextures.SIGIL_FROST : stormy(fx) ? FxTextures.SIGIL_THUNDER
                    : FxTextures.SIGIL_STAR, color, 22, 0.08F, 3, 0.85F));
            FxWorld.add(new FxWorld.Pillar(Anchor.entity(id, Vec3.ZERO), 0.7F, 5.0F, color, 12));
            FxWorld.add(new FxWorld.Shockwave(feet, 0.3F, 2.6F, 10, color, 0.9F, 0.8F));
            FxWorld.shake(feet, 3, 0.35F);
        }
    }

    /** 着弾したとき：外へ広がる魔力の波・まぶしい光・星（氷・雷の魔法は、その色と粒）。 */
    static void flourishImpact(ClientLevel level, String fx, SkillFxS2C message) {
        Vec3 at = message.to();
        float radius = Math.max(1.2F, message.radius());
        int color = tint(fx);
        FxWorld.add(new FxWorld.Shockwave(at, 0.2F, radius * 1.45F, 12, color, 1.1F, 0.85F));
        FxWorld.add(new FxWorld.Flare(Anchor.at(at.add(0.0, 0.8, 0.0)), Math.min(6.0F, 1.4F + radius * 0.6F), WHITE, 6, FxTextures.GLOW,
                0.0F, 1));
        FxWorld.add(new FxShapes.ImpactStar(Anchor.at(at.add(0.0, 0.7, 0.0)), Math.min(5.0F, 1.6F + radius * 0.5F), color, 9,
                level.random.nextFloat() * 3.0F));
        Fx.burst(level, frosty(fx) ? ModParticles.SNOW.get() : ModParticles.STAR.get(), at.add(0.0, 0.6, 0.0), 14,
                frosty(fx) ? ICE : stormy(fx) ? THUNDER : GOLD_LIGHT, 0.3F, 22, 0.4);
        if (GRAND.contains(fx)) {
            FxWorld.add(new FxWorld.Shockwave(at, 0.5F, radius * 2.0F, 18, WHITE, 0.6F, 0.6F));
            FxWorld.add(new FxShapes.RuneRing(Anchor.at(at), Math.min(4.0F, radius * 0.7F), 1.2F, color, 20, 3, 0.06F));
        }
    }

    /** 詠唱を始めたとき：足もとに2つ目の魔法陣（逆に回る）と、立ちのぼる光。 */
    static void castFlourish(ClientLevel level, String fx, SkillFxS2C message) {
        int id = message.casterId();
        int ticks = Math.max(1, message.ticks());
        int color = tint(fx);
        FxWorld.add(new FxWorld.Sigil(Anchor.entity(id, new Vec3(0.0, 0.02, 0.0)), 2.3F, frosty(fx) ? FxTextures.SIGIL_FROST
                : FxTextures.SIGIL_RINGS, color, ticks + 6, -0.03F, 8, 0.6F)).tag(id, SkillFx.TAG_CAST);
        FxWorld.add(new FxWorld.Emitter(Anchor.entity(id, Vec3.ZERO), ticks + 2, at -> {
            if (level.random.nextInt(3) == 0) {
                Fx.ring(level, ModParticles.STAR.get(), at.add(0.0, 0.05, 0.0), 2.2, 1, GOLD_LIGHT, 0.22F, 24, 0.0, 0.06);
            }
        })).tag(id, SkillFx.TAG_CAST);
    }

    // ================================================================ Lv32〜90 の魔法：放ったとき

    /** 扱ったら true。 */
    static boolean release(ClientLevel level, String fx, SkillFxS2C message, @Nullable Entity caster) {
        RandomSource random = level.random;
        int id = message.casterId();
        Vec3 from = message.from();
        Vec3 to = message.to();
        float radius = message.radius();
        int[] targets = message.targets();
        switch (fx) {
            case "wizard_constellation_arrows" -> {
                // 星座をなぞる：手の前に5つの星が並び、線で結ばれてから、矢になって飛ぶ
                Vec3 look = to.subtract(from).normalize();
                Vec3 side = new Vec3(-look.z, 0.0, look.x).normalize();
                Vec3[] stars = new Vec3[5];
                for (int i = 0; i < 5; i++) {
                    double t = (i - 2) / 2.0;
                    stars[i] = from.add(look.scale(1.0)).add(side.scale(t * 1.2)).add(0.0, Math.sin(i * 1.7) * 0.35 - 0.1, 0.0);
                    FxWorld.add(new FxWorld.Flare(Anchor.at(stars[i]), 0.9F, GOLD_LIGHT, 10, FxTextures.STAR, 0.4F, 2));
                }
                for (int i = 0; i < 4; i++) {
                    FxWorld.add(new FxWorld.Beam(Anchor.at(stars[i]), Anchor.at(stars[i + 1]), 0.05F, FxTextures.BEAM, VIOLET, 10, 1.0F, 0.6F));
                }
                Fx.burst(level, ModParticles.STAR.get(), from.add(look.scale(1.0)), 12, GOLD_LIGHT, 0.25F, 16, 0.2);
                return true;
            }
            case "wizard_celestial_sphere" -> {
                // 天球が降りてくる（着弾で檻になる）
                int delay = Math.max(4, message.ticks());
                FxWorld.add(new FxWorld.Meteor(to.add(0.0, 14.0, 0.0), to.add(0.0, 1.5, 0.0), Math.min(8, delay), 1.4F, COSMOS, null))
                        .tag(id, SkillFx.TAG_MARKER);
                FxWorld.add(new FxWorld.Sigil(Anchor.at(to), Math.max(1.0F, radius), FxTextures.SIGIL_STAR, VIOLET, 14, 0.1F, 4, 0.8F))
                        .tag(id, SkillFx.TAG_MARKER);
                return true;
            }
            case "wizard_supernova" -> {
                // 自分が星の芯になって、光が爆ぜる：白い閃光・何重もの波・放射の光条・桃色の星くず
                Vec3 c = from.add(0.0, 1.0, 0.0);
                float r = Math.max(3.0F, radius);
                FxWorld.add(new FxWorld.Flare(Anchor.at(c), 9.0F, WHITE, 10, FxTextures.GLOW, 0.0F, 1));
                FxWorld.add(new FxWorld.Flare(Anchor.at(c), 7.0F, NOVA, 16, FxTextures.STAR, 0.15F, 2));
                FxWorld.add(new FxShapes.ImpactStar(Anchor.at(c), 7.5F, NOVA, 14, random.nextFloat() * 3.0F));
                for (int i = 0; i < 3; i++) {
                    int wave = i;
                    FxWorld.later(1 + i * 3, () -> FxWorld.add(new FxWorld.Shockwave(from, 0.4F, r * (1.0F + wave * 0.35F), 16,
                            wave == 1 ? GOLD : NOVA, 2.2F - wave * 0.5F, 1.0F)));
                }
                FxWorld.add(new FxWorld.Dome(Anchor.at(from), r * 0.9F, NOVA, 12, true, 0.35F, 4));
                FxWorld.add(new FxWorld.Pillar(Anchor.at(from), 1.4F, 16.0F, WHITE, 18));
                FxWorld.add(new FxWorld.Sigil(Anchor.at(from), r, FxTextures.SIGIL_STAR, GOLD, 24, 0.06F, 2, 0.85F).noInner());
                Fx.burst(level, ModParticles.STAR.get(), c, 50, NOVA, 0.4F, 28, 0.7);
                Fx.burst(level, ModParticles.GLOW.get(), c, 24, GOLD_LIGHT, 0.7F, 16, 0.35);
                Fx.ring(level, ModParticles.SPARK.get(), from.add(0.0, 0.3, 0.0), 0.6, 40, WHITE, 0.1F, 14, 0.7, 0.05);
                for (int target : targets) {
                    FxWorld.add(new FxWorld.Flare(Anchor.center(target, Vec3.ZERO), 2.2F, NOVA, 8, FxTextures.STAR, 0.3F, 1));
                }
                FxWorld.shake(from, 10, 1.3F);
                return true;
            }
            case "wizard_galactic_torrent" -> {
                // 天の川が地を走る：太い光の帯（3層）・中を流れる星・両側に立ちのぼる光の柱
                Vec3 a = from;
                Vec3 b = to;
                float width = Math.max(1.5F, radius);
                FxWorld.add(new FxWorld.Beam(Anchor.at(a), Anchor.at(b), width * 0.9F, FxTextures.BEAM, COSMOS, 26, 0.6F, 1.2F).extend(4));
                FxWorld.add(new FxWorld.Beam(Anchor.at(a), Anchor.at(b), width * 0.55F, FxTextures.BEAM, NOVA, 24, 0.8F, 1.8F).extend(4));
                FxWorld.add(new FxWorld.Beam(Anchor.at(a), Anchor.at(b), width * 0.22F, FxTextures.BEAM, WHITE, 22, 1.0F, 2.4F).extend(4));
                FxWorld.add(new FxWorld.Emitter(Anchor.at(a), 22, at -> {
                    for (int i = 0; i < 3; i++) {
                        double t = level.random.nextDouble();
                        Vec3 p = a.lerp(b, t).add((level.random.nextDouble() - 0.5) * width, (level.random.nextDouble() - 0.3) * 0.8,
                                (level.random.nextDouble() - 0.5) * width);
                        Vec3 v = b.subtract(a).normalize().scale(0.35);
                        Fx.add(level, Fx.glow(i == 0 ? WHITE : NOVA, 0.35F, 14), p, v);
                    }
                }));
                double length = a.distanceTo(b);
                for (int i = 1; i <= 4; i++) {
                    Vec3 spot = a.lerp(b, i / 5.0);
                    int delay = (int) (i * 2 + length / 20.0);
                    FxWorld.later(delay, () -> {
                        FxWorld.add(new FxWorld.Pillar(Anchor.at(spot.subtract(0.0, 1.0, 0.0)), 0.6F, 7.0F, NOVA, 14));
                        Fx.burst(level, ModParticles.STAR.get(), spot, 10, GOLD_LIGHT, 0.3F, 18, 0.3);
                    });
                }
                Fx.line(level, ModParticles.STAR.get(), a, b, (int) (length * 2.0), GOLD_LIGHT, 0.3F, 24, 0.15);
                FxWorld.add(new FxWorld.Flare(Anchor.at(a.add(b.subtract(a).normalize().scale(1.2))), 3.5F, WHITE, 8, FxTextures.STAR, 0.3F, 1));
                FxWorld.shake(a, 12, 1.1F);
                return true;
            }
            case "wizard_ice_lance_rain" -> {
                // 狙った所の空に、氷の魔法陣が開く（槍が降るのは着弾のとき）
                int delay = Math.max(4, message.ticks());
                FxWorld.add(new FxWorld.Sigil(Anchor.at(to.add(0.0, 9.0, 0.0)), Math.max(1.5F, radius), FxTextures.SIGIL_FROST, ICE,
                        Math.max(20, delay + 10), 0.05F, 4, 0.8F)).tag(id, SkillFx.TAG_MARKER);
                return true;
            }
            case "wizard_thunder_dragon" -> {
                // 雷の龍：太い稲妻が敵から敵へ渡り、龍の頭（光）が先を走る。渡るたびに雷鳴の光
                Anchor previous = Anchor.center(id, new Vec3(0.0, 0.3, 0.0));
                for (int i = 0; i < targets.length; i++) {
                    int target = targets[i];
                    Anchor next = Anchor.center(target, Vec3.ZERO);
                    Anchor start = previous;
                    FxWorld.later(Math.max(1, i * 2), () -> {
                        FxWorld.add(new FxWorld.Lightning(start, next, 0.32F, STORM, 12, 1.2F));
                        FxWorld.add(new FxWorld.Lightning(start, next, 0.14F, WHITE, 10, 1.6F));
                        FxWorld.add(new FxWorld.Flare(next, 2.6F, THUNDER, 8, FxTextures.STAR, 0.5F, 1));
                        Entity enemy = level.getEntity(target);
                        if (enemy != null) {
                            Vec3 c = enemy.position().add(0.0, enemy.getBbHeight() * 0.55, 0.0);
                            Fx.burst(level, ModParticles.SPARK.get(), c, 18, THUNDER, 0.1F, 12, 0.7);
                            FxWorld.add(new FxWorld.Shockwave(enemy.position(), 0.2F, 1.8F, 8, STORM, 0.8F, 0.8F));
                        }
                    });
                    previous = next;
                }
                FxWorld.add(new FxWorld.Flare(Anchor.center(id, new Vec3(0.0, 0.6, 0.0)), 2.4F, STORM, 8, FxTextures.STAR, 0.4F, 1));
                FxWorld.shake(from, 6, 0.8F);
                return true;
            }
            case "wizard_eternal_frost" -> {
                // 足もとから永久の冬：自分についてくる氷の魔法陣・ふちの氷柱・降りしきる雪
                int ticks = Math.max(40, message.ticks());
                float r = 6.0F;
                FxWorld.add(new FxWorld.Sigil(Anchor.entity(id, new Vec3(0.0, 0.03, 0.0)), r, FxTextures.SIGIL_FROST, ICE, ticks, 0.01F, 8,
                        0.8F));
                FxWorld.add(new FxWorld.Sigil(Anchor.entity(id, new Vec3(0.0, 0.05, 0.0)), r * 0.55F, FxTextures.SIGIL_RINGS, FROST, ticks,
                        -0.02F, 8, 0.6F));
                FxWorld.add(new FxWorld.Shockwave(from, 0.5F, r * 1.2F, 16, ICE, 1.6F, 1.0F));
                FxWorld.add(new FxWorld.Spikes(from, r * 0.95F, 24, 1.8F, ICE, 30, random.nextLong()));
                FxWorld.add(new FxWorld.Emitter(Anchor.entity(id, Vec3.ZERO), ticks, at -> {
                    Fx.scatter(level, ModParticles.SNOW.get(), at.add(0.0, 3.0, 0.0), r, 3, ICE, 0.15F, 36, 0.2, new Vec3(0.0, -0.06, 0.0));
                    if (level.random.nextInt(4) == 0) {
                        Fx.ring(level, ModParticles.GLOW.get(), at.add(0.0, 0.1, 0.0), r, 6, FROST, 0.35F, 14, -0.05, 0.02);
                    }
                }));
                jp.amemaru.lostconnection.client.fx.FxShapes.shatter(level, from.add(0.0, 0.8, 0.0), 18, ICE, WHITE, 0.35F);
                FxWorld.shake(from, 6, 0.7F);
                return true;
            }
            case "wizard_final_thunder" -> {
                // 天を裂く前ぶれ：狙った所に雷の魔法陣、空に暗い雷雲の光（落ちるのは着弾のとき）
                int ticks = Math.max(8, message.ticks());
                float r = Math.max(2.0F, radius);
                FxWorld.add(new FxWorld.Sigil(Anchor.at(to), r, FxTextures.SIGIL_THUNDER, THUNDER, ticks + 10, 0.15F, 4, 0.9F))
                        .tag(id, SkillFx.TAG_MARKER);
                FxWorld.add(new FxWorld.Sigil(Anchor.at(to.add(0.0, 18.0, 0.0)), r * 1.6F, FxTextures.SIGIL_RINGS, STORM, ticks + 10, -0.05F, 4,
                        0.7F)).tag(id, SkillFx.TAG_MARKER);
                FxWorld.add(new FxWorld.Flare(Anchor.at(to.add(0.0, 18.0, 0.0)), 9.0F, COSMOS, ticks + 4, FxTextures.GLOW, 0.0F, ticks))
                        .tag(id, SkillFx.TAG_MARKER);
                FxWorld.add(new FxWorld.Emitter(Anchor.at(to), ticks, at -> {
                    if (level.random.nextInt(3) == 0) {
                        Vec3 sky = at.add((level.random.nextDouble() - 0.5) * r * 2.0, 18.0, (level.random.nextDouble() - 0.5) * r * 2.0);
                        FxWorld.add(new FxWorld.Lightning(Anchor.at(sky), Anchor.at(sky.add(0.0, -4.0 - level.random.nextDouble() * 4.0, 0.0)),
                                0.08F, STORM, 4, 1.5F));
                    }
                })).tag(id, SkillFx.TAG_MARKER);
                FxWorld.add(new FxWorld.Flare(Anchor.center(id, new Vec3(0.0, 1.2, 0.0)), 1.8F, THUNDER, 8, FxTextures.STAR, 0.5F, 1));
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    // ================================================================ Lv32〜90 の魔法：着弾

    /** 扱ったら true。 */
    static boolean impact(ClientLevel level, String fx, SkillFxS2C message) {
        RandomSource random = level.random;
        int id = message.casterId();
        Vec3 at = message.to();
        float radius = Math.max(1.0F, message.radius());
        switch (fx) {
            case "wizard_constellation_arrows" -> {
                FxWorld.add(new FxShapes.ImpactStar(Anchor.at(at), 2.0F, GOLD, 8, random.nextFloat() * 3.0F));
                FxWorld.add(new FxWorld.Flare(Anchor.at(at), 1.6F, VIOLET, 6, FxTextures.STAR, 0.4F, 1));
                Fx.burst(level, ModParticles.STAR.get(), at, 10, GOLD_LIGHT, 0.26F, 16, 0.3);
                return true;
            }
            case "wizard_celestial_sphere" -> {
                // 天球の檻：星の球が降り立ち、まわりを星が回り続ける（陣の続く間）
                FxWorld.removeIf(v -> v.owner == id && v.tag == SkillFx.TAG_MARKER);
                int life = Math.max(40, message.ticks());
                FxWorld.add(new FxWorld.Dome(Anchor.at(at), radius, COSMOS, life, false, 0.22F, 8));
                FxWorld.add(new FxWorld.Sigil(Anchor.at(at), radius, FxTextures.SIGIL_STAR, VIOLET, life, 0.015F, 6, 0.85F));
                FxWorld.add(new FxWorld.Rim(at, radius, 1.2F, GOLD, life, 0.35F));
                FxWorld.add(new FxShapes.Vortex(Anchor.at(at), radius * 0.9F, 2.4F, NOVA, life, 3, 0.08F));
                FxWorld.add(new FxWorld.Shockwave(at, 0.5F, radius * 1.3F, 16, VIOLET, 1.8F, 1.0F));
                FxWorld.add(new FxWorld.Flare(Anchor.at(at.add(0.0, 1.5, 0.0)), 5.0F, WHITE, 8, FxTextures.STAR, 0.2F, 1));
                FxWorld.add(new FxWorld.Emitter(Anchor.at(at), life, center -> {
                    double t = level.getGameTime() * 0.25;
                    for (int i = 0; i < 2; i++) {
                        double a = t + i * Math.PI;
                        Vec3 p = center.add(Math.cos(a) * radius * 0.8, 1.2 + Math.sin(t * 0.7 + i) * 0.8, Math.sin(a) * radius * 0.8);
                        Fx.add(level, Fx.glow(i == 0 ? GOLD_LIGHT : NOVA, 0.45F, 10), p, Vec3.ZERO);
                    }
                    if (level.random.nextInt(3) == 0) {
                        Fx.scatter(level, ModParticles.STAR.get(), center.add(0.0, 2.6, 0.0), radius, 1, GOLD_LIGHT, 0.25F, 20, 0.1,
                                new Vec3(0.0, -0.08, 0.0));
                    }
                }));
                Fx.burst(level, ModParticles.STAR.get(), at.add(0.0, 1.0, 0.0), 30, GOLD_LIGHT, 0.35F, 24, 0.5);
                FxWorld.shake(at, 6, 0.7F);
                return true;
            }
            case "wizard_ice_lance_rain" -> {
                // 氷の槍が降り続ける（陣の続く間）
                FxWorld.removeIf(v -> v.owner == id && v.tag == SkillFx.TAG_MARKER);
                int life = Math.max(30, message.ticks());
                FxWorld.add(new FxWorld.Sigil(Anchor.at(at.add(0.0, 9.0, 0.0)), radius, FxTextures.SIGIL_FROST, ICE, life, 0.04F, 2, 0.8F));
                FxWorld.add(new FxWorld.Sigil(Anchor.at(at), radius, FxTextures.SIGIL_FROST, FROST, life, -0.01F, 4, 0.6F).noInner());
                FxWorld.add(new FxWorld.Emitter(Anchor.at(at), life, center -> {
                    if (level.random.nextInt(2) == 0) {
                        double angle = level.random.nextDouble() * Math.PI * 2.0;
                        double r = Math.sqrt(level.random.nextDouble()) * radius;
                        Vec3 land = center.add(Math.cos(angle) * r, 0.1, Math.sin(angle) * r);
                        FxWorld.add(new FxWorld.Spear(land.add(0.0, 9.0, 0.0), land, 4, ICE));
                        FxWorld.later(4, () -> {
                            jp.amemaru.lostconnection.client.fx.FxShapes.shatter(level, land.add(0.0, 0.3, 0.0), 6, ICE, WHITE, 0.22F);
                            FxWorld.add(new FxWorld.Shockwave(land, 0.1F, 0.9F, 6, ICE, 0.4F, 0.7F));
                        });
                    }
                }));
                FxWorld.add(new FxWorld.Shockwave(at, 0.3F, radius * 1.2F, 12, ICE, 1.2F, 0.9F));
                return true;
            }
            case "wizard_final_thunder" -> {
                // 天雷：何本もの大雷が一度に落ち、光の柱が立ち、地が白く光る
                FxWorld.removeIf(v -> v.owner == id && v.tag == SkillFx.TAG_MARKER);
                float r = Math.max(2.0F, radius);
                Vec3 sky = at.add(0.0, 26.0, 0.0);
                FxWorld.add(new FxWorld.Lightning(Anchor.at(sky), Anchor.at(at), 0.8F, 0xE8E0FF, 14, 1.8F));
                FxWorld.add(new FxWorld.Lightning(Anchor.at(sky), Anchor.at(at), 0.35F, WHITE, 12, 2.4F));
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3.0 + random.nextDouble() * 0.5;
                    Vec3 spot = at.add(Math.cos(a) * r * 0.7, 0.0, Math.sin(a) * r * 0.7);
                    int delay = 1 + i % 3;
                    FxWorld.later(delay, () -> {
                        FxWorld.add(new FxWorld.Lightning(Anchor.at(spot.add(0.0, 20.0, 0.0)), Anchor.at(spot), 0.25F, STORM, 9, 2.2F));
                        Fx.fountain(level, ModParticles.SPARK.get(), spot, 10, THUNDER, 0.09F, 12, 0.5, 0.3);
                    });
                }
                FxWorld.add(new FxWorld.Pillar(Anchor.at(at), 2.2F, 24.0F, 0xE8E0FF, 22));
                FxWorld.add(new FxWorld.Flare(Anchor.at(at.add(0.0, 1.0, 0.0)), 10.0F, WHITE, 10, FxTextures.GLOW, 0.0F, 1));
                FxWorld.add(new FxWorld.Shockwave(at, 0.5F, r * 1.6F, 18, THUNDER, 2.4F, 1.0F));
                FxWorld.add(new FxWorld.Shockwave(at, 0.3F, r * 1.0F, 14, WHITE, 1.2F, 0.9F));
                FxWorld.add(new FxWorld.Sigil(Anchor.at(at), r, FxTextures.SIGIL_THUNDER, THUNDER, 24, 0.25F, 1, 0.9F).noInner());
                Fx.burst(level, ModParticles.SPARK.get(), at.add(0.0, 0.5, 0.0), 60, THUNDER, 0.12F, 16, 1.0);
                Fx.burst(level, ModParticles.GLOW.get(), at.add(0.0, 0.8, 0.0), 24, STORM, 0.8F, 16, 0.35);
                SkillFx.debris(level, at, 24);
                FxWorld.shake(at, 16, 1.7F);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    /** 星降り・流星群の追加の流れ星（空から、狙った所のまわりへ）。 */
    static void extraMeteors(ClientLevel level, Vec3 to, float radius, int delay, int count, int color) {
        RandomSource random = level.random;
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double r = Math.sqrt(random.nextDouble()) * Math.max(1.0, radius);
            Vec3 land = to.add(Math.cos(angle) * r, 0.2, Math.sin(angle) * r);
            Vec3 sky = land.add(6.0 + random.nextDouble() * 3.0, 22.0 + random.nextDouble() * 8.0, -3.0 + random.nextDouble() * 6.0);
            int travel = Math.max(2, delay - i % 5);
            FxWorld.add(new FxWorld.Meteor(sky, land, travel, 0.35F + random.nextFloat() * 0.25F, color, () -> {
                FxWorld.add(new FxWorld.Shockwave(land, 0.1F, 1.3F, 8, color, 0.5F, 0.8F));
                Fx.burst(level, ModParticles.STAR.get(), land, 5, GOLD_LIGHT, 0.3F, 14, 0.25);
            }));
        }
    }

    /** 0〜1 に収めた値（演出の強さ）。 */
    static float clamp01(float value) {
        return Mth.clamp(value, 0.0F, 1.0F);
    }
}
