package jp.amemaru.lostconnection.enemy.mine;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.DenRunner;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import jp.amemaru.lostconnection.entity.GroundMarker;
import jp.amemaru.lostconnection.tower.mine.HeatService;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * 溶岩トカゲ（11階の雑魚。Phase 0-A 9章の11階「溶岩トカゲ」）：溶岩の川のほとりに棲む、黒曜石の鱗のトカゲ。鱗の縁が赤く光り、
 * 背の割れ目から溶岩がのぞく【補完】。
 *
 * <ul>
 *   <li>かみつき（{@code skills.bite}。前の扇）</li>
 *   <li>溶岩の唾（{@code skills.spit}）：狙った人の足もとに赤い円を出し、少しして溶岩が降る（円の中に {@code spit.power}・熱が
 *       {@code spit.heat} たまる）。円の外へ出ればよけられる</li>
 *   <li>溶岩の中を平気で歩く（燃えない）</li>
 *   <li>灼鋼の原石をくわえた溶岩トカゲ（追跡のできごと）：だれも襲わず、巣へ逃げる（{@link DenRunner}）</li>
 * </ul>
 */
public class LavaLizard extends AmemaruMob implements DenRunner {
    private static final int RUN_TICKS = 60;
    private static final int REST_TICKS = 30;
    @Nullable
    private BlockPos den;
    private double notice = 12.0;
    private int fleeClock;
    private int spitTimer = -1;
    @Nullable
    private Vec3 spitAt;

    public LavaLizard(EntityType<? extends LavaLizard> type, Level level) {
        super(type, level);
        setPathfindingMalus(BlockPathTypes.LAVA, 8.0F);
        setPathfindingMalus(BlockPathTypes.DANGER_FIRE, 0.0F);
        setPathfindingMalus(BlockPathTypes.DAMAGE_FIRE, 0.0F);
    }

    @Override
    public String assetName() {
        return "lava_lizard";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_spit"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FleeToDenGoal());
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new SpitGoal());
        goalSelector.addGoal(3, new EnemyMeleeGoal(this, "bite", "attack", TELEGRAPH_CONE, 1.2, SoundEvents.FOX_BITE));
        goalSelector.addGoal(5, new net.minecraft.world.entity.ai.goal.RandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Nullable
    private EnemyDef.Skill spitSkill() {
        EnemyDef def = def();
        return def == null ? null : def.skills().get("spit");
    }

    @Override
    public void onSkillHit(String skill, ServerPlayer player) {
        super.onSkillHit(skill, player);
        EnemyDef def = def();
        if ("bite".equals(skill) && def != null) {
            HeatService.addHeat(player, def.skill("bite", 1.0, 0.8, 2.0, 2.2).param("heat", 4.0));
        }
    }

    // ---------------------------------------------------------------- 溶岩の唾

    /** 管理者・自動テスト：溶岩の唾を、その人へすぐに始める。始めたら true。 */
    public boolean startSpit(ServerPlayer target) {
        EnemyDef.Skill spit = spitSkill();
        if (spit == null || !(level() instanceof ServerLevel level) || spitTimer >= 0 || den != null) {
            return false;
        }
        spitAt = target.position();
        spitTimer = Math.max(10, spit.windupTicks());
        setBusy(spitTimer + 8);
        getNavigation().stop();
        faceTowards(spitAt);
        playAction("skill_spit");
        GroundMarker.place(level, spitAt, (float) spit.param("radius", 2.0), spitTimer, GroundMarker.KIND_DANGER);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.LAVA_POP, SoundSource.HOSTILE, 1.4F, 0.7F);
        return true;
    }

    /** 唾の落ちる時が来た（自動テストからも）。 */
    public void landSpit() {
        EnemyDef.Skill spit = spitSkill();
        Vec3 at = spitAt;
        spitAt = null;
        spitTimer = -1;
        if (spit == null || at == null || !(level() instanceof ServerLevel level)) {
            return;
        }
        startCooldown("spit", spit.cooldownTicks());
        double radius = spit.param("radius", 2.0) + 0.4;
        level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.2, at.z, 16, radius * 0.4, 0.1, radius * 0.4, 0.0);
        level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.3, at.z, 24, radius * 0.4, 0.2, radius * 0.4, 0.02);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.LAVA_EXTINGUISH, SoundSource.HOSTILE, 1.2F, 0.7F);
        for (ServerPlayer player : level.players()) {
            double dx = player.getX() - at.x;
            double dz = player.getZ() - at.z;
            if (dx * dx + dz * dz <= radius * radius && Math.abs(player.getY() - at.y) < 3.0
                    && EnemyCombat.strike(this, player, spit.power(), null)) {
                HeatService.addHeat(player, spit.param("heat", 15.0));
            }
        }
    }

    /** 唾が降る前か（自動テスト）。 */
    public boolean spitting() {
        return spitTimer >= 0;
    }

    private final class SpitGoal extends Goal {
        SpitGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EnemyDef.Skill spit = spitSkill();
            if (spit == null || den != null || isBusy() || !ready("spit") || !(getTarget() instanceof ServerPlayer target)) {
                return false;
            }
            double d = distanceTo(target);
            return d >= spit.param("min_range", 4.0) && d <= spit.range() && hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            return spitTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            if (getTarget() instanceof ServerPlayer target) {
                startSpit(target);
            }
        }

        @Override
        public void tick() {
            getNavigation().stop();
            if (spitAt != null) {
                faceTowards(spitAt);
            }
            if (spitTimer >= 0 && --spitTimer <= 0) {
                landSpit();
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

    /** 巣へ逃げる（灼鋼の原石をくわえて。ときどき止まって、くわえ直す）。 */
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
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.FROG_LONG_JUMP, SoundSource.HOSTILE, 1.4F, 0.6F);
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
                getNavigation().moveTo(den.getX() + 0.5, den.getY(), den.getZ() + 0.5, 1.4);
            }
            if (fleeClock % 3 == 0) {
                // くわえた灼鋼の原石が光る（追いかける目印）
                level.sendParticles(ParticleTypes.SMALL_FLAME, getX(), getY() + getBbHeight() * 0.6, getZ(), 1, 0.1, 0.05, 0.1, 0.0);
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
        if (level().isClientSide() && isAlive() && random.nextInt(10) == 0) {
            level().addParticle(ParticleTypes.SMALL_FLAME, getRandomX(0.5), getY() + getBbHeight() * 0.8, getRandomZ(0.5), 0.0, 0.02, 0.0);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.STRIDER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.STRIDER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.STRIDER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.8F + (random.nextFloat() - 0.5F) * 0.1F;
    }
}
