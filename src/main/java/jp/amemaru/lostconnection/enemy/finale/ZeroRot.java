package jp.amemaru.lostconnection.enemy.finale;

import jp.amemaru.lostconnection.core.registry.ModEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;

/**
 * 「零化」の重なり（12月10日のご指示「NULLは今までとは違うハラハラするような戦いにする」【補完】）。
 *
 * <p>NULL の技に当たるたびに、ひとつ重なる（{@link #MAX} まで。当たるたびに {@link #SECONDS} 秒に戻り、しばらく当たらなければ
 * 消える）。重なりひとつにつき、NULL から受けるダメージ +{@link #TAKEN_PER}、受ける回復 −{@link #HEAL_PER}。避けそこねるほど、
 * 次の一撃が重くなり、癒しも届きにくくなる。NULL の「零の刻」を金の結び目の中で受けきると、重なりはほどける（結び目の外で受けると、
 * {@code stacks} だけ重なる）。状態は {@link ModEffects#ZERO_ROT}（強さ＝重なりの数 − 1）。</p>
 */
public final class ZeroRot {
    /** 重なりの上限。 */
    public static final int MAX = 5;
    /** 最後に当たってから、消えるまでの秒。 */
    public static final int SECONDS = 15;
    /** 重なりひとつの、NULL から受けるダメージの増え（割合）。 */
    public static final double TAKEN_PER = 0.06;
    /** 重なりひとつの、受ける回復の減り（割合）。 */
    public static final double HEAL_PER = 0.08;

    private ZeroRot() {
    }

    /** 重なりの数（0〜{@link #MAX}）。 */
    public static int stacks(@Nullable LivingEntity entity) {
        if (entity == null) {
            return 0;
        }
        MobEffectInstance effect = entity.getEffect(ModEffects.ZERO_ROT.get());
        return effect == null ? 0 : Math.min(MAX, effect.getAmplifier() + 1);
    }

    /** {@code count} だけ重ねる（{@link #SECONDS} 秒に戻す）。重ねたあとの数。 */
    public static int add(ServerPlayer player, int count) {
        int now = Math.min(MAX, stacks(player) + Math.max(0, count));
        if (now <= 0) {
            return 0;
        }
        player.removeEffect(ModEffects.ZERO_ROT.get());
        player.addEffect(new MobEffectInstance(ModEffects.ZERO_ROT.get(), SECONDS * 20, now - 1, false, false, true));
        return now;
    }

    /** 重なりをほどく。ほどけたら true。 */
    public static boolean clear(ServerPlayer player) {
        return player.removeEffect(ModEffects.ZERO_ROT.get());
    }

    /** NULL から受けるダメージの倍率。 */
    public static double takenMultiplier(@Nullable LivingEntity entity) {
        return 1.0 + TAKEN_PER * stacks(entity);
    }

    /** 受ける回復の倍率。 */
    public static double healMultiplier(@Nullable LivingEntity entity) {
        return Math.max(0.0, 1.0 - HEAL_PER * stacks(entity));
    }
}
