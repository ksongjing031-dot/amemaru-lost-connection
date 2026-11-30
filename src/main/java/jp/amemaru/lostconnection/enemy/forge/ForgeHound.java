package jp.amemaru.lostconnection.enemy.forge;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.DenRunner;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.ChargeGoal;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import jp.amemaru.lostconnection.tower.mine.HeatService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * 炉の番犬（12階の雑魚。Phase 0-A 9章の12階「炉の番犬」）：炉の火を守るために作られた、黒鉄の骨組みの犬。口の奥と、背の継ぎ目で
 * 炉の火が燃えている【補完】。
 *
 * <ul>
 *   <li>噛みつき（{@code skills.bite}。前）と、飛びかかり（{@code skills.charge}。短い突進）。当たると熱がたまる</li>
 *   <li>はじめて敵を見つけると遠吠え：まわり {@code howl.radius} の番犬が、しばらく速くなる</li>
 *   <li>灼牙の番犬（名のある魔物。{@code skills.breath} がある）：<b>炎の息</b>。前の扇に長い予兆のあと、炎を吐く（熱が {@code breath.heat}）</li>
 *   <li>鍛鉄の地金をくわえた番犬（追跡のできごと）：だれも襲わず、巣へ逃げる（{@link DenRunner}）</li>
 * </ul>
 */
public class ForgeHound extends AmemaruMob implements DenRunner {
    private static final int RUN_TICKS = 70;
    private static final int REST_TICKS = 25;
    @Nullable
    private BlockPos den;
    private double notice = 12.0;
    private int fleeClock;
    private boolean howled;
    private int breathTimer = -1;
    private float breathYaw;

    public ForgeHound(EntityType<? extends ForgeHound> type, Level level) {
        super(type, level);
        setPathfindingMalus(BlockPathTypes.LAVA, 8.0F);
        setPathfindingMalus(BlockPathTypes.DANGER_FIRE, 0.0F);
        setPathfindingMalus(BlockPathTypes.DAMAGE_FIRE, 0.0F);
    }

    @Override
    public String assetName() {
        return "forge_hound";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_charge", "skill_howl", "skill_breath"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new FleeToDenGoal());
        goalSelector.addGoal(1, new BreathGoal());
        goalSelector.addGoal(2, new ChargeGoal(this, SoundEvents.WOLF_GROWL) {
            @Override
            public boolean canUse() {
                return den == null && super.canUse();
            }
        });
        goalSelector.addGoal(3, new EnemyMeleeGoal(this, "bite", "attack", TELEGRAPH_CONE, 1.2, SoundEvents.WOLF_HURT) {
            @Override
            public boolean canUse() {
                return den == null && super.canUse();
            }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    /** 灼牙の番犬か（炎の息がある）。 */
    public boolean alpha() {
        EnemyDef def = def();
        return def != null && def.skills().containsKey("breath");
    }

    @Override
    public void onSkillHit(String skill, ServerPlayer player) {
        super.onSkillHit(skill, player);
        HeatService.addHeat(player, behavior("heat", 6.0));
    }

    // ---------------------------------------------------------------- 遠吠え

    @Override
    protected void onAggro(ServerPlayer player, boolean hurt) {
        super.onAggro(player, hurt);
        if (!howled && den == null && level() instanceof ServerLevel level) {
            howled = true;
            howl(level);
        }
    }

    /** 遠吠え：まわりの番犬が、しばらく速くなる（自動テストからも）。速くなった数。 */
    public int howl(ServerLevel level) {
        EnemyDef def = def();
        EnemyDef.Skill howl = def == null ? null : def.skill("howl", 0.0, 0.5, 12.0, 20.0);
        double radius = howl == null ? 12.0 : howl.param("radius", 12.0);
        int seconds = (int) Math.round(howl == null ? 6.0 : howl.param("seconds", 6.0));
        playAction("skill_howl");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WOLF_HOWL, SoundSource.HOSTILE, 1.6F, alpha() ? 0.6F : 0.9F);
        int count = 0;
        for (ForgeHound other : level.getEntitiesOfClass(ForgeHound.class, getBoundingBox().inflate(radius))) {
            if (other.isAlive() && other.den == null) {
                other.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, seconds * 20, 1, false, true));
                count++;
            }
        }
        return count;
    }

    // ---------------------------------------------------------------- 灼牙の番犬：炎の息

    /** 管理者・自動テスト：炎の息を、その人へすぐに始める。始めたら true。 */
    public boolean startBreath(ServerPlayer target) {
        EnemyDef def = def();
        if (!alpha() || def == null || breathTimer >= 0 || !(level() instanceof ServerLevel level)) {
            return false;
        }
        EnemyDef.Skill breath = def.skill("breath", 1.4, 1.6, 10.0, 9.0);
        faceTowards(target.position());
        breathYaw = getYRot();
        breathTimer = Math.max(10, breath.windupTicks());
        setBusy(breathTimer + 10);
        getNavigation().stop();
        playAction("skill_breath");
        setTelegraph(TELEGRAPH_CONE, breathTimer, breathYaw, (float) breath.range(), (float) breath.param("angle", 60.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BLAZE_AMBIENT, SoundSource.HOSTILE, 1.4F, 0.5F);
        return true;
    }

    /** 炎を吐く（自動テストからも）。 */
    public void landBreath() {
        EnemyDef def = def();
        breathTimer = -1;
        clearTelegraph();
        if (def == null || !(level() instanceof ServerLevel level)) {
            return;
        }
        EnemyDef.Skill breath = def.skill("breath", 1.4, 1.6, 10.0, 9.0);
        startCooldown("breath", breath.cooldownTicks());
        setYRot(breathYaw);
        double half = breath.param("angle", 60.0) / 2.0;
        for (ServerPlayer player : level.players()) {
            double d = player.distanceTo(this);
            if (d <= breath.range() + 0.6 && inFront(player.position(), half) && Math.abs(player.getY() - getY()) < 4.0
                    && EnemyCombat.strike(this, player, breath.power(), null)) {
                HeatService.addHeat(player, breath.param("heat", 20.0));
            }
        }
        Vec3 dir = Vec3.directionFromRotation(0.0F, breathYaw);
        for (double t = 1.0; t <= breath.range(); t += 0.8) {
            Vec3 at = position().add(dir.scale(t));
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.6, at.z, 4, 0.3 + t * 0.1, 0.3, 0.3 + t * 0.1, 0.02);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.6F, 0.5F);
    }

    public boolean breathing() {
        return breathTimer >= 0;
    }

    private final class BreathGoal extends Goal {
        BreathGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EnemyDef def = def();
            if (!alpha() || def == null || isBusy() || !ready("breath") || den != null || !(getTarget() instanceof ServerPlayer target)) {
                return false;
            }
            return distanceTo(target) <= def.skill("breath", 1.4, 1.6, 10.0, 9.0).range();
        }

        @Override
        public boolean canContinueToUse() {
            return breathTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            if (getTarget() instanceof ServerPlayer target) {
                startBreath(target);
            }
        }

        @Override
        public void tick() {
            getNavigation().stop();
            setYRot(breathYaw);
            setYBodyRot(breathYaw);
            if (breathTimer >= 0 && --breathTimer <= 0) {
                landBreath();
            }
        }
    }

    // ---------------------------------------------------------------- 追跡のできごと（鍛鉄の地金をくわえて、巣へ逃げる）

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
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.WOLF_WHINE, SoundSource.HOSTILE, 1.4F, 0.6F);
            }
            if (fleeClock > RUN_TICKS) {
                getNavigation().stop();
                if (fleeClock % 10 == 0) {
                    level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + getBbHeight(), getZ(), 3, 0.2, 0.1, 0.2, 0.01);
                }
                if (fleeClock >= RUN_TICKS + REST_TICKS) {
                    fleeClock = chaser() != null ? 1 : 0;
                    repath = 0;
                }
                return;
            }
            if (--repath <= 0) {
                repath = 10;
                getNavigation().moveTo(den.getX() + 0.5, den.getY(), den.getZ() + 0.5, 1.5);
            }
            if (fleeClock % 3 == 0) {
                // くわえた地金が光る（追いかける目印）
                level.sendParticles(ParticleTypes.SMALL_FLAME, getX(), getY() + getBbHeight() * 0.7, getZ(), 1, 0.1, 0.05, 0.1, 0.0);
            }
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (den != null && level() instanceof ServerLevel level) {
            jp.amemaru.lostconnection.tower.RouteService.onChaseKilled(level, this, source);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && isAlive() && random.nextInt(6) == 0) {
            level().addParticle(ParticleTypes.SMALL_FLAME, getRandomX(0.4), getY() + getBbHeight() * 0.8, getRandomZ(0.4), 0.0, 0.02, 0.0);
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
        return (alpha() ? 0.55F : 0.75F) + (random.nextFloat() - 0.5F) * 0.1F;
    }
}
