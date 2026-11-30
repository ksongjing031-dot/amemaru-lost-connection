package jp.amemaru.lostconnection.enemy.waterway;

import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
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
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 水門ネズミ（3階の雑魚。Phase 0-A 9章「群れ」）。水門の歯車のすき間に住みついた、灰色の大きなネズミ。5〜6匹の群れで出る。
 *
 * <ul>
 *   <li>1匹は弱いが、速い。1匹が気づくと、まわりの群れもみな向かってくる</li>
 *   <li>噛みつき（前）と、少し離れた所からの飛びかかり（短い線の予兆。{@link ChargeGoal}）</li>
 *   <li>ネズミの親分（名のある魔物。定義の {@code behavior.summon}）：HPが70%と40%を下回ると、子分を呼ぶ【補完】</li>
 * </ul>
 * <p>11月30日（ゲーム体験改善の3階。追跡のできごと「鍵をくわえた水門ネズミ」【提案】）：巣（{@link #den}）があるものは、だれも
 * 襲わない。人が気づく距離（{@code notice}）より近づくと、巣穴へ走って逃げ、ときどき止まって鍵をくわえ直す（追いつける）。
 * 巣に着くと消える（{@link jp.amemaru.lostconnection.enemy.DenRunner}。1階の光を帯びた狼と同じ動き）。</p>
 */
public class SuimonNezumi extends AmemaruMob implements jp.amemaru.lostconnection.enemy.DenRunner {
    /** 子分を呼んだ回数（0〜2）。 */
    private int summonStage;
    /** 追跡のできごと：走る時間（tick）と、止まる時間。 */
    private static final int RUN_TICKS = 60;
    private static final int REST_TICKS = 30;
    @javax.annotation.Nullable
    private BlockPos den;
    private double notice = 12.0;
    private int fleeClock;

    public SuimonNezumi(EntityType<? extends SuimonNezumi> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "suimon_nezumi";
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        // 11月30日：追跡のできごとのネズミは、巣穴へ逃げる（ほかの動きをしない）
        goalSelector.addGoal(0, new FleeToDenGoal());
        goalSelector.addGoal(1, new ChargeGoal(this, SoundEvents.SILVERFISH_AMBIENT));
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "bite", "attack", TELEGRAPH_WINDUP, 1.4, SoundEvents.SILVERFISH_HURT));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_charge", "skill_call"};
    }

    // ---------------------------------------------------------------- 11月30日：追跡のできごと

    @Override
    public void setDen(@javax.annotation.Nullable BlockPos den, double notice) {
        this.den = den;
        this.notice = notice;
        fleeClock = 0;
    }

    @Override
    @javax.annotation.Nullable
    public BlockPos den() {
        return den;
    }

    @Override
    public boolean running() {
        return den != null && fleeClock > 0 && fleeClock <= RUN_TICKS;
    }

    @Override
    public void setTarget(@javax.annotation.Nullable net.minecraft.world.entity.LivingEntity target) {
        // 逃げるネズミは、だれも狙わない（叩かれても、巣穴へ逃げ続ける）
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

    @javax.annotation.Nullable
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

    /** 巣穴へ逃げる（人が気づく距離にいる間。走って、ときどき止まって鍵をくわえ直す）。 */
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
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.SILVERFISH_AMBIENT, SoundSource.HOSTILE, 1.6F, 1.6F);
            }
            if (fleeClock > RUN_TICKS) {
                // 鍵をくわえ直して止まる（追いつける）
                getNavigation().stop();
                if (fleeClock % 10 == 0) {
                    level.playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_HIT, SoundSource.HOSTILE, 0.8F, 1.8F);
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
                getNavigation().moveTo(den.getX() + 0.5, den.getY(), den.getZ() + 0.5, 1.25);
            }
            if (fleeClock % 3 == 0) {
                // くわえた鍵がきらめく（追いかける目印）
                level.sendParticles(ParticleTypes.WAX_OFF, getX(), getY() + getBbHeight() * 0.8, getZ(), 2, 0.2, 0.1, 0.2, 0.01);
            }
        }
    }

    /** 1匹が気づくと、群れ（behavior.swarm_radius の中のネズミ）がみな向かってくる。 */
    @Override
    protected void onAggro(ServerPlayer player, boolean hurt) {
        if (den != null) {
            return;
        }
        EnemyDef def = def();
        double radius = def == null ? 10.0 : def.behavior("swarm_radius", 10.0);
        for (SuimonNezumi other : level().getEntitiesOfClass(SuimonNezumi.class, getBoundingBox().inflate(radius))) {
            if (other != this && other.isAlive() && other.getTarget() == null) {
                other.addThreat(player, 1.0);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level && isAlive()) {
            tickSummon(level, true);
            if (den != null && tickCount % 8 == 0) {
                // 鍵をくわえたネズミ：止まっていても、口もとの鍵が光る
                level.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + getBbHeight() * 0.8, getZ(), 1, 0.15, 0.1, 0.15, 0.0);
            }
        }
    }

    /** ネズミの親分：HPが70%・40%を下回ると、子分を behavior.summon 匹呼ぶ。全快に戻ったら、また呼べる。 */
    private void tickSummon(ServerLevel level, boolean needTarget) {
        EnemyDef def = def();
        int count = def == null ? 0 : (int) Math.round(def.behavior("summon", 0.0));
        if (count <= 0) {
            return;
        }
        double ratio = getEnemyHp() / getEnemyMaxHp();
        if (needTarget && getTarget() == null) {
            if (ratio > 0.999) {
                summonStage = 0;
            }
            return;
        }
        int stage = ratio <= 0.4 ? 2 : ratio <= 0.7 ? 1 : 0;
        if (stage <= summonStage) {
            return;
        }
        summonStage = stage;
        playAction("skill_call");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.SILVERFISH_AMBIENT, SoundSource.HOSTILE, 2.0F, 0.5F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 0.8F, 1.8F);
        for (int i = 0; i < count; i++) {
            SuimonNezumi pup = ModEntities.SUIMON_NEZUMI.get().create(level);
            if (pup == null) {
                continue;
            }
            double a = random.nextDouble() * Math.PI * 2.0;
            double x = getX() + Math.cos(a) * 1.5;
            double z = getZ() + Math.sin(a) * 1.5;
            pup.moveTo(x, getY(), z, random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(pup)) {
                pup.moveTo(getX(), getY(), getZ(), random.nextFloat() * 360.0F, 0.0F);
            }
            pup.setHome(BlockPos.containing(position()));
            pup.setTransient(true);
            level.addFreshEntity(pup);
            if (getTarget() instanceof ServerPlayer target) {
                pup.addThreat(target, 1.0);
            }
            level.sendParticles(ParticleTypes.POOF, pup.getX(), pup.getY() + 0.3, pup.getZ(), 6, 0.3, 0.2, 0.3, 0.02);
        }
    }

    /** 自動テスト用：狙いがなくても、HPを見て子分を呼ぶ。 */
    public void testSummon() {
        if (level() instanceof ServerLevel level) {
            tickSummon(level, false);
        }
    }

    /** 自動テスト用：子分を呼んだ回数。 */
    public int summonStage() {
        return summonStage;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SILVERFISH_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SILVERFISH_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SILVERFISH_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SILVERFISH_STEP, 0.3F, 1.2F);
    }

    @Override
    public float getVoicePitch() {
        return 0.75F + (random.nextFloat() - 0.5F) * 0.15F;
    }
}
