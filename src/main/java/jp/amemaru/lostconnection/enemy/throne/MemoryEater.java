package jp.amemaru.lostconnection.enemy.throne;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.DenRunner;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.Map;

/**
 * 記憶喰い（10階の雑魚。Phase 0-A 9章の10階「記憶喰い（倒されると周囲のプレイヤーの強化を消す）」）：白く透きとおった、ふくらんだ
 * 体に大きな口。腹の中で、食べた記憶の欠片が光っている【補完】。
 *
 * <ul>
 *   <li>噛みつき（{@code skills.bite}）：当たった人の連携支援と障壁を食べる（{@link BuffEater#devourOne}）。食べるたびに強くなる
 *       （{@code behavior.eat_power}。{@code behavior.eat_max} 回まで）</li>
 *   <li><b>倒されると弾ける</b>：まわり（{@code behavior.burst_radius}）の人の強化を、すべて消す（{@link BuffEater#devourAll}）。
 *       HPが少なくなると（{@code behavior.swell}）腹がふくらんで白く光り、弾ける範囲の輪が見える。強化をかけた仲間から離して
 *       倒すか、強化の切れ目に倒す</li>
 *   <li>大食らい（名のある魔物。{@code skills.gulp}）：吸いこみ。まわりの人を口へ引き寄せる（しゃがんでいると引き寄せられない）。
 *       弾ける範囲が広い</li>
 *   <li>冠のかけらを抱えた記憶喰い（追跡のできごと）：巣へ逃げる（{@link DenRunner}）</li>
 * </ul>
 */
public class MemoryEater extends AmemaruMob implements DenRunner {
    private static final EntityDataAccessor<Boolean> DATA_SWOLLEN = SynchedEntityData.defineId(MemoryEater.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions WHITE = new DustParticleOptions(new Vector3f(0.96F, 0.97F, 1.0F), 1.6F);
    private static final int RUN_TICKS = 60;
    private static final int REST_TICKS = 30;
    private int eaten;
    @Nullable
    private BlockPos den;
    private double notice;
    private int fleeClock;
    private int gulpTimer = -1;

    public MemoryEater(EntityType<? extends MemoryEater> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_SWOLLEN, false);
    }

    @Override
    public String assetName() {
        return "memory_eater";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_gulp", "skill_swell"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new FleeToDenGoal());
        goalSelector.addGoal(1, new GulpGoal());
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "bite", "attack", TELEGRAPH_CONE, 1.15, SoundEvents.GENERIC_EAT));
        goalSelector.addGoal(5, new net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal(this, 0.5));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 腹がふくらんでいるか（もうすぐ弾ける。クライアントでも読める）。 */
    public boolean swollen() {
        return entityData.get(DATA_SWOLLEN);
    }

    /** 食べた回数（自動テスト）。 */
    public int eaten() {
        return eaten;
    }

    /** 弾ける範囲。 */
    public double burstRadius() {
        return behavior("burst_radius", 5.0);
    }

    @Override
    public void onSkillHit(String skill, ServerPlayer player) {
        super.onSkillHit(skill, player);
        if ("bite".equals(skill) && BuffEater.devourOne(player)) {
            eat(player);
        }
    }

    private void eat(ServerPlayer player) {
        int max = (int) Math.round(behavior("eat_max", 5.0));
        if (eaten < max) {
            eaten++;
            setAttackMultiplier(1.0 + behavior("eat_power", 0.1) * eaten);
        }
        player.displayClientMessage(Component.translatable("message.amemaru.memory_eater.ate").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.2, player.getZ(), 20, 0.3, 0.4, 0.3, 0.6);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_BURP, SoundSource.HOSTILE, 0.8F, 0.6F);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive() && swollen() && random.nextInt(2) == 0) {
                double r = 2.0;
                double a = random.nextDouble() * Math.PI * 2.0;
                level().addParticle(ParticleTypes.END_ROD, getX() + Math.cos(a) * r, getY() + 0.2, getZ() + Math.sin(a) * r, 0.0, 0.01, 0.0);
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        boolean swell = getEnemyHp() <= getEnemyMaxHp() * behavior("swell", 0.3);
        if (swell != swollen()) {
            entityData.set(DATA_SWOLLEN, swell);
            if (swell) {
                playAction("skill_swell");
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.PUFFER_FISH_BLOW_UP, SoundSource.HOSTILE, 1.4F, 0.6F);
            }
        }
        if (swell && tickCount % 10 == 0) {
            // 弾ける範囲の輪（白）
            double radius = burstRadius();
            for (int i = 0; i < 16; i++) {
                double a = Math.PI * 2.0 * i / 16.0 + tickCount * 0.05;
                level.sendParticles(WHITE, getX() + Math.cos(a) * radius, getY() + 0.15, getZ() + Math.sin(a) * radius, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            burst(level);
            if (den != null) {
                jp.amemaru.lostconnection.tower.RouteService.onChaseKilled(level, this, source);
            }
        }
    }

    /** 弾ける：まわりの人の強化をすべて消す（自動テストからも）。消された人の数。 */
    public int burst(ServerLevel level) {
        double radius = burstRadius();
        int hit = 0;
        for (ServerPlayer player : level.players()) {
            double dx = player.getX() - getX();
            double dz = player.getZ() - getZ();
            if (dx * dx + dz * dz > radius * radius || Math.abs(player.getY() - getY()) > 3.0 || player.isSpectator()) {
                continue;
            }
            int n = BuffEater.devourAll(player);
            if (n > 0) {
                hit++;
                player.displayClientMessage(Component.translatable("message.amemaru.memory_eater.burst").withStyle(ChatFormatting.LIGHT_PURPLE),
                        false);
            }
        }
        level.sendParticles(WHITE, getX(), getY() + 0.8, getZ(), 80, radius * 0.4, 0.6, radius * 0.4, 0.0);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.8, getZ(), 30, 0.6, 0.6, 0.6, 0.2);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1.8F, 0.5F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 1.4F, 0.6F);
        return hit;
    }

    // ---------------------------------------------------------------- 大食らい：吸いこみ

    @Nullable
    private EnemyDef.Skill gulpSkill() {
        EnemyDef def = def();
        return def == null ? null : def.skills().get("gulp");
    }

    /** 吸いこみを始める（管理者・自動テストからも。大食らいだけ）。 */
    public boolean startGulp() {
        EnemyDef.Skill gulp = gulpSkill();
        if (gulp == null || gulpTimer >= 0 || !(level() instanceof ServerLevel level)) {
            return false;
        }
        gulpTimer = Math.max(20, gulp.windupTicks());
        setBusy(gulpTimer + 10);
        getNavigation().stop();
        playAction("skill_gulp");
        setTelegraph(TELEGRAPH_CIRCLE, gulpTimer, getYRot(), (float) gulp.range());
        cue(level, Cue.AREA);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ELDER_GUARDIAN_AMBIENT, SoundSource.HOSTILE, 1.2F, 1.4F);
        return true;
    }

    private void tickGulp(ServerLevel level) {
        EnemyDef.Skill gulp = gulpSkill();
        if (gulp == null) {
            gulpTimer = -1;
            return;
        }
        double range = gulp.range();
        // 吸いこむ間、まわりの人を口へ引き寄せる（しゃがんでいる人は引き寄せられない）
        for (ServerPlayer player : level.players()) {
            if (player.isShiftKeyDown() || player.isSpectator() || player.isCreative() || player.distanceTo(this) > range) {
                continue;
            }
            Vec3 pull = position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
            if (pull.lengthSqr() > 1.0E-3) {
                pull = pull.normalize().scale(gulp.param("pull", 0.12));
                player.push(pull.x, 0.0, pull.z);
                player.hurtMarked = true;
            }
        }
        if (gulpTimer % 4 == 0) {
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.8, getZ(), 10, range * 0.4, 0.4, range * 0.4, -0.15);
        }
        if (--gulpTimer > 0) {
            return;
        }
        gulpTimer = -1;
        clearTelegraph();
        // 口の前にいた人を噛む
        for (ServerPlayer player : level.players()) {
            if (player.distanceTo(this) <= gulp.param("bite_range", 2.6) && !player.isSpectator()
                    && jp.amemaru.lostconnection.enemy.EnemyCombat.strike(this, player, gulp.power(), null)) {
                if (BuffEater.devourOne(player)) {
                    eat(player);
                }
            }
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EAT, SoundSource.HOSTILE, 1.6F, 0.5F);
        startCooldown("gulp", gulp.cooldownTicks());
    }

    /** 吸いこんでいるか（自動テスト）。 */
    public boolean gulping() {
        return gulpTimer >= 0;
    }

    private final class GulpGoal extends Goal {
        GulpGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EnemyDef.Skill gulp = gulpSkill();
            LivingEntity target = getTarget();
            return gulp != null && den == null && target != null && ready("gulp") && !isBusy() && distanceTo(target) <= gulp.range();
        }

        @Override
        public boolean canContinueToUse() {
            return gulpTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            startGulp();
        }

        @Override
        public void tick() {
            if (level() instanceof ServerLevel level && gulpTimer >= 0) {
                tickGulp(level);
            }
        }
    }

    // ---------------------------------------------------------------- 追跡のできごと：巣へ逃げる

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
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && den != null) {
            return;
        }
        super.setTarget(target);
    }

    @Override
    protected boolean usesLeash() {
        return den == null && super.usesLeash();
    }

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

    /** 巣へ逃げる（冠のかけらを抱えて。ふわふわと漂って、ときどき止まって、かけらを抱え直す）。 */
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
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.ALLAY_HURT, SoundSource.HOSTILE, 1.4F, 0.6F);
            }
            if (fleeClock > RUN_TICKS) {
                getNavigation().stop();
                if (fleeClock % 10 == 0) {
                    level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + getBbHeight(), getZ(), 3, 0.2, 0.1, 0.2, 0.01);
                }
                if (fleeClock >= RUN_TICKS + REST_TICKS) {
                    fleeClock = chaser() != null ? 1 : 0;
                    repath = 0;
                }
                return;
            }
            if (--repath <= 0) {
                repath = 10;
                getNavigation().moveTo(den.getX() + 0.5, den.getY(), den.getZ() + 0.5, 1.2);
            }
            if (fleeClock % 3 == 0) {
                // 抱えた冠のかけらが光る（追いかける目印）
                level.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + getBbHeight() * 0.7, getZ(), 1, 0.1, 0.05, 0.1, 0.0);
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ALLAY_AMBIENT_WITH_ITEM;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SLIME_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SLIME_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.5F + (random.nextFloat() - 0.5F) * 0.1F;
    }
}
