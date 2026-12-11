package jp.amemaru.lostconnection.tower;

import jp.amemaru.lostconnection.AmemaruMod;

/**
 * ボス戦のかんたんモード（12月9日のご要望「一人ではボスを倒した時のテストができないので、ボス戦を簡単に攻略できるようにする」）
 * 【補完】。確かめ用。管理者が {@code /amemaru admin boss easy on} で入れ、{@code off} で切る。保存しない（サーバーを止めると
 * 切れる。ふだんの遊びに残らないように）。
 *
 * <p>入っている間に始まったボス戦では：</p>
 * <ul>
 *   <li>ボスのHPが {@link #HP} 倍（5%）。20階の最終決戦では、四つの環の投影体と NULL の共有HP</li>
 *   <li>ボスの攻撃が {@link #ATTACK} 倍（20%）</li>
 *   <li>怒らない（長引いたときの強化がない）</li>
 *   <li>倒れない仕掛けも止める：5階の古代守護者（参加者がみな集まるまで倒れない）と、6階の村長の残響オルド（記憶の結晶を3つ
 *       受け取るまで、HPが1割より減らない）</li>
 * </ul>
 * <p>技の出し方・仕掛け・倒したあと（ドロップ・初撃破の知らせ・物語・出口の円・次の階）は、ふだんのまま。始まっている戦いは
 * 変わらないので、入れたあとに戦いを始める（{@code /amemaru admin boss respawn <階>} で出し直すと確か）。</p>
 */
public final class BossEasy {
    /** ボスのHPの倍率。 */
    public static final double HP = 0.05;
    /** ボスの攻撃の倍率。 */
    public static final double ATTACK = 0.2;

    private static volatile boolean on;

    private BossEasy() {
    }

    /** かんたんモードが入っているか。 */
    public static boolean on() {
        return on;
    }

    /** 入れる・切る（管理者のコマンド・自動テスト）。 */
    public static void set(boolean value) {
        if (on != value) {
            AmemaruMod.LOGGER.info("[amemaru] Boss easy mode {}", value ? "on" : "off");
        }
        on = value;
    }

    /** ボスのHPにかける倍率（入っていなければ1）。 */
    public static double hp() {
        return on ? HP : 1.0;
    }

    /** ボスの攻撃にかける倍率（入っていなければ1）。 */
    public static double attack() {
        return on ? ATTACK : 1.0;
    }
}
