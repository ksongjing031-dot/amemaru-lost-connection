package jp.amemaru.lostconnection.enemy.archive;

import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.Map;

/**
 * 失敗作（13階の雑魚。Phase 0-A 9章の13階「失敗作（実験で生まれた、ロスト混じりの合成獣）」）：つぎはぎの体の獣。ところどころが
 * 白く抜けていて、ときどき体じゅうが白くちらつく【補完】。
 *
 * <ul>
 *   <li>爪（{@code skills.claw}。前の扇）。当たると {@code behavior.fade_chance} の確率で、ロスト状態「薄れ」（{@code behavior.fade_seconds} 秒）</li>
 *   <li>白くちらつく（{@code behavior.flicker_interval} 秒ごとに {@code behavior.flicker_seconds} 秒）：ロストが混じった体は、打っても
 *       手ごたえがない（受けるダメージ {@code behavior.flicker_taken}）。ちらつきが止むのを待って打て</li>
 *   <li>融けあった失敗作（名のある魔物。定義 {@code fused_chimera}。技 {@code skills.roar} がある）：白い咆哮（まわりの円。当たると薄れ）</li>
 * </ul>
 */
public class FailedChimera extends AmemaruMob {
    private static final EntityDataAccessor<Boolean> DATA_WHITE = SynchedEntityData.defineId(FailedChimera.class, EntityDataSerializers.BOOLEAN);
    private int flickerClock;
    private int roarTimer = -1;

    public FailedChimera(EntityType<? extends FailedChimera> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_WHITE, false);
    }

    @Override
    public String assetName() {
        return "failed_chimera";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_claw", "skill_roar"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new RoarGoal());
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "claw", "skill_claw", TELEGRAPH_CONE, 1.1, SoundEvents.RAVAGER_ATTACK));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 白くちらついているか（ロストが混じって、手ごたえがない）。 */
    public boolean white() {
        return entityData.get(DATA_WHITE);
    }

    /** 融けあった失敗作か（白い咆哮）。 */
    public boolean fused() {
        EnemyDef def = def();
        return def != null && def.skills().containsKey("roar");
    }

    @Override
    public Map<String, Boolean> boneToggles() {
        // 白い殻は胴（white）と頭（white_head。頭といっしょに動く）の2つ
        boolean w = white();
        return Map.of("white", w, "white_head", w);
    }

    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        return white() ? behavior("flicker_taken", 0.3) : 1.0;
    }

    @Override
    public void onStruck(ServerPlayer player, double coefficient) {
        if (random.nextDouble() < behavior("fade_chance", 0.25)) {
            LostService.inflict(player, ModEffects.LOST_FADE.get(), (int) Math.round(behavior("fade_seconds", 6.0) * 20.0));
        }
    }

    /** 自動テスト：白くちらつく（受けるダメージが減る）・止む。 */
    public void testFlicker(boolean on) {
        entityData.set(DATA_WHITE, on);
        flickerClock = on ? 1 : 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive() && white() && random.nextInt(2) == 0) {
                level().addParticle(ParticleTypes.WHITE_ASH, getRandomX(0.6), getY() + random.nextDouble() * getBbHeight(), getRandomZ(0.6),
                        0.0, 0.02, 0.0);
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        int interval = (int) Math.round(behavior("flicker_interval", 10.0) * 20.0);
        int length = (int) Math.round(behavior("flicker_seconds", 3.0) * 20.0);
        if (interval <= 0 || getTarget() == null) {
            if (white()) {
                entityData.set(DATA_WHITE, false);
            }
            return;
        }
        flickerClock++;
        boolean on = flickerClock % (interval + length) >= interval;
        if (on != white()) {
            entityData.set(DATA_WHITE, on);
            level.playSound(null, getX(), getY(), getZ(), on ? SoundEvents.ALLAY_ITEM_TAKEN : SoundEvents.ALLAY_ITEM_GIVEN, SoundSource.HOSTILE,
                    0.8F, 0.6F);
        }
    }

    // ---------------------------------------------------------------- 白い咆哮（融けあった失敗作）

    private final class RoarGoal extends Goal {
        RoarGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return fused() && roarTimer < 0 && ready("roar") && getTarget() instanceof ServerPlayer target && target.distanceTo(FailedChimera.this) < 8.0
                    && !FailedChimera.super.isBusy();
        }

        @Override
        public boolean canContinueToUse() {
            return roarTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            EnemyDef def = def();
            EnemyDef.Skill roar = def == null ? null : def.skill("roar", 1.2, 1.6, 14.0, 6.0);
            if (roar == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            roarTimer = Math.max(10, roar.windupTicks());
            setBusy(roarTimer + 8);
            getNavigation().stop();
            playAction("skill_roar");
            setTelegraph(TELEGRAPH_CIRCLE, roarTimer, getYRot(), (float) (roar.range() + getBbWidth() / 2.0));
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.4F, 0.8F);
        }

        @Override
        public void tick() {
            getNavigation().stop();
            if (roarTimer < 0 || --roarTimer > 0) {
                return;
            }
            roarTimer = -1;
            clearTelegraph();
            EnemyDef def = def();
            if (def == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            EnemyDef.Skill roar = def.skill("roar", 1.2, 1.6, 14.0, 6.0);
            startCooldown("roar", roar.cooldownTicks());
            double radius = roar.range() + getBbWidth() / 2.0 + 0.4;
            for (ServerPlayer player : level.players()) {
                if (player.isSpectator() || player.distanceToSqr(FailedChimera.this) > radius * radius || Math.abs(player.getY() - getY()) > 3.0) {
                    continue;
                }
                if (EnemyCombat.strike(FailedChimera.this, player, roar.power(), null)) {
                    LostService.inflict(player, ModEffects.LOST_FADE.get(), (int) Math.round(behavior("fade_seconds", 6.0) * 20.0));
                }
            }
            level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 1.0, getZ(), 80, radius * 0.5, 0.6, radius * 0.5, 0.05);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 1.0F, 1.4F);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.HOGLIN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.HOGLIN_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.8F + (random.nextFloat() - 0.5F) * 0.2F;
    }
}
