package jp.amemaru.lostconnection.enemy.mine;

import jp.amemaru.lostconnection.enemy.CrystalBee;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.DenFlight;
import jp.amemaru.lostconnection.entity.CrystalNeedle;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * 火喰いコウモリ（11階の雑魚。Phase 0-A 9章の11階「火喰いコウモリ」）：溶岩の熱を食べて生きる、赤茶の翼膜のコウモリ。翼の膜に、
 * 火の粉のような点が透けて見える【補完】。
 *
 * <ul>
 *   <li>相手から少し離れた高さに浮き、火の粉の弾を吐く（1階の結晶蜂と同じ動き。{@code needle}）。当たると熱が
 *       {@code behavior.heat} たまる</li>
 *   <li>炎呑みの大コウモリ（名のある魔物。{@code skills.breath} がある）：<b>炎の息</b>。前の扇に長い予兆のあと、炎を吐く
 *       （熱が {@code breath.heat} たまる）。翼の風で、まわりの人の熱をあおる</li>
 *   <li>巣があると（追跡のできごと）、巣へ飛んで逃げる（{@link DenFlight}）</li>
 * </ul>
 */
public class FireBat extends CrystalBee implements jp.amemaru.lostconnection.enemy.DenRunner {
    private DenFlight flight;
    private int breathTimer = -1;
    private float breathYaw;

    public FireBat(EntityType<? extends FireBat> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "fire_bat";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_needle", "skill_breath"};
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, flight().goal());
        goalSelector.addGoal(1, new BreathGoal());
    }

    private DenFlight flight() {
        if (flight == null) {
            flight = new DenFlight(this, 50, 30, ParticleTypes.SMALL_FLAME, SoundEvents.BAT_TAKEOFF);
        }
        return flight;
    }

    @Override
    public int projectileStyle() {
        return CrystalNeedle.STYLE_EMBER;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    @Override
    public void onStruck(ServerPlayer player, double coefficient) {
        if (breathTimer < 0) {
            HeatService.addHeat(player, behavior("heat", 6.0));
        }
    }

    /** 炎呑みの大コウモリか（炎の息がある）。 */
    public boolean elder() {
        EnemyDef def = def();
        return def != null && def.skills().containsKey("breath");
    }

    // ---------------------------------------------------------------- 炎の息

    /** 管理者・自動テスト：炎の息を、その人へすぐに始める。始めたら true。 */
    public boolean startBreath(ServerPlayer target) {
        EnemyDef def = def();
        if (!elder() || def == null || breathTimer >= 0 || !(level() instanceof ServerLevel level)) {
            return false;
        }
        EnemyDef.Skill breath = def.skill("breath", 1.4, 1.6, 12.0, 8.0);
        faceTowards(target.position());
        breathYaw = getYRot();
        breathTimer = Math.max(10, breath.windupTicks());
        setBusy(breathTimer + 10);
        getNavigation().stop();
        playAction("skill_breath");
        setTelegraph(TELEGRAPH_CONE, breathTimer, breathYaw, (float) breath.range(), (float) breath.param("angle", 70.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BLAZE_AMBIENT, SoundSource.HOSTILE, 1.4F, 0.6F);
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
        EnemyDef.Skill breath = def.skill("breath", 1.4, 1.6, 12.0, 8.0);
        startCooldown("breath", breath.cooldownTicks());
        setYRot(breathYaw);
        double half = breath.param("angle", 70.0) / 2.0;
        for (ServerPlayer player : level.players()) {
            double d = player.distanceTo(this);
            if (d <= breath.range() + 0.6 && inFront(player.position(), half) && Math.abs(player.getY() - getY()) < 6.0
                    && EnemyCombat.strike(this, player, breath.power(), null)) {
                HeatService.addHeat(player, breath.param("heat", 18.0));
            }
        }
        net.minecraft.world.phys.Vec3 dir = net.minecraft.world.phys.Vec3.directionFromRotation(0.0F, breathYaw);
        for (double t = 1.0; t <= breath.range(); t += 0.8) {
            net.minecraft.world.phys.Vec3 at = position().add(dir.scale(t));
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.6, at.z, 4, 0.3 + t * 0.12, 0.3, 0.3 + t * 0.12, 0.02);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.6F, 0.6F);
    }

    /** 炎を吐く前か（自動テスト）。 */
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
            if (!elder() || def == null || isBusy() || !ready("breath") || flight().den() != null
                    || !(getTarget() instanceof ServerPlayer target)) {
                return false;
            }
            return distanceTo(target) <= def.skill("breath", 1.4, 1.6, 12.0, 8.0).range();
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

    // ---------------------------------------------------------------- 追跡のできごと

    @Override
    public void setDen(@Nullable BlockPos den, double notice) {
        flight().setDen(den, notice);
    }

    @Override
    @Nullable
    public BlockPos den() {
        return flight().den();
    }

    @Override
    public boolean running() {
        return flight().running();
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && flight().blocksTarget()) {
            return;
        }
        super.setTarget(target);
    }

    @Override
    protected boolean usesLeash() {
        return flight().den() == null && super.usesLeash();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (flight().den() != null && level() instanceof ServerLevel level) {
            jp.amemaru.lostconnection.tower.RouteService.onChaseKilled(level, this, source);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && isAlive() && random.nextInt(5) == 0) {
            level().addParticle(ParticleTypes.SMALL_FLAME, getRandomX(0.5), getY() + getBbHeight() * 0.4, getRandomZ(0.5), 0.0, -0.02, 0.0);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BAT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BAT_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return (elder() ? 0.5F : 0.85F) + (random.nextFloat() - 0.5F) * 0.1F;
    }
}
