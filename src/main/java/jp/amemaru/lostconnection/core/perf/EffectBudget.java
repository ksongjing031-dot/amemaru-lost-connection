package jp.amemaru.lostconnection.core.perf;

import jp.amemaru.lostconnection.core.config.ClientConfig;

/**
 * 12月12日（Phase 9 その2）：粒の上限（Phase 0-B 11章「描画：パーティクルと大きな演出はクライアントで作り、量に上限を設ける」）【補完】。
 *
 * <p>1tickに出せる粒の数（演出の量の {@code budget}）と、粒を出す割合（{@code scale}）を数える。クライアントの粒は、すべて
 * {@code client.fx.FxBudget} を通してここで数える。クライアントのクラスを使わないので、GameTest でも確かめられる。
 * 描くスレッドだけで使う。</p>
 */
public final class EffectBudget {
    private static long tick = Long.MIN_VALUE;
    private static int spent;
    private static long dropped;
    private static long thinned;

    private EffectBudget() {
    }

    /**
     * tick {@code now} に粒を1つ出してよいか。新しい tick になったら数え直す。上限に届いていたら出さない（落とした数に足す）。
     * 割合が1より小さいときは、{@code roll}（0〜1の乱数）が割合より小さいときだけ出す。
     */
    public static boolean allow(long now, ClientConfig.EffectsAmount amount, double roll) {
        if (now != tick) {
            tick = now;
            spent = 0;
        }
        if (spent >= amount.budget()) {
            dropped++;
            return false;
        }
        if (amount.scale() < 1.0 && roll >= amount.scale()) {
            thinned++;
            return false;
        }
        spent++;
        return true;
    }

    /** いまの tick に出した粒の数。 */
    public static int spent() {
        return spent;
    }

    /** 上限で出さなかった粒の数（起動してから）。 */
    public static long dropped() {
        return dropped;
    }

    /** 割合で減らした粒の数（起動してから）。 */
    public static long thinned() {
        return thinned;
    }

    /** GameTest 用：数え直す。 */
    public static void resetForTest() {
        tick = Long.MIN_VALUE;
        spent = 0;
        dropped = 0L;
        thinned = 0L;
    }
}
