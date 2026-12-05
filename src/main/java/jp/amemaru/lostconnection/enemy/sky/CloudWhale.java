package jp.amemaru.lostconnection.enemy.sky;

import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.CrystalBee;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.ChargeGoal;
import jp.amemaru.lostconnection.entity.GroundMarker;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;

/**
 * 雲鯨の幼体（16階の雑魚。Phase 0-A 9章の16階「雲鯨の幼体」）【補完】：雲海を泳ぐ、雲でできた小さな鯨。ゆっくり宙を泳ぎ、
 * 群れからはぐれた人に寄ってくる。名のある魔物「雲鯨の母」（2.4倍。{@code behavior.mother}）も同じ体を借りる。
 *
 * <ul>
 *   <li>体当たり（{@code skills.charge}。{@link ChargeGoal}。線の印）</li>
 *   <li>霧吹き（{@code skills.mist}。前の扇）：当たった人は、しばらく霧に包まれて攻撃が外れやすい（{@code mist_seconds} 秒）</li>
 *   <li>潜雲（母だけ。{@code skills.dive}）：雲海へ潜って姿を消し（打たれない）、ひとりの足もとに円の印を置いて、予兆のあとで
 *       下から突き上げる（{@code radius}。当たった人は浮き上がる）</li>
 *   <li>呼び声（母だけ）：HPが半分を切ると一度だけ、幼体を {@code call_count} 体呼ぶ</li>
 * </ul>
 */
public class CloudWhale extends CrystalBee {
    private int mistTimer = -1;
    private float lockedYaw;
    private int diveTimer = -1;
    @Nullable
    private Vec3 diveAt;
    private boolean called;

    public CloudWhale(EntityType<? extends CloudWhale> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "cloud_whale";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_charge", "skill_mist", "skill_dive", "skill_call"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new DiveGoal());
        goalSelector.addGoal(2, new MistGoal());
        goalSelector.addGoal(3, new ChargeGoal(this, SoundEvents.DOLPHIN_ATTACK));
        goalSelector.addGoal(4, new SwimGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    private EnemyDef.Skill mistSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(0.8, 1.0, 10.0, 6.0, java.util.Map.of()) : def.skill("mist", 0.8, 1.0, 10.0, 6.0);
    }

    private EnemyDef.Skill diveSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(1.6, 1.6, 16.0, 18.0, java.util.Map.of()) : def.skill("dive", 1.6, 1.6, 16.0, 18.0);
    }

    /** 雲鯨の母か。 */
    public boolean mother() {
        return behavior("mother", 0.0) > 0.0;
    }

    /** 潜っている間は打たれない。 */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (diveTimer >= 0 && !level().isClientSide()) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        return diveTimer >= 0 ? 0.0 : 1.0;
    }

    // ---------------------------------------------------------------- 霧吹き

    /** 霧吹きを始める（自動テストからも）。 */
    public boolean startMist() {
        if (!(level() instanceof ServerLevel level) || mistTimer >= 0) {
            return false;
        }
        EnemyDef.Skill s = mistSkill();
        if (getTarget() != null) {
            faceTowards(getTarget().position());
        }
        lockedYaw = getYRot();
        mistTimer = Math.max(1, s.windupTicks());
        setBusy(mistTimer + 8);
        getNavigation().stop();
        playAction("skill_mist");
        setTelegraph(TELEGRAPH_CONE, mistTimer, lockedYaw, (float) (s.range() + getBbWidth() / 2.0), (float) s.param("angle", 80.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.DOLPHIN_BLOW, SoundSource.HOSTILE, 1.6F, 0.6F);
        return true;
    }

    /** 霧吹きが届く。当たった人の数（自動テストからも）。 */
    public int landMist(List<ServerPlayer> players) {
        mistTimer = -1;
        clearTelegraph();
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = mistSkill();
        startCooldown("mist", s.cooldownTicks());
        double half = s.param("angle", 80.0) / 2.0;
        int ticks = (int) Math.round(behavior("mist_seconds", 6.0) * 20.0);
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative() || p.distanceTo(this) - getBbWidth() / 2.0 > s.range() + 0.6
                    || !inFront(p.position(), half) || Math.abs(p.getY() - getY()) > 4.0) {
                continue;
            }
            EnemyCombat.strike(this, p, s.power(), null);
            p.addEffect(new MobEffectInstance(ModEffects.BLINDED.get(), ticks, 0, false, true, true));
            hit++;
        }
        Vec3 dir = Vec3.directionFromRotation(0.0F, lockedYaw);
        for (int k = 1; k <= (int) s.range(); k++) {
            Vec3 p = position().add(dir.scale(k)).add(0, getBbHeight() * 0.5, 0);
            level.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 4, 0.4 + k * 0.15, 0.3, 0.4 + k * 0.15, 0.01);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 1.2F, 0.7F);
        return hit;
    }

    private final class MistGoal extends Goal {
        MistGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return mistTimer < 0 && diveTimer < 0 && ready("mist") && getTarget() instanceof ServerPlayer target && !isBusy()
                    && target.distanceTo(CloudWhale.this) <= mistSkill().range() + getBbWidth() / 2.0;
        }

        @Override
        public boolean canContinueToUse() {
            return mistTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            startMist();
        }

        @Override
        public void tick() {
            getNavigation().stop();
            setYRot(lockedYaw);
            setYBodyRot(lockedYaw);
            if (mistTimer >= 0 && --mistTimer <= 0 && level() instanceof ServerLevel level) {
                landMist(level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(mistSkill().range() + 2.0)));
            }
        }
    }

    // ---------------------------------------------------------------- 潜雲（母）

    /** 潜雲を始める（自動テストからも）。 */
    public boolean startDive(Vec3 at) {
        if (!(level() instanceof ServerLevel level) || diveTimer >= 0) {
            return false;
        }
        EnemyDef.Skill s = diveSkill();
        diveAt = at;
        diveTimer = Math.max(10, s.windupTicks());
        setBusy(diveTimer + 12);
        getNavigation().stop();
        playAction("skill_dive");
        setInvisible(true);
        GroundMarker.place(level, at, (float) s.param("radius", 4.0), diveTimer);
        cue(level, Cue.AREA);
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1.0, getZ(), 60, getBbWidth() * 0.5, 0.8, getBbWidth() * 0.5, 0.05);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.DOLPHIN_SPLASH, SoundSource.HOSTILE, 2.0F, 0.5F);
        return true;
    }

    /** 潜雲で突き上げる。当たった人の数（自動テストからも）。 */
    public int landDive(List<ServerPlayer> players) {
        diveTimer = -1;
        setInvisible(false);
        if (!(level() instanceof ServerLevel level) || diveAt == null) {
            return 0;
        }
        EnemyDef.Skill s = diveSkill();
        startCooldown("dive", s.cooldownTicks());
        Vec3 at = diveAt;
        diveAt = null;
        moveTo(at.x, at.y + 1.0, at.z, getYRot(), getXRot());
        double r = s.param("radius", 4.0) + 0.4;
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
                continue;
            }
            double dx = p.getX() - at.x;
            double dz = p.getZ() - at.z;
            if (dx * dx + dz * dz <= r * r && Math.abs(p.getY() - at.y) < 3.5) {
                EnemyCombat.strike(this, p, s.power(), null);
                p.setDeltaMovement(p.getDeltaMovement().x, 0.8, p.getDeltaMovement().z);
                p.hurtMarked = true;
                hit++;
            }
        }
        level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.5, at.z, 90, r * 0.5, 0.6, r * 0.5, 0.08);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_SPLASH, SoundSource.HOSTILE, 2.0F, 0.5F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 0.4F, 1.8F);
        return hit;
    }

    private final class DiveGoal extends Goal {
        DiveGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return mother() && diveTimer < 0 && mistTimer < 0 && ready("dive") && !isBusy() && getTarget() instanceof ServerPlayer target
                    && target.onGround() && target.distanceTo(CloudWhale.this) <= diveSkill().range();
        }

        @Override
        public boolean canContinueToUse() {
            return diveTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            if (getTarget() != null) {
                startDive(getTarget().position());
            }
        }

        @Override
        public void tick() {
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
            if (diveTimer >= 0 && --diveTimer <= 0 && level() instanceof ServerLevel level) {
                landDive(level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(diveSkill().range() + 6.0)));
            }
        }

        @Override
        public void stop() {
            if (diveTimer >= 0) {
                diveTimer = -1;
                diveAt = null;
                setInvisible(false);
            }
        }
    }

    /** 泳いで、ねらった人のそばへ（浮いたまま）。 */
    private final class SwimGoal extends Goal {
        SwimGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && getTarget().isAlive() && !isBusy() && !isReturning();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) {
                return;
            }
            Vec3 to = target.position().add(0.0, behavior("hover_height", 1.2), 0.0);
            Vec3 away = position().subtract(target.position());
            Vec3 flat = new Vec3(away.x, 0.0, away.z);
            if (flat.lengthSqr() > 1.0E-4) {
                to = to.add(flat.normalize().scale(Math.max(1.5, getBbWidth() * 0.6 + 1.0)));
            }
            getMoveControl().setWantedPosition(to.x, to.y, to.z, 0.7);
            getLookControl().setLookAt(target, 20.0F, 20.0F);
        }
    }

    // ---------------------------------------------------------------- 呼び声（母）

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive() || !mother() || called) {
            return;
        }
        if (getEnemyHp() < getEnemyMaxHp() * 0.5) {
            called = true;
            callCalves(level);
        }
    }

    /** 幼体を呼ぶ（呼んだ数。自動テストからも）。 */
    public int callCalves(ServerLevel level) {
        playAction("skill_call");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ELDER_GUARDIAN_AMBIENT, SoundSource.HOSTILE, 1.6F, 1.6F);
        int count = (int) Math.round(behavior("call_count", 2.0));
        int made = 0;
        for (int i = 0; i < count; i++) {
            CloudWhale calf = ModEntities.CLOUD_WHALE.get().create(level);
            if (calf == null) {
                continue;
            }
            double a = Math.PI * 2.0 * i / Math.max(1, count);
            calf.moveTo(getX() + Math.cos(a) * 3.0, getY(), getZ() + Math.sin(a) * 3.0, getYRot(), 0.0F);
            calf.setTransient(true);
            if (getTarget() != null) {
                calf.setTarget(getTarget());
            }
            level.addFreshEntity(calf);
            level.sendParticles(ParticleTypes.CLOUD, calf.getX(), calf.getY() + 0.5, calf.getZ(), 20, 0.6, 0.4, 0.6, 0.02);
            made++;
        }
        return made;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.DOLPHIN_AMBIENT_WATER;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.DOLPHIN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.DOLPHIN_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return mother() ? 0.5F : 0.8F;
    }
}
