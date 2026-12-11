package jp.amemaru.lostconnection.enemy.archive;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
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
 * 警備機兵ウォーデン（13階の雑魚。Phase 0-A 9章の13階「警備機兵ウォーデン」）：接続研究院の警備の機兵。白い装甲の胴に、左腕の
 * 大きな盾と、右手の拘束の警棒。背中に、青く光る動力の核【補完】。
 *
 * <ul>
 *   <li>警棒の打ちつけ（{@code skills.baton}。前の扇）。当たると、拘束の電流で少しのあいだ足が重くなる（{@code behavior.bind_seconds}）</li>
 *   <li>盾：前（{@code behavior.front_angle}）から受けるダメージは {@code behavior.front_taken}。背中の核（後ろ {@code behavior.back_angle}）は
 *       {@code behavior.back_taken} 倍受ける。回りこんで、背中を打て</li>
 *   <li>警備統括機（名のある魔物。定義 {@code warden_supervisor}。技 {@code skills.summon} がある）：応援の警備機兵（定義
 *       {@code warden_cast}）を呼び出す。応援の機兵は、統括機が倒れると止まる</li>
 * </ul>
 */
public class Warden extends AmemaruMob {
    /** 統括機が呼び出した応援の機兵の定義。 */
    public static final ResourceLocation CAST = AmemaruMod.id("warden_cast");
    private int summonTimer = -1;

    public Warden(EntityType<? extends Warden> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "warden";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_baton", "skill_summon"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SummonGoal());
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "baton", "skill_baton", TELEGRAPH_CONE, 1.0, SoundEvents.IRON_GOLEM_ATTACK));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.5));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 警備統括機か（応援を呼ぶ）。 */
    public boolean supervisor() {
        EnemyDef def = def();
        return def != null && def.skills().containsKey("summon");
    }

    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        if (attacker == null) {
            return 1.0;
        }
        Vec3 at = attacker.position();
        if (inFront(at, behavior("front_angle", 80.0) / 2.0)) {
            return behavior("front_taken", 0.4);
        }
        if (!inFront(at, 180.0 - behavior("back_angle", 80.0) / 2.0)) {
            return behavior("back_taken", 1.5);
        }
        return 1.0;
    }

    @Override
    public void onStruck(ServerPlayer player, double coefficient) {
        int ticks = (int) Math.round(behavior("bind_seconds", 1.5) * 20.0);
        if (ticks > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1, false, true, true));
            if (level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.3, 0.5, 0.3, 0.05);
            }
        }
    }

    // ---------------------------------------------------------------- 応援を呼ぶ（警備統括機）

    public boolean startSummon() {
        EnemyDef def = def();
        if (!supervisor() || def == null || summonTimer >= 0 || !(level() instanceof ServerLevel level)) {
            return false;
        }
        EnemyDef.Skill summon = def.skill("summon", 0.0, 1.5, 0.0, 22.0);
        summonTimer = Math.max(10, summon.windupTicks());
        setBusy(summonTimer + 10);
        getNavigation().stop();
        playAction("skill_summon");
        setTelegraph(TELEGRAPH_ALERT, summonTimer, getYRot(), 3.0F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.4F, 0.6F);
        return true;
    }

    /** 応援の機兵を呼ぶ（自動テストからも）。呼んだ数。 */
    public int landSummon() {
        EnemyDef def = def();
        summonTimer = -1;
        clearTelegraph();
        if (def == null || !(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill summon = def.skill("summon", 0.0, 1.5, 0.0, 22.0);
        startCooldown("summon", summon.cooldownTicks());
        int count = (int) Math.round(summon.param("count", 2.0));
        int made = 0;
        for (int i = 0; i < count; i++) {
            Warden cast = ModEntities.WARDEN.get().create(level);
            if (cast == null) {
                continue;
            }
            double a = Math.PI * 2.0 * i / Math.max(1, count) + getYRot() * Math.PI / 180.0;
            cast.moveTo(getX() + Math.cos(a) * 3.0, getY(), getZ() + Math.sin(a) * 3.0, getYRot(), 0.0F);
            if (!level.noCollision(cast)) {
                cast.moveTo(getX(), getY(), getZ(), getYRot(), 0.0F);
            }
            cast.setVariant(CAST);
            cast.setHome(BlockPos.containing(position()));
            cast.setTransient(true);
            level.addFreshEntity(cast);
            if (getTarget() instanceof ServerPlayer target) {
                cast.addThreat(target, 1.0);
            }
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, cast.getX(), cast.getY() + 1.0, cast.getZ(), 16, 0.3, 0.6, 0.3, 0.1);
            made++;
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.2F, 1.2F);
        return made;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (supervisor() && level() instanceof ServerLevel level) {
            // 統括機が倒れると、応援の機兵は止まる
            for (Warden w : level.getEntitiesOfClass(Warden.class, getBoundingBox().inflate(32.0))) {
                if (CAST.equals(w.variantId()) && w.isAlive()) {
                    level.sendParticles(ParticleTypes.SMOKE, w.getX(), w.getY() + 1.0, w.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
                    w.discard();
                }
            }
        }
    }

    private final class SummonGoal extends Goal {
        SummonGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return supervisor() && summonTimer < 0 && ready("summon") && getTarget() instanceof ServerPlayer && !Warden.super.isBusy();
        }

        @Override
        public boolean canContinueToUse() {
            return summonTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            startSummon();
        }

        @Override
        public void tick() {
            getNavigation().stop();
            if (summonTimer >= 0 && --summonTimer <= 0) {
                landSummon();
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.IRON_GOLEM_STEP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 1.3F + (random.nextFloat() - 0.5F) * 0.1F;
    }
}
