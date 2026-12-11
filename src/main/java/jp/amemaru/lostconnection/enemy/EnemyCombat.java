package jp.amemaru.lostconnection.enemy;

import jp.amemaru.lostconnection.core.config.ServerConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * このModの敵がプレイヤーに与えるダメージ。
 *
 * <p>ダメージの元は「敵の攻撃のステータス × 技の倍率 × ばらつき」。防御での軽減・挑発の極意・盾結び・障壁などは、
 * バニラの魔物と同じく {@code CombatService} がかける（バニラの「体力の値 × 倍率」の代わりに、この値を使う）。</p>
 */
public final class EnemyCombat {
    @Nullable
    private static UUID pendingPlayer;
    private static double pendingPower = -1.0;
    /** 11月28日：いまの攻撃が、守りのいくらを通り抜けるか（0〜1。9階の書架霊の魔法の頁）。 */
    private static double pendingPierce = 0.0;
    /**
     * 12月10日：いまの攻撃が、受ける人の最大HPのいくらは必ず削るか（0〜。ボスと NULL の技。防具と装飾品で減る分を使いきっても、
     * これより少なくはならない。構え・障壁などの技の守りは、このあとに効く）。
     */
    private static double pendingFloor = 0.0;

    private EnemyCombat() {
    }

    /**
     * 技を当てる。
     *
     * @param coefficient 技の倍率（定義の power）
     * @param direct      直接当たったもの（針などの弾。近接攻撃なら null）
     * @return 当たったか（受け流し・盾の構えなどで防がれたら false）
     */
    public static boolean strike(AmemaruMob mob, ServerPlayer player, double coefficient, @Nullable Entity direct) {
        return strike(mob, player, coefficient, direct, 0.0);
    }

    /**
     * 技を当てる（守りを通り抜ける魔法の技。11月28日：9階の書架霊の頁「鎧を通る魔法」【補完】）。
     *
     * @param pierce 受ける人の守り（防御）の、いくらを無いものとして計算するか（0〜1）
     */
    public static boolean strike(AmemaruMob mob, ServerPlayer player, double coefficient, @Nullable Entity direct, double pierce) {
        return hit(mob, player, coefficient, direct, pierce, -1.0);
    }

    /**
     * 12月10日：受ける人の最大HPの {@code fraction} を打つ（NULL の「零の刻」）。防御・防具・装飾品では減らない。構え・障壁・決戦の
     * 加護などの守りは効く。
     */
    public static boolean strikeShare(AmemaruMob mob, ServerPlayer player, double fraction) {
        return hit(mob, player, 0.0, null, 1.0, Math.max(0.0, fraction));
    }

    /**
     * 12月10日（ご指示「アクセサリー、防具をしっかりと積んだ時に敵の攻撃がほとんど効かない。NULLやボスには防御貫通の攻撃などをつけて
     * しっかりとHPが削れるようにする」）【補完】：敵ごとの貫通（{@link AmemaruMob#strikePierce}）は、技の貫通と重ねる
     * （1 −（1 − 技）×（1 − 敵））。最大HPの下限（{@link AmemaruMob#strikeFloor}）は、技の倍率 1 あたりの割合。
     */
    private static boolean hit(AmemaruMob mob, ServerPlayer player, double coefficient, @Nullable Entity direct, double pierce, double share) {
        if (!player.isAlive() || player.isCreative() || player.isSpectator() || mob.isDeadOrDying()) {
            return false;
        }
        // 12月12日（Phase 9 その1）：負荷のテスト（perf stress）の敵の攻撃は、ダメージにしない
        if (jp.amemaru.lostconnection.admin.perf.PerfStress.isStress(mob)) {
            return false;
        }
        // 12月10日：演出（ムービー）を見ている人には当たらない
        if (jp.amemaru.lostconnection.story.SceneGuard.watching(player)) {
            return false;
        }
        double variance = ServerConfig.DAMAGE_VARIANCE.get() / 100.0;
        double spread = 1.0 + (mob.getRandom().nextDouble() * 2.0 - 1.0) * variance;
        double more = Math.max(0.0, mob.strikeMultiplier(player));
        double raw = share >= 0.0 ? 0.0 : Math.max(0.0, mob.attackPower() * coefficient * spread * more);
        double floor = share >= 0.0 ? share : Math.max(0.0, mob.strikeFloor(player) * coefficient * spread * more);
        double through = 1.0 - (1.0 - clamp01(pierce)) * (1.0 - clamp01(mob.strikePierce()));
        DamageSource source = direct == null ? mob.damageSources().mobAttack(mob) : mob.damageSources().mobProjectile(direct, mob);
        UUID previousPlayer = pendingPlayer;
        double previousPower = pendingPower;
        double previousPierce = pendingPierce;
        double previousFloor = pendingFloor;
        pendingPlayer = player.getUUID();
        pendingPower = raw;
        pendingPierce = through;
        pendingFloor = floor;
        try {
            player.invulnerableTime = 0;
            boolean hit = player.hurt(source, 1.0F);
            if (hit) {
                // 打った：戦っている間は、離れても戻らない（11月22日）
                mob.noteCombat();
                // 11月25日：当たったときの、敵ごとの追加の効き目（6階の霜の敵の凍えなど）
                mob.onStruck(player, coefficient);
                // 11月30日（魔法の詠唱の設計 B-4）：ボスの強い一撃（強攻撃・吹き飛ばし・打ち上げ）は、途切れる詠唱を途切れさせる
                if (mob instanceof jp.amemaru.lostconnection.enemy.boss.AmemaruBoss
                        && (share >= 0.0 || coefficient + 1.0E-6 >= jp.amemaru.lostconnection.job.SkillService.STRONG_HIT_POWER)) {
                    jp.amemaru.lostconnection.job.SkillService.onStrongHit(player);
                }
            }
            return hit;
        } finally {
            pendingPlayer = previousPlayer;
            pendingPower = previousPower;
            pendingPierce = previousPierce;
            pendingFloor = previousFloor;
            player.invulnerableTime = 0;
        }
    }

    /** 自動テスト：この人が受ける、次の攻撃のようすを決める（{@code CombatService} の計算を、打たずに確かめる）。 */
    public static void pendForTest(ServerPlayer player, double power, double pierce, double floor) {
        pendingPlayer = player.getUUID();
        pendingPower = power;
        pendingPierce = clamp01(pierce);
        pendingFloor = Math.max(0.0, floor);
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    /** いまの攻撃が守りのいくらを通り抜けるか（このModの敵の技でなければ 0）。{@link #takePending} より先に読む。 */
    public static double pendingPierce(ServerPlayer player) {
        return pendingPlayer != null && pendingPlayer.equals(player.getUUID()) && pendingPower >= 0 ? pendingPierce : 0.0;
    }

    /** 12月10日：いまの攻撃が、受ける人の最大HPのいくらは必ず削るか（このModの敵の技でなければ 0）。{@link #takePending} より先に読む。 */
    public static double pendingFloor(ServerPlayer player) {
        return pendingPlayer != null && pendingPlayer.equals(player.getUUID()) && pendingPower >= 0 ? pendingFloor : 0.0;
    }

    /** いまの攻撃の元のダメージ（このModの敵の技でなければ -1）。{@code CombatService} が読む。 */
    public static double takePending(ServerPlayer player) {
        if (pendingPlayer != null && pendingPlayer.equals(player.getUUID()) && pendingPower >= 0) {
            double value = pendingPower;
            pendingPower = -1.0;
            return value;
        }
        return -1.0;
    }
    /**
     * 壁に埋まったプレイヤーを、いちばん近い空いた所（足もとに床がある所）へ出す。ボスの突進などで押し込まれたとき（11月23日の
     * ご指示「ボスの突進でブロックに埋まり、ダメージを受けてすぐに死んでしまう」）。出せたら true。
     */
    public static boolean unstick(ServerPlayer player) {
        net.minecraft.server.level.ServerLevel level = player.serverLevel();
        net.minecraft.world.phys.AABB here = player.getBoundingBox();
        if (level.noCollision(player, here)) {
            return false;
        }
        net.minecraft.world.phys.AABB local = here.move(-player.getX(), -player.getY(), -player.getZ());
        net.minecraft.core.BlockPos base = player.blockPosition();
        for (int r = 0; r <= 5; r++) {
            for (int dy = 0; dy <= 4; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                            continue;
                        }
                        double x = base.getX() + dx + 0.5;
                        double y = base.getY() + dy;
                        double z = base.getZ() + dz + 0.5;
                        net.minecraft.world.phys.AABB box = local.move(x, y, z);
                        if (level.noCollision(player, box) && !level.noCollision(player, box.move(0.0, -0.6, 0.0))) {
                            player.teleportTo(x, y, z);
                            player.fallDistance = 0.0F;
                            return true;
                        }
                    }
                }
            }
        }
        // 近くに足場がなければ、真上の空いた所へ
        for (int dy = 1; dy <= 12; dy++) {
            net.minecraft.world.phys.AABB box = here.move(0.0, dy, 0.0);
            if (level.noCollision(player, box)) {
                player.teleportTo(player.getX(), player.getY() + dy, player.getZ());
                player.fallDistance = 0.0F;
                return true;
            }
        }
        return false;
    }
}
