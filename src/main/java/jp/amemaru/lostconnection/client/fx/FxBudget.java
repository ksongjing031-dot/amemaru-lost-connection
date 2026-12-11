package jp.amemaru.lostconnection.client.fx;

import jp.amemaru.lostconnection.core.config.ClientConfig;
import jp.amemaru.lostconnection.core.perf.EffectBudget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/**
 * 12月12日（Phase 9 その2）：このModのクライアントの粒は、すべてここを通して出す（{@link EffectBudget}。設定の「演出の量」）。
 *
 * <p>多い・ふつうはこれまでの見た目のまま、1tickに出す粒の数だけを抑える（たくさんの人が技を重ねたとき）。少ないは、粒を4割に
 * 減らす。大きな演出（{@link FxWorld}）の数の上限も、演出の量で変わる。</p>
 */
public final class FxBudget {
    private static final RandomSource RANDOM = RandomSource.create();

    private FxBudget() {
    }

    /** 粒を1つ出してよいか。 */
    public static boolean allow() {
        return EffectBudget.allow(tick(), ClientConfig.effectsAmount(), RANDOM.nextDouble());
    }

    /** 上限と割合を見て、粒を1つ出す（{@code level.addParticle} の代わり）。 */
    public static void add(Level level, ParticleOptions options, double x, double y, double z, double dx, double dy, double dz) {
        if (allow()) {
            level.addParticle(options, x, y, z, dx, dy, dz);
        }
    }

    /** 同時に出せる大きな演出の数。 */
    public static int visualsLimit() {
        return ClientConfig.effectsAmount().visuals();
    }

    private static long tick() {
        ClientLevel level = Minecraft.getInstance().level;
        return level == null ? 0L : level.getGameTime();
    }
}
