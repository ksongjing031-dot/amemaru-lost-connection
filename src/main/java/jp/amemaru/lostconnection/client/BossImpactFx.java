package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.client.fx.Fx;
import jp.amemaru.lostconnection.client.fx.FxShapes;
import jp.amemaru.lostconnection.client.fx.FxTextures;
import jp.amemaru.lostconnection.client.fx.FxWorld;
import jp.amemaru.lostconnection.client.fx.FxWorld.Anchor;
import jp.amemaru.lostconnection.core.registry.ModParticles;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.network.s2c.BossImpactS2C;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

/**
 * ボスの技が当たった瞬間の演出（11月27日のご指示「ボスの攻撃エフェクトがほぼ存在しない、攻撃範囲が見えるだけなので、ボス特有の
 * 攻撃時にプレイヤーがスキルを使った時のようなエフェクトを追加する」【補完】）。
 *
 * <p>予兆と同じ形に、ボスごとの色と材質で出す（プレイヤーのスキルと同じ {@code FxWorld} の部品）：</p>
 * <ul>
 *   <li>扇（薙ぎ払い・爪など）：扇いっぱいを、2本の斬撃が走る</li>
 *   <li>線（突進・光線・水の大砲・氷柱など）：地割れが走り、材質によって、とげ（土・木・石・氷・鏡）か、光の帯（水・音）が立つ</li>
 *   <li>円（踏みつけ・着地・叩きつけなど）：衝撃波と、とげか光の柱。中心に光</li>
 *   <li>形のない技：ボスのまわりに、光と小さな衝撃波</li>
 * </ul>
 * 大きな一撃（半径・長さが6ブロック以上、固有のギミックをしくじったとき）は、近くの人の画面を少し揺らす（設定で止められる）。
 */
public final class BossImpactFx {
    /** 材質：とげを出すか、光の柱・帯を出すか。 */
    private enum Material { EARTH, WOOD, WATER, SOUND, STONE, ICE, PRISM }

    /** ボスごとの色（主・強い・明るい）と材質。 */
    private record Theme(int main, int accent, int light, Material material) {
        boolean spikes() {
            return material == Material.EARTH || material == Material.WOOD || material == Material.STONE || material == Material.ICE
                    || material == Material.PRISM;
        }
    }

    private static final Theme DEFAULT = new Theme(0xC9B79C, 0xF0D9A8, 0xFFF6E0, Material.STONE);
    private static final Map<String, Theme> THEMES = Map.ofEntries(
            Map.entry("veldhorn", new Theme(0x8B6B3E, 0xE2B65A, 0xF6E3B0, Material.EARTH)),
            Map.entry("old_ward", new Theme(0x5E7F3A, 0x8FE07A, 0xD8FFC8, Material.WOOD)),
            Map.entry("hydram", new Theme(0x2E7FB8, 0x5FC6F2, 0xDFF6FF, Material.WATER)),
            Map.entry("cantare", new Theme(0xB58CFF, 0xF2C94C, 0xFFF6D8, Material.SOUND)),
            Map.entry("ancient_guardian", new Theme(0x8E8A80, 0x4FCC9E, 0xD3FFEE, Material.STONE)),
            Map.entry("ordo", new Theme(0x7FC8F0, 0xBFEFFF, 0xFFFFFF, Material.ICE)),
            Map.entry("reflecta", new Theme(0x9A7CF0, 0xC9A8FF, 0xF0F4FF, Material.PRISM)),
            Map.entry("mune", new Theme(0x2E6E9E, 0x7FDDE8, 0xA8F7FF, Material.WATER)),
            // 11月28日：9階の近衛長（氷の槍と、近衛の青）
            Map.entry("valgrim", new Theme(0x3C5A9E, 0x9CC8FF, 0xEAF4FF, Material.ICE)),
            // 11月30日：10階の女王（氷と、オーロラの紫）
            Map.entry("forgotten_queen", new Theme(0x6C8EB4, 0xC6B4EA, 0xF2F8FC, Material.ICE)),
            // 11月30日：11階の掘削機兵（溶岩の赤橙と、真鍮の火花）
            Map.entry("grand_borer", new Theme(0x8A3A14, 0xFF8A3A, 0xFFE2A0, Material.EARTH)),
            // 12月1日：12階の炉心の巨人（溶けた鉄と、金床の火花）
            Map.entry("forgeheart", new Theme(0x5A2A14, 0xFF7A2A, 0xFFE6B0, Material.EARTH)),
            // 12月1日：13階の記録管理機（光の板と、レンズの青）
            Map.entry("archivist", new Theme(0x1E4C80, 0x7EC8FF, 0xE6F4FF, Material.PRISM)),
            // 12月1日：14階の同期体の集合（残響の白と、同期の青）
            Map.entry("chorus", new Theme(0x2A3A5A, 0x9AD8FF, 0xF6FAFF, Material.PRISM)),
            Map.entry("executor", new Theme(0x1A1A20, 0xF4F6FA, 0x8EEADF, Material.PRISM)),
            // 12月6日：16階の天門の双翼（白金の羽根と、空の青）
            Map.entry("heaven_wing", new Theme(0x8A6A2A, 0xFFE6A8, 0xEAF6FF, Material.PRISM)),
            // 12月6日：17階の庭守りの人形ハナモリ（花びらの桃色と、葉の緑）
            Map.entry("hanamori", new Theme(0x5A7A3A, 0xFFB6D6, 0xFFF0F6, Material.WOOD)),
            // 12月7日：18階の問いかけの像（金の光と、大理石の白）
            Map.entry("inquirer", new Theme(0x8A6A2A, 0xFFE9A8, 0xF6F4EE, Material.PRISM)),
            // 12月7日：19階の4つの門の番人（それぞれの門の色と、リンク・コアの水色の光）
            Map.entry("sever_keeper", new Theme(0x5A1A18, 0xE0604E, 0x8EE8FF, Material.STONE)),
            Map.entry("oblivion_keeper", new Theme(0x6A6E76, 0xF0F1F3, 0x8EE8FF, Material.PRISM)),
            Map.entry("silence_keeper", new Theme(0x24345E, 0x6A8CD2, 0x8EE8FF, Material.PRISM)),
            Map.entry("null_keeper", new Theme(0x2E2E36, 0x9898A2, 0x8EE8FF, Material.STONE)),
            // 12月9日：20階の NULL の投影体（それぞれの環の色）と NULL（白い虚空）
            Map.entry("sever_projection", new Theme(0x5A1A18, 0xE0604E, 0xF4F6FA, Material.PRISM)),
            Map.entry("oblivion_projection", new Theme(0x6A6E76, 0xF0F1F3, 0xF4F6FA, Material.PRISM)),
            Map.entry("silence_projection", new Theme(0x24345E, 0x6A8CD2, 0xF4F6FA, Material.PRISM)),
            Map.entry("zero_projection", new Theme(0x2E2E36, 0x9898A2, 0xF4F6FA, Material.PRISM)),
            Map.entry("null_body", new Theme(0x9A9AA6, 0xF4F6FA, 0xFFFFFF, Material.PRISM)));

    /** 固有のギミックをしくじったときの、大きな一撃（衝撃を大きく）。 */
    private static final java.util.Set<String> BIG = java.util.Set.of("veldhorn:earth_roar", "hydram:flood", "cantare:echo",
            "ancient_guardian:judge", "ancient_guardian:sever", "ordo:gaze", "mune:wave", "valgrim:march",
            "forgotten_queen:oblivion", "grand_borer:meltdown", "forgeheart:meltdown", "archivist:purge",
            "chorus:sync", "hanamori:wither", "inquirer:judge");

    private BossImpactFx() {
    }

    public static void play(BossImpactS2C message) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        if ("null_body".equals(message.boss())) {
            // 12月9日のご要望「NULLの攻撃が少し見ずらい」「地味」：白い虚空では、光を足し合わせる演出は白に溶ける。NULL の技は、
            // 墨の黒・切れた糸の紅・光輪の金で、技ごとに形のちがう演出を出す（NullFx）
            NullFx.play(minecraft.level, message);
            return;
        }
        Theme theme = THEMES.getOrDefault(message.boss(), DEFAULT);
        boolean big = BIG.contains(message.boss() + ":" + message.skill());
        Vec3 at = message.at();
        float size = Math.max(1.0F, message.size());
        if ("nova".equals(message.skill())) {
            // 11月28日：全員を狙う大技。部屋いっぱいに衝撃波が2重に広がる（打たれた人の所には、別に小さな一撃が出る）
            nova(at, size, theme);
            signature(minecraft.level, message.boss(), at, Math.min(size, 10.0F), message.yaw(), message.shape(), theme, true);
            return;
        }
        switch (message.shape()) {
            case AmemaruMob.TELEGRAPH_CONE -> cone(at, message.yaw(), size, message.arg(), theme);
            case AmemaruMob.TELEGRAPH_LINE -> line(at, message.yaw(), size, message.arg(), theme, big);
            case AmemaruMob.TELEGRAPH_CIRCLE -> circle(at, size, theme, big);
            default -> burst(message.entityId(), at, size, theme, big);
        }
        signature(minecraft.level, message.boss(), at, size, message.yaw(), message.shape(), theme, big);
        if (message.boss().endsWith("_projection")) {
            // 12月9日：NULL の投影体（四つの環の白い床）：白い光は白い床に溶けるので、墨の下敷きを重ねる
            NullFx.underlay(minecraft.level, message);
        }
        if (big || size >= 6.0F) {
            FxWorld.shake(at, big ? 14 : 8, big ? 0.9F : 0.45F);
        }
    }

    /**
     * 12月9日のご要望「エフェクトの使いまわしで色しか変わらない。ボスにも、もっと違うエフェクトを」【補完】：ボスごとの形の
     * ちがう一撃を、上の形（扇・線・円）に重ねる。土の主は石と土けむり、森の主は地面からの根、水の主は渦と泡、祈りの残響は
     * 何重もの音の波紋と昇る紋字、守護者は立ちのぼる紋字の輪、村長は割れる氷と雪の渦、鏡像獣は鏡のかけらと星、湖主は静かな
     * 波紋、近衛長は飛ぶ氷の三日月、女王は舞う忘却の白い片、掘削機兵は渦と火花、炉心の巨人は燃えさしと煙、記録管理機は紋字の
     * 輪とページ、同期体は重なる波紋と光、執行者は白い三日月と黒い手、双翼は羽根の渦、ハナモリは花びらと茨、問いかけの像は
     * 金の紋字の輪と星、19階の門番と20階の投影体はそれぞれの環の形、NULL は白い虚空のかけらと紋字の輪。
     */
    private static void signature(net.minecraft.client.multiplayer.ClientLevel level, String boss, Vec3 at, float size, float yaw, int shape,
                                  Theme theme, boolean big) {
        if (level == null) {
            return;
        }
        float s = Mth.clamp(size, 1.5F, 12.0F);
        Vec3 front = shape == AmemaruMob.TELEGRAPH_LINE || shape == AmemaruMob.TELEGRAPH_CONE
                ? at.add(-Math.sin(Math.toRadians(yaw)) * s * 0.5, 0.0, Math.cos(Math.toRadians(yaw)) * s * 0.5) : at;
        long seed = (long) (at.x * 31 + at.z * 17) + boss.hashCode();
        switch (boss) {
            case "veldhorn" -> {
                FxShapes.debris(level, front, s * 0.6F, big ? 24 : 14, 0x8B6B3E, 0x9C8A6A);
                if (shape == AmemaruMob.TELEGRAPH_CONE) {
                    FxWorld.add(new FxShapes.ClawMarks(Anchor.at(front.add(0.0, 1.2, 0.0)), yaw, 2.6F, theme.accent(), 14, -20.0F));
                }
            }
            case "old_ward" -> {
                FxWorld.add(new FxShapes.Tendrils(front, s * 0.55F, big ? 3.2F : 2.2F, big ? 10 : 6, 0x3E5A26, big ? 34 : 24, seed));
                FxShapes.swirlParticles(level, ModParticles.PETAL.get(), front, s * 0.5F, 2.0F, 10, 0x8FE07A, 0xC8F09A, 0.14F, 30);
            }
            case "hydram" -> {
                FxWorld.add(new FxShapes.Vortex(Anchor.at(front), Math.min(3.0F, s * 0.35F), big ? 4.5F : 3.0F, theme.accent(), 22, 3, 0.35F));
                Fx.fountain(level, ModParticles.BUBBLE.get(), front, big ? 18 : 10, theme.light(), 0.16F, 24, 0.18, 0.08);
            }
            case "cantare" -> {
                FxShapes.ripple(at, s, 3, 4, theme.main(), theme.accent(), 0.5F);
                FxShapes.swirlParticles(level, ModParticles.RUNE.get(), at, s * 0.4F, 2.4F, 8, theme.accent(), theme.light(), 0.22F, 26);
            }
            case "ancient_guardian" -> {
                FxWorld.add(new FxShapes.RuneRing(Anchor.at(front), Math.min(3.5F, s * 0.45F), 0.6F, theme.accent(), 26, 3, 0.04F));
                FxShapes.debris(level, front, s * 0.4F, 10, 0x8E8A80, 0xB8B2A6);
            }
            case "ordo" -> {
                FxShapes.shatter(level, front.add(0.0, 1.0, 0.0), big ? 22 : 12, theme.main(), theme.light(), 0.3F);
                FxShapes.swirlParticles(level, ModParticles.SNOW.get(), front, s * 0.6F, 2.6F, 14, 0xFFFFFF, theme.accent(), 0.12F, 34);
            }
            case "reflecta" -> {
                FxShapes.shatter(level, front.add(0.0, 1.2, 0.0), big ? 24 : 14, theme.accent(), theme.light(), 0.34F);
                for (int i = 0; i < 4; i++) {
                    Vec3 p = front.add((level.random.nextDouble() - 0.5) * s, 1.0 + level.random.nextDouble() * 1.6,
                            (level.random.nextDouble() - 0.5) * s);
                    FxWorld.add(new FxWorld.Flare(Anchor.at(p), 1.0F, theme.light(), 8 + i * 2, FxTextures.STAR, 0.3F, 2));
                }
            }
            case "mune" -> {
                FxShapes.ripple(at, s * 1.1F, 3, 6, theme.main(), theme.accent(), 0.0F);
                Fx.fountain(level, ModParticles.BUBBLE.get(), at, 8, theme.light(), 0.14F, 26, 0.1, 0.2);
            }
            case "valgrim" -> {
                FxWorld.add(new FxShapes.Crescent(at.add(0.0, 1.0, 0.0), yaw, Math.max(4.0F, s), Math.min(4.0F, s * 0.6F), 0.0F, theme.accent(), 8));
                FxShapes.shatter(level, front.add(0.0, 0.8, 0.0), 8, theme.main(), theme.light(), 0.22F);
            }
            case "forgotten_queen" -> {
                FxShapes.swirlParticles(level, ModParticles.FEATHER.get(), front, s * 0.6F, 3.0F, 16, 0xF2F8FC, theme.accent(), 0.16F, 40);
                FxWorld.add(new FxShapes.RuneRing(Anchor.at(front), Math.min(3.5F, s * 0.45F), 0.5F, theme.accent(), 24, 2, 0.05F));
            }
            case "grand_borer" -> {
                FxWorld.add(new FxShapes.Vortex(Anchor.at(front), Math.min(2.6F, s * 0.3F), 2.6F, theme.accent(), 18, 2, 0.6F));
                Fx.fountain(level, ModParticles.SPARK.get(), front, big ? 26 : 14, theme.light(), 0.12F, 18, 0.3, 0.18);
                FxShapes.debris(level, front, s * 0.4F, 10, 0x6A4A30, 0x8A7A68);
            }
            case "forgeheart" -> {
                Fx.fountain(level, ModParticles.SPARK.get(), front, big ? 30 : 16, theme.accent(), 0.14F, 22, 0.34, 0.22);
                Fx.fountain(level, ModParticles.SMOKE.get(), front, 6, 0x3A3030, 0.8F, 30, 0.06, 0.1);
                FxWorld.add(new FxWorld.Flare(Anchor.at(front.add(0.0, 0.6, 0.0)), 2.4F, theme.accent(), 10, FxTextures.GLOW, 0.0F, 2));
            }
            case "archivist" -> {
                FxWorld.add(new FxShapes.RuneRing(Anchor.at(front), Math.min(3.5F, s * 0.45F), 0.55F, theme.accent(), 24, 3, 0.05F));
                FxShapes.swirlParticles(level, ModParticles.RUNE.get(), front, s * 0.5F, 2.6F, 12, theme.accent(), theme.light(), 0.2F, 28);
            }
            case "chorus" -> {
                FxShapes.ripple(at, s, 2, 3, theme.accent(), theme.light(), 0.8F);
                FxShapes.ripple(at.add(0.6, 0.0, 0.6), s * 0.8F, 2, 3, theme.light(), theme.accent(), 0.5F);
                FxWorld.add(new FxShapes.ImpactStar(Anchor.at(front.add(0.0, 1.2, 0.0)), 3.0F, theme.accent(), 10, 0.3F));
            }
            case "executor" -> {
                FxWorld.add(new FxShapes.Crescent(at.add(0.0, 1.1, 0.0), yaw, Math.max(4.0F, s), Math.min(4.5F, s * 0.7F), 12.0F, theme.accent(), 8));
                FxWorld.add(new FxShapes.Tendrils(front, s * 0.5F, 2.4F, big ? 9 : 6, 0x15151A, 24, seed));
            }
            case "heaven_wing" -> {
                FxWorld.add(new FxShapes.Vortex(Anchor.at(front), Math.min(3.0F, s * 0.35F), 3.6F, theme.light(), 22, 2, 0.4F));
                FxShapes.swirlParticles(level, ModParticles.FEATHER.get(), front, s * 0.6F, 3.0F, 14, 0xFFFFFF, theme.accent(), 0.2F, 36);
            }
            case "hanamori" -> {
                FxShapes.swirlParticles(level, ModParticles.PETAL.get(), front, s * 0.6F, 2.6F, 18, theme.accent(), theme.light(), 0.16F, 34);
                FxWorld.add(new FxShapes.Tendrils(front, s * 0.45F, 1.8F, 5, 0x2E4A22, 22, seed));
            }
            case "inquirer" -> {
                FxWorld.add(new FxShapes.RuneRing(Anchor.at(front), Math.min(3.5F, s * 0.45F), 0.6F, theme.accent(), 26, 2, 0.04F));
                FxShapes.shatter(level, front.add(0.0, 1.4, 0.0), 10, theme.accent(), theme.light(), 0.24F);
            }
            case "sever_keeper", "sever_projection" -> FxWorld.add(new FxShapes.Crescent(at.add(0.0, 1.0, 0.0), yaw, Math.max(4.0F, s),
                    Math.min(4.0F, s * 0.6F), -10.0F, theme.accent(), 8));
            case "oblivion_keeper", "oblivion_projection" -> FxShapes.swirlParticles(level, ModParticles.SNOW.get(), front, s * 0.6F, 2.8F,
                    16, 0xF0F1F3, 0xB8BCC6, 0.14F, 36);
            case "silence_keeper", "silence_projection" -> FxShapes.ripple(at, s, 3, 5, theme.accent(), theme.main(), 0.0F);
            case "null_keeper", "zero_projection" -> {
                FxWorld.add(new FxShapes.Tendrils(front, s * 0.5F, 2.2F, 6, 0x1E1E24, 24, seed));
                FxShapes.shatter(level, front.add(0.0, 1.0, 0.0), 8, theme.accent(), 0xFFFFFF, 0.2F);
            }
            case "null_body" -> {
                FxShapes.shatter(level, front.add(0.0, 1.2, 0.0), big ? 24 : 14, 0xFFFFFF, theme.main(), 0.34F);
                FxWorld.add(new FxShapes.RuneRing(Anchor.at(front), Math.min(4.0F, s * 0.5F), 0.6F, 0xFFFFFF, 26, 3, 0.05F));
            }
            default -> {
            }
        }
    }

    /** 全員を狙う大技（11月28日）：真ん中に光、部屋いっぱいに衝撃波が2重に広がり、画面が揺れる。 */
    private static void nova(Vec3 at, float radius, Theme theme) {
        FxWorld.add(new FxWorld.Flare(Anchor.at(at.add(0.0, 1.2, 0.0)), 6.0F, theme.light(), 16, FxTextures.GLOW, 0.0F, 3));
        FxWorld.add(new FxWorld.Shockwave(at, 1.0F, radius, 30, theme.accent(), 2.8F, 0.75F));
        FxWorld.later(5, () -> FxWorld.add(new FxWorld.Shockwave(at, 1.0F, radius * 0.85F, 26, theme.main(), 1.8F, 0.6F)));
        FxWorld.shake(at, 16, 1.0F);
    }

    /** 扇：扇いっぱいを、2本の斬撃が走る（外は強い色、内は明るい色）。 */
    private static void cone(Vec3 at, float yaw, float radius, float angle, Theme theme) {
        float half = (angle <= 0.0F ? 120.0F : angle) / 2.0F;
        Vec3 center = at.add(0.0, 1.0, 0.0);
        FxWorld.add(new FxWorld.Slash(Anchor.at(center), yaw, 6.0F, radius * 0.95F, 1.4F, -half, half, 10, 4, theme.accent()));
        FxWorld.add(new FxWorld.Slash(Anchor.at(center.add(0.0, 0.35, 0.0)), yaw, -8.0F, radius * 0.7F, 0.9F, -half * 0.9F, half * 0.9F,
                9, 3, theme.light()));
        if (theme.spikes()) {
            // 扇のふちに、小さなとげが並ぶ
            double rad = Math.toRadians(yaw);
            for (int i = 0; i <= 4; i++) {
                double a = rad + Math.toRadians(-half + half * 2.0 * i / 4.0);
                Vec3 spot = at.add(-Math.sin(a) * radius * 0.85, 0.0, Math.cos(a) * radius * 0.85);
                FxWorld.add(new FxWorld.Spikes(spot, 0.6F, 3, 1.1F, theme.main(), 18, (long) (spot.x * 31 + spot.z * 17)));
            }
        } else {
            FxWorld.add(new FxWorld.Shockwave(at, 0.6F, radius, 12, theme.accent(), 0.6F, 0.55F));
        }
    }

    /** 線：地割れが走り、とげか光の帯が立つ。 */
    private static void line(Vec3 at, float yaw, float length, float width, Theme theme, boolean big) {
        double rad = Math.toRadians(yaw);
        Vec3 dir = new Vec3(-Math.sin(rad), 0.0, Math.cos(rad));
        Vec3 to = at.add(dir.scale(length));
        float w = Math.max(1.2F, width <= 0.0F ? 2.0F : width);
        FxWorld.add(new FxWorld.GroundCut(at, to, w, theme.main(), big ? 40 : 26, 4));
        if (theme.spikes()) {
            int steps = Math.max(2, Math.round(length / 2.0F));
            for (int i = 1; i <= steps; i++) {
                Vec3 spot = at.add(dir.scale(length * i / (double) steps));
                int delay = i;
                FxWorld.later(delay, () -> FxWorld.add(new FxWorld.Spikes(spot, w * 0.45F, 4, big ? 2.2F : 1.5F, theme.main(), 20,
                        (long) (spot.x * 13 + spot.z * 7))));
            }
        } else {
            FxWorld.add(new FxWorld.Beam(Anchor.at(at.add(0.0, 1.0, 0.0)), Anchor.at(to.add(0.0, 1.0, 0.0)), w * 0.6F, FxTextures.BEAM,
                    theme.accent(), 14, 2.0F, 0.6F));
        }
        FxWorld.add(new FxWorld.Shockwave(to, 0.4F, w * 1.4F, 12, theme.light(), 0.8F, 0.7F));
    }

    /** 円：衝撃波と、とげか光の柱。中心に光。 */
    private static void circle(Vec3 at, float radius, Theme theme, boolean big) {
        FxWorld.add(new FxWorld.Shockwave(at, 0.5F, radius, big ? 26 : 16, theme.accent(), big ? 2.4F : 1.2F, 0.85F));
        FxWorld.add(new FxWorld.Flare(Anchor.at(at.add(0.0, 0.8, 0.0)), Math.min(4.0F, radius * 0.6F), theme.light(), 12, FxTextures.GLOW,
                0.0F, 2));
        if (theme.spikes()) {
            int count = Math.min(48, 8 + Math.round(radius * 3.0F));
            FxWorld.add(new FxWorld.Spikes(at, radius * 0.8F, count, big ? 2.6F : 1.6F, theme.main(), big ? 36 : 22,
                    (long) (at.x * 7 + at.z * 3)));
        } else {
            FxWorld.add(new FxWorld.Pillar(Anchor.at(at), Math.max(0.6F, radius * 0.45F), big ? 10.0F : 6.0F, theme.accent(),
                    big ? 26 : 18));
            if (theme.material() == Material.SOUND) {
                // 音：少し遅れて、もう2つの輪が広がる
                FxWorld.later(4, () -> FxWorld.add(new FxWorld.Shockwave(at, 0.5F, radius * 1.15F, 14, theme.main(), 0.6F, 0.7F)));
                FxWorld.later(8, () -> FxWorld.add(new FxWorld.Shockwave(at, 0.5F, radius * 1.3F, 14, theme.light(), 0.4F, 0.6F)));
            }
        }
        if (big) {
            FxWorld.add(new FxWorld.Shockwave(at, 1.0F, radius * 1.25F, 34, theme.main(), 3.2F, 0.6F));
        }
    }

    /** 形のない技：ボスのまわりに、光と小さな衝撃波。 */
    private static void burst(int entityId, Vec3 at, float size, Theme theme, boolean big) {
        FxWorld.add(new FxWorld.Flare(Anchor.center(entityId, Vec3.ZERO), big ? 4.0F : 2.4F, theme.light(), 14, FxTextures.GLOW, 0.0F, 3));
        FxWorld.add(new FxWorld.Shockwave(at, 0.5F, Math.max(4.0F, size), big ? 24 : 14, theme.accent(), big ? 2.0F : 0.8F, 0.75F));
    }
}
