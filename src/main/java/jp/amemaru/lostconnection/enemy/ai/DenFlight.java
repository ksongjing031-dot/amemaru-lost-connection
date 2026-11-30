package jp.amemaru.lostconnection.enemy.ai;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.goal.Goal;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * 追跡のできごとの、飛んで逃げる敵の動き（11月30日。6階の「記憶のかけらをくわえた凍て鳥」から。{@link jp.amemaru.lostconnection.enemy.DenRunner}
 * の中身）。巣があると、人が気づく距離（{@code notice}）に入るか傷ついたあと、巣の少し上へ飛んで逃げる。{@code runTicks} 飛ぶと、
 * {@code restTicks} 止まる（追いつける）。巣がある間は、だれも狙わず、決まった場所へ戻るひもも使わない。
 */
public final class DenFlight {
    private final AmemaruMob mob;
    private final int runTicks;
    private final int restTicks;
    private final ParticleOptions trail;
    private final SoundEvent cry;
    @Nullable
    private BlockPos den;
    private double notice = 12.0;
    private int fleeClock;

    public DenFlight(AmemaruMob mob, int runTicks, int restTicks, ParticleOptions trail, SoundEvent cry) {
        this.mob = mob;
        this.runTicks = runTicks;
        this.restTicks = restTicks;
        this.trail = trail;
        this.cry = cry;
    }

    public void setDen(@Nullable BlockPos den, double notice) {
        this.den = den;
        this.notice = notice;
        fleeClock = 0;
    }

    @Nullable
    public BlockPos den() {
        return den;
    }

    /** 今、飛んで逃げているか（止まっていないか）。 */
    public boolean running() {
        return den != null && fleeClock > 0 && fleeClock <= runTicks;
    }

    /** 巣があるときは、だれも狙わない（{@code setTarget} で、狙いを止める）。 */
    public boolean blocksTarget() {
        return den != null;
    }

    @Nullable
    private ServerPlayer chaser(ServerLevel level) {
        ServerPlayer best = null;
        double bestDistance = notice * notice;
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator() || player.isCreative()) {
                continue;
            }
            double distance = player.distanceToSqr(mob);
            if (distance < bestDistance) {
                best = player;
                bestDistance = distance;
            }
        }
        return best;
    }

    /** 巣へ飛んで逃げる動き（いちばん先に動く。ほかの動きを止める）。 */
    public Goal goal() {
        return new Goal() {
            private int repath;

            {
                setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
            }

            @Override
            public boolean canUse() {
                return den != null;
            }

            @Override
            public boolean canContinueToUse() {
                return den != null && mob.isAlive();
            }

            @Override
            public boolean requiresUpdateEveryTick() {
                return true;
            }

            @Override
            public void stop() {
                mob.getNavigation().stop();
            }

            @Override
            public void tick() {
                if (den == null || !(mob.level() instanceof ServerLevel level)) {
                    return;
                }
                boolean chased = fleeClock > 0 || chaser(level) != null || mob.getEnemyHp() < mob.getEnemyMaxHp();
                if (!chased) {
                    mob.getNavigation().stop();
                    return;
                }
                fleeClock++;
                if (fleeClock == 1) {
                    level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), cry, SoundSource.HOSTILE, 1.4F, 1.4F);
                }
                if (fleeClock > runTicks) {
                    // くわえた物が重くて、ひと休み（追いつける）
                    mob.getNavigation().stop();
                    mob.setDeltaMovement(mob.getDeltaMovement().scale(0.5));
                    if (fleeClock % 10 == 0) {
                        level.sendParticles(ParticleTypes.CLOUD, mob.getX(), mob.getY() + 0.4, mob.getZ(), 3, 0.2, 0.1, 0.2, 0.01);
                    }
                    if (fleeClock >= runTicks + restTicks) {
                        fleeClock = chaser(level) != null ? 1 : 0;
                        repath = 0;
                    }
                    return;
                }
                if (--repath <= 0) {
                    repath = 10;
                    mob.getNavigation().moveTo(den.getX() + 0.5, den.getY() + 1.5, den.getZ() + 0.5, 1.2);
                }
                if (fleeClock % 3 == 0) {
                    level.sendParticles(trail, mob.getX(), mob.getY() + 0.3, mob.getZ(), 2, 0.15, 0.1, 0.15, 0.0);
                }
            }
        };
    }
}
