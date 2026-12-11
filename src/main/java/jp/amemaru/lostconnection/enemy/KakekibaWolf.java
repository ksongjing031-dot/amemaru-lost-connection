package jp.amemaru.lostconnection.enemy;

import jp.amemaru.lostconnection.enemy.ai.ChargeGoal;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * 欠け牙の狼（1階の雑魚。Phase 0-A 9章）：体の一部が白く欠けた狼。ロストを初めて見せる敵。
 *
 * <p>近いと噛みつき、少し離れると突進する。突進の前は、地面に大きな線の予兆を出して止まる（線から外れれば避けられる）。
 * 欠けた部分からは、白い光の粒が時々こぼれる（ロスト状態を与える仕組みはPhase 8）。</p>
 *
 * <p>11月30日（追跡のできごと「光を帯びた狼」【提案】）：巣 {@link #den} があるものは、だれも襲わない。人が気づく距離
 * （{@code notice}）より近づくと、巣へ走って逃げ、ときどき息を切らして止まる（追いつける）。巣に着くと消える
 * （{@link jp.amemaru.lostconnection.tower.RouteService}）。巣に着く前に倒すと、おまけ。</p>
 */
public class KakekibaWolf extends AmemaruMob implements DenRunner {
    /** 走る時間（tick）と、息を切らして止まる時間。 */
    private static final int RUN_TICKS = 80;
    private static final int REST_TICKS = 30;

    /** 追跡のできごと：逃げこむ巣（なければふつうの狼）。 */
    @Nullable
    private BlockPos den;
    /** 人に気づいて逃げ始める距離。 */
    private double notice = 14.0;
    /** 逃げている間の、走る／息を切らす時計。 */
    private int fleeClock;

    public KakekibaWolf(EntityType<? extends KakekibaWolf> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "kakekiba_wolf";
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        // 11月30日：追跡のできごとの狼は、巣へ逃げる（ほかの動きをしない）
        goalSelector.addGoal(0, new FleeToDenGoal());
        goalSelector.addGoal(1, new ChargeGoal(this, SoundEvents.WOLF_HOWL));
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "bite", "attack", TELEGRAPH_WINDUP, 1.35, SoundEvents.WOLF_GROWL));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_charge"};
    }

    // ---------------------------------------------------------------- 11月30日：追跡のできごと

    /** 追跡のできごとの狼にする（{@code den}：逃げこむ巣。世界の位置）。 */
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
    public void setTarget(@Nullable LivingEntity target) {
        // 逃げる狼は、だれも狙わない（叩かれても、巣へ逃げ続ける）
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

    /** いちばん近い、気づく距離の中の人（だれもいなければ null）。 */
    @Nullable
    private ServerPlayer chaser() {
        if (!(level() instanceof ServerLevel level)) {
            return null;
        }
        ServerPlayer best = null;
        double bestDistance = notice * notice;
        for (ServerPlayer player : level.players()) {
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

    /** 自動テスト：今、走って逃げているか（息を切らしていないか）。 */
    @Override
    public boolean running() {
        return den != null && fleeClock > 0 && fleeClock <= RUN_TICKS;
    }

    /** 巣へ逃げる（人が気づく距離にいる間。走って、ときどき息を切らして止まる）。 */
    private final class FleeToDenGoal extends Goal {
        private int repath;

        FleeToDenGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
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
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.WOLF_HOWL, SoundSource.HOSTILE, 1.4F, 1.3F);
            }
            if (fleeClock > RUN_TICKS) {
                // 息を切らして止まる（追いつける）
                getNavigation().stop();
                if (fleeClock % 10 == 0) {
                    level.playSound(null, getX(), getY(), getZ(), SoundEvents.WOLF_PANT, SoundSource.HOSTILE, 1.0F, 1.2F);
                    level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + getBbHeight(), getZ(), 3, 0.2, 0.1, 0.2, 0.01);
                }
                if (fleeClock >= RUN_TICKS + REST_TICKS) {
                    // だれもそばにいなければ、ここで待つ（次に気づいたら、また走る）
                    fleeClock = chaser() != null ? 1 : 0;
                    repath = 0;
                }
                return;
            }
            if (--repath <= 0) {
                repath = 10;
                Vec3 to = Vec3.atBottomCenterOf(den);
                getNavigation().moveTo(to.x, to.y, to.z, 1.3);
            }
            if (fleeClock % 3 == 0) {
                // 光を帯びた狼：走ったあとに光の粒が残る（追いかける目印）
                level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + getBbHeight() * 0.6, getZ(), 2, 0.3, 0.2, 0.3, 0.01);
                level.sendParticles(ParticleTypes.GLOW, getX(), getY() + 0.3, getZ(), 1, 0.2, 0.1, 0.2, 0.0);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (den != null && !level().isClientSide() && isAlive() && tickCount % 6 == 0 && level() instanceof ServerLevel level) {
            // 光を帯びた狼：止まっていても、体のまわりに光の粒
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + getBbHeight() * 0.7, getZ(), 1, 0.35, 0.3, 0.35, 0.005);
        }
        // ロスト：欠けた部分から、白い光の粒がこぼれる
        if (level().isClientSide() && isAlive() && random.nextInt(4) == 0) {
            level().addParticle(ParticleTypes.WHITE_ASH, getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0.0, 0.02, 0.0);
            if (random.nextInt(6) == 0) {
                level().addParticle(ParticleTypes.END_ROD, getRandomX(0.4), getY() + getBbHeight() * 0.7, getRandomZ(0.4),
                        0.0, 0.01, 0.0);
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WOLF_GROWL;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOLF_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOLF_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.8F + (random.nextFloat() - 0.5F) * 0.1F;
    }
}
