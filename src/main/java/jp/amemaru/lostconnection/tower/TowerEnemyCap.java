package jp.amemaru.lostconnection.tower;

import jp.amemaru.lostconnection.admin.perf.PerfStress;
import jp.amemaru.lostconnection.core.config.ServerConfig;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.boss.AmemaruBoss;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;

/**
 * 12月12日（Phase 9 その1）：塔の敵の総数の上限【補完】（Phase 0-B 11章「敵の数：階ごと・区画ごとに、同時に出る数の上限を
 * JSONで決める」に、塔全体の上限を足す）。
 *
 * <p>湧く所ごとの上限（{@code max}）は階の JSON のまま。人が多くの階に散らばっても、塔の中の、このModの敵（ボス・負荷のテストの
 * 敵を除く）が設定 {@code maxTowerEnemies}（初期300）より多い間は、階の湧く所から新しく湧かない（いる敵はそのまま）。
 * ボスの部屋・名のある魔物・道中のできごとの敵は、これまでどおり出る。</p>
 */
public final class TowerEnemyCap {
    @Nullable
    private static ServerLevel countedLevel;
    private static long countedAt = Long.MIN_VALUE;
    private static int counted;
    private static long blocked;

    private TowerEnemyCap() {
    }

    /** 上限（0 なら上限なし）。 */
    public static int cap() {
        return ServerConfig.value(ServerConfig.MAX_TOWER_ENEMIES);
    }

    /** その世界の、このModの敵（ボス・負荷のテストの敵を除く）の数（同じ tick の中では数え直さない）。 */
    public static int count(ServerLevel level) {
        long now = level.getGameTime();
        if (level != countedLevel || now != countedAt) {
            int total = 0;
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof AmemaruMob mob && mob.isAlive() && !(mob instanceof AmemaruBoss) && !PerfStress.isStress(mob)) {
                    total++;
                }
            }
            counted = total;
            countedLevel = level;
            countedAt = now;
        }
        return counted;
    }

    /** いま {@code alive} 体いるとき、{@code wanted} 体のうち湧かせてよい数（{@code cap} が 0 以下なら上限なし）。 */
    public static int allowance(int alive, int cap, int wanted) {
        if (cap <= 0) {
            return Math.max(0, wanted);
        }
        return Math.max(0, Math.min(wanted, cap - alive));
    }

    /** 湧かせた数を、同じ tick の数に足す。 */
    static void noteSpawned(ServerLevel level, int amount) {
        if (level == countedLevel && level.getGameTime() == countedAt) {
            counted += amount;
        }
    }

    /** 上限で湧かせなかった回数を数える。 */
    static void noteBlocked() {
        blocked++;
    }

    /** 上限で湧かせなかった回数（サーバーが動き始めてから）。 */
    public static long blocked() {
        return blocked;
    }

    /** GameTest 用：数え直させる。 */
    public static void forgetForTest() {
        countedLevel = null;
        countedAt = Long.MIN_VALUE;
    }
}
