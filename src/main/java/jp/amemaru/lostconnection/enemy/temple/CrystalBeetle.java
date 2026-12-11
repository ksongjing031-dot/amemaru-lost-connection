package jp.amemaru.lostconnection.enemy.temple;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.ChargeGoal;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * 結晶甲虫（4階の雑魚。Phase 0-A 9章「硬いが魔法に弱い」）。背中に青白い結晶の殻を背負った、大きな甲虫。
 *
 * <ul>
 *   <li>結晶の殻：魔力でないダメージ（剣・矢・拳と、攻撃で決まるスキル）は {@code behavior.physical_taken}、魔力のダメージは
 *       {@code behavior.magic_taken}（11月24日。スキルの効果が魔力で決まるかで分ける）</li>
 *   <li>噛みつき（前）と、殻を丸めた体当たり（短い線の予兆）</li>
 *   <li>魔法で殻にひびが入ると、殻のかけらが散る（当たった印）</li>
 * </ul>
 * <p>11月30日（ゲーム体験改善の4階。追跡のできごと「かけらを抱えた結晶甲虫」【提案】）：巣（{@link #den}）があるものは、だれも襲わない。
 * 人が気づく距離（{@code notice}）より近づくか、傷つくと、巣へ走って逃げ、ときどき止まって、抱えた壁画のかけらを抱え直す（追いつける）。
 * 巣に着くと消える（{@link jp.amemaru.lostconnection.enemy.DenRunner}）。</p>
 */
public class CrystalBeetle extends AmemaruMob implements jp.amemaru.lostconnection.enemy.DenRunner {
    /** 追跡のできごと：走る時間（tick）と、止まる時間。 */
    private static final int RUN_TICKS = 50;
    private static final int REST_TICKS = 30;
    @Nullable
    private BlockPos den;
    private double notice = 12.0;
    private int fleeClock;

    public CrystalBeetle(EntityType<? extends CrystalBeetle> type, Level level) {
        super(type, level);
    }

    // ---------------------------------------------------------------- 11月30日：追跡のできごと

    @Override
    public void setDen(@Nullable BlockPos den, double notice) {
        this.den = den;
        this.notice = notice;
        fleeClock = 0;
    }

    @Override
    @Nullable
    public BlockPos den() {
        return den;
    }

    @Override
    public boolean running() {
        return den != null && fleeClock > 0 && fleeClock <= RUN_TICKS;
    }

    @Override
    public void setTarget(@Nullable net.minecraft.world.entity.LivingEntity target) {
        // 逃げる甲虫は、だれも狙わない（叩かれても、巣へ逃げ続ける）
        if (target != null && den != null) {
            return;
        }
        super.setTarget(target);
    }

    @Override
    protected boolean usesLeash() {
        return den == null && super.usesLeash();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (den != null && level() instanceof ServerLevel level) {
            jp.amemaru.lostconnection.tower.RouteService.onChaseKilled(level, this, source);
        }
    }

    @Nullable
    private net.minecraft.server.level.ServerPlayer chaser() {
        if (!(level() instanceof ServerLevel level)) {
            return null;
        }
        net.minecraft.server.level.ServerPlayer best = null;
        double bestDistance = notice * notice;
        for (net.minecraft.server.level.ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator() || player.isCreative()) {
                continue;
            }
            double distance = player.distanceToSqr(this);
            if (distance < bestDistance) {
                best = player;
                bestDistance = distance;
            }
        }
        return best;
    }

    /** 巣へ逃げる（人が気づく距離にいる間・傷ついたあと。走って、ときどき止まって、かけらを抱え直す）。 */
    private final class FleeToDenGoal extends net.minecraft.world.entity.ai.goal.Goal {
        private int repath;

        FleeToDenGoal() {
            setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return den != null;
        }

        @Override
        public boolean canContinueToUse() {
            return den != null && isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (den == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            boolean chased = fleeClock > 0 || chaser() != null || getEnemyHp() < getEnemyMaxHp();
            if (!chased) {
                getNavigation().stop();
                return;
            }
            fleeClock++;
            if (fleeClock == 1) {
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.SPIDER_AMBIENT, SoundSource.HOSTILE, 1.4F, 1.4F);
            }
            if (fleeClock > RUN_TICKS) {
                // 抱えたかけらを抱え直して止まる（追いつける）
                getNavigation().stop();
                if (fleeClock % 10 == 0) {
                    level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.HOSTILE, 0.9F, 1.4F);
                    level.sendParticles(ParticleTypes.CRIT, getX(), getY() + getBbHeight(), getZ(), 3, 0.2, 0.1, 0.2, 0.01);
                }
                if (fleeClock >= RUN_TICKS + REST_TICKS) {
                    fleeClock = chaser() != null ? 1 : 0;
                    repath = 0;
                }
                return;
            }
            if (--repath <= 0) {
                repath = 10;
                getNavigation().moveTo(den.getX() + 0.5, den.getY(), den.getZ() + 0.5, 1.3);
            }
            if (fleeClock % 3 == 0) {
                // 抱えたかけらがきらめく（追いかける目印）
                level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + getBbHeight() * 0.9, getZ(), 1, 0.15, 0.1, 0.15, 0.01);
            }
        }
    }

    @Override
    public String assetName() {
        return "crystal_beetle";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_charge"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        // 11月30日：追跡のできごとの甲虫は、巣へ逃げる（ほかの動きをしない）
        goalSelector.addGoal(0, new FleeToDenGoal());
        goalSelector.addGoal(1, new ChargeGoal(this, SoundEvents.SHULKER_SHOOT));
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "bite", "attack", TELEGRAPH_WINDUP, 1.0, SoundEvents.SPIDER_HURT));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    /** 殻：魔力でないダメージは少し、魔力のダメージは多く通る。 */
    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker, boolean magic) {
        EnemyDef def = def();
        double physical = def == null ? 0.35 : def.behavior("physical_taken", 0.35);
        double magical = def == null ? 1.6 : def.behavior("magic_taken", 1.6);
        if (magic && level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + getBbHeight() * 0.8, getZ(), 6, 0.4, 0.2, 0.4, 0.05);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 0.8F, 1.2F);
        }
        return magic ? magical : physical;
    }

    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        return damageTakenMultiplier(attacker, false);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SILVERFISH_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_BLOCK_BREAK;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SPIDER_STEP, 0.5F, 0.8F);
    }

    @Override
    public float getVoicePitch() {
        return 0.6F;
    }
}
