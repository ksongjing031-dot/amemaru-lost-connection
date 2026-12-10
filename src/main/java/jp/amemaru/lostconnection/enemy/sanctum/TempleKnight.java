package jp.amemaru.lostconnection.enemy.sanctum;

import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import net.minecraft.ChatFormatting;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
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
import java.util.List;
import java.util.Map;

/**
 * 白の神殿騎士（18階の雑魚。Phase 0-A 9章の18階「白の神殿騎士」）【補完】：主のいない神殿を守り続ける、白い鎧の騎士。金のふちの
 * 大盾と、長い剣。名のある魔物「神殿騎士団長」（{@code behavior.captain}）も同じ体を借りる。
 *
 * <ul>
 *   <li>誓剣の薙ぎ（{@code skills.slash}。前の扇）</li>
 *   <li>誓剣の突き（{@code skills.thrust}）：少し離れた人へ線の印。予兆のあとで線の上を突く（{@code width}）</li>
 *   <li>盾の構え（{@code skills.guard}）：正面の人へ大盾を構える（{@code seconds} 秒）。構えている間は、正面（{@code angle} 度）から
 *       受けるダメージが {@code front} 倍（横か後ろへ回れば、ふつうに通る。ローグの「背後の心得」が光る）</li>
 *   <li>白い突撃（団長だけ。{@code skills.charge}）：線の上をまっすぐ駆け抜ける</li>
 *   <li>号令（団長だけ。{@code behavior.call_count}）：HPが半分を切ると一度だけ、白の神殿騎士を呼ぶ</li>
 * </ul>
 */
public class TempleKnight extends AmemaruMob {
    private static final EntityDataAccessor<Boolean> DATA_GUARD = SynchedEntityData.defineId(TempleKnight.class, EntityDataSerializers.BOOLEAN);
    private int thrustTimer = -1;
    private Vec3 thrustDir = Vec3.ZERO;
    private int chargeTimer = -1;
    private Vec3 chargeDir = Vec3.ZERO;
    private int guardTicks;
    private boolean called;
    private long toldAt = -1000L;

    public TempleKnight(EntityType<? extends TempleKnight> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_GUARD, false);
    }

    @Override
    public String assetName() {
        return "temple_knight";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_slash", "skill_thrust", "skill_guard", "skill_charge", "skill_call"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ChargeGoal());
        goalSelector.addGoal(1, new ThrustGoal());
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "slash", "skill_slash", TELEGRAPH_CONE, 0.95, SoundEvents.PLAYER_ATTACK_SWEEP));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.4));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 名のある魔物「神殿騎士団長」か。 */
    public boolean captain() {
        return behavior("captain", 0.0) > 0.0;
    }

    /** 盾を構えているか。 */
    public boolean guarding() {
        return entityData.get(DATA_GUARD);
    }

    @Override
    public Map<String, Boolean> boneToggles() {
        return Map.of("shield_up", guarding(), "shield_down", !guarding(), "plume", captain());
    }

    private EnemyDef.Skill thrustSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(1.3, 1.1, 8.0, 7.0, Map.of()) : def.skill("thrust", 1.3, 1.1, 8.0, 7.0);
    }

    private EnemyDef.Skill guardSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(0.0, 0.4, 14.0, 6.0, Map.of()) : def.skill("guard", 0.0, 0.4, 14.0, 6.0);
    }

    private EnemyDef.Skill chargeSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(1.5, 1.4, 12.0, 14.0, Map.of()) : def.skill("charge", 1.5, 1.4, 12.0, 14.0);
    }

    // ---------------------------------------------------------------- 盾の構え

    /** 盾を構える（{@code seconds} 秒。自動テストからも）。 */
    public void raiseGuard() {
        EnemyDef.Skill s = guardSkill();
        guardTicks = (int) Math.round(s.param("seconds", 4.0) * 20.0);
        entityData.set(DATA_GUARD, true);
        startCooldown("guard", s.cooldownTicks());
        playAction("skill_guard");
        if (level() instanceof ServerLevel level) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.2F, 0.8F);
        }
    }

    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        if (!guarding() || attacker == null) {
            return 1.0;
        }
        EnemyDef.Skill s = guardSkill();
        if (inFront(attacker.position(), s.param("angle", 100.0) / 2.0)) {
            if (attacker instanceof ServerPlayer p && level() instanceof ServerLevel level && level.getGameTime() - toldAt > 60) {
                toldAt = level.getGameTime();
                p.displayClientMessage(Component.translatable("message.amemaru.temple_knight.guard").withStyle(ChatFormatting.YELLOW), true);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.0F, 1.0F);
            }
            return s.param("front", 0.3);
        }
        return 1.0;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || !isAlive()) {
            return;
        }
        if (guardTicks > 0 && --guardTicks <= 0) {
            entityData.set(DATA_GUARD, false);
        }
        if (guardTicks <= 0 && ready("guard") && !isBusy() && thrustTimer < 0 && chargeTimer < 0 && getTarget() instanceof ServerPlayer t
                && t.distanceTo(this) <= guardSkill().range() && inFront(t.position(), 45.0) && random.nextInt(20) == 0) {
            raiseGuard();
        }
    }

    // ---------------------------------------------------------------- 誓剣の突き

    /** 突きを始める（{@code at} へ向けて。自動テストからも）。始めたら true。 */
    public boolean startThrust(Vec3 at) {
        if (!(level() instanceof ServerLevel level) || thrustTimer >= 0 || chargeTimer >= 0) {
            return false;
        }
        EnemyDef.Skill s = thrustSkill();
        Vec3 d = at.subtract(position());
        Vec3 flat = new Vec3(d.x, 0.0, d.z);
        thrustDir = flat.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0F, getYRot()) : flat.normalize();
        thrustTimer = Math.max(10, s.windupTicks());
        setBusy(thrustTimer + 8);
        getNavigation().stop();
        faceTowards(at);
        playAction("skill_thrust");
        setTelegraph(TELEGRAPH_LINE, thrustTimer, getYRot(), (float) s.range(), (float) s.param("width", 1.4));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ARMOR_EQUIP_IRON, SoundSource.HOSTILE, 1.4F, 0.8F);
        return true;
    }

    /** 突きが打つ（線の上の人）。当たった人の数（自動テストからも）。 */
    public int landThrust(List<ServerPlayer> players) {
        thrustTimer = -1;
        clearTelegraph();
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = thrustSkill();
        startCooldown("thrust", s.cooldownTicks());
        int hit = line(level, players, thrustDir, s.range(), s.param("width", 1.4), s.power());
        for (int k = 1; k < (int) s.range(); k++) {
            Vec3 p = position().add(thrustDir.scale(k));
            level.sendParticles(ParticleTypes.END_ROD, p.x, p.y + 1.2, p.z, 1, 0.05, 0.05, 0.05, 0.0);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_THROW, SoundSource.HOSTILE, 1.4F, 1.2F);
        return hit;
    }

    private int line(ServerLevel level, List<ServerPlayer> players, Vec3 dir, double length, double width, double power) {
        double half = width / 2.0 + 0.4;
        Vec3 from = position();
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
                continue;
            }
            Vec3 rel = p.position().subtract(from);
            double along = rel.x * dir.x + rel.z * dir.z;
            double side = Math.abs(rel.x * dir.z - rel.z * dir.x);
            if (along >= -0.5 && along <= length + 0.5 && side <= half && Math.abs(rel.y) < 3.0) {
                EnemyCombat.strike(this, p, power, null);
                hit++;
            }
        }
        return hit;
    }

    // ---------------------------------------------------------------- 白い突撃（団長）

    /** 白い突撃を始める（団長。自動テストからも）。 */
    public boolean startCharge(Vec3 at) {
        if (!(level() instanceof ServerLevel level) || chargeTimer >= 0 || thrustTimer >= 0) {
            return false;
        }
        EnemyDef.Skill s = chargeSkill();
        Vec3 d = at.subtract(position());
        Vec3 flat = new Vec3(d.x, 0.0, d.z);
        chargeDir = flat.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0F, getYRot()) : flat.normalize();
        chargeTimer = Math.max(16, s.windupTicks());
        setBusy(chargeTimer + 14);
        getNavigation().stop();
        faceTowards(at);
        playAction("skill_charge");
        setTelegraph(TELEGRAPH_LINE, chargeTimer, getYRot(), (float) s.range(), (float) s.param("width", 2.2));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 0.8F, 1.4F);
        return true;
    }

    public int landCharge(List<ServerPlayer> players) {
        chargeTimer = -1;
        clearTelegraph();
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = chargeSkill();
        startCooldown("charge", s.cooldownTicks());
        int hit = line(level, players, chargeDir, s.range(), s.param("width", 2.2), s.power());
        setDeltaMovement(chargeDir.scale(Math.min(2.0, s.range() * 0.16)).add(0.0, 0.1, 0.0));
        hasImpulse = true;
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.4, getZ(), 20, 0.6, 0.2, 0.6, 0.05);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 1.6F, 0.7F);
        return hit;
    }

    // ---------------------------------------------------------------- 号令（団長）

    @Override
    public void onDamagedBy(@Nullable Entity attacker, double amount) {
        super.onDamagedBy(attacker, amount);
        if (!called && captain() && getEnemyHp() <= getEnemyMaxHp() * 0.5 && level() instanceof ServerLevel level && isAlive()) {
            called = true;
            callKnights(level);
        }
    }

    /** 白の神殿騎士を {@code behavior.call_count} 体呼ぶ。呼んだ数。 */
    public int callKnights(ServerLevel level) {
        int n = (int) Math.round(behavior("call_count", 2.0));
        int made = 0;
        playAction("skill_call");
        for (int i = 0; i < n; i++) {
            TempleKnight knight = ModEntities.TEMPLE_KNIGHT.get().create(level);
            if (knight == null) {
                continue;
            }
            double a = Math.PI * 2.0 * i / Math.max(1, n) + random.nextDouble() * 0.5;
            Vec3 at = position().add(Math.cos(a) * 3.0, 0.0, Math.sin(a) * 3.0);
            knight.moveTo(at.x, at.y, at.z, getYRot(), 0.0F);
            knight.setTransient(true);
            knight.finalizeSpawn(level, level.getCurrentDifficultyAt(blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
            level.addFreshEntity(knight);
            if (getTarget() != null) {
                knight.setTarget(getTarget());
            }
            made++;
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.0F, 1.2F);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(24.0))) {
            p.displayClientMessage(Component.translatable("message.amemaru.temple_knight.call").withStyle(ChatFormatting.YELLOW), true);
        }
        return made;
    }

    private final class ThrustGoal extends Goal {
        ThrustGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (thrustTimer >= 0 || chargeTimer >= 0 || !ready("thrust") || isBusy() || !(getTarget() instanceof ServerPlayer target)) {
                return false;
            }
            double d = target.distanceTo(TempleKnight.this);
            return d >= 3.0 && d <= thrustSkill().range();
        }

        @Override
        public boolean canContinueToUse() {
            return thrustTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            if (getTarget() != null) {
                startThrust(getTarget().position());
            }
        }

        @Override
        public void tick() {
            getNavigation().stop();
            if (thrustTimer >= 0 && --thrustTimer <= 0 && level() instanceof ServerLevel level) {
                landThrust(level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(thrustSkill().range() + 2.0)));
            }
        }
    }

    private final class ChargeGoal extends Goal {
        ChargeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!captain() || chargeTimer >= 0 || thrustTimer >= 0 || !ready("charge") || isBusy()
                    || !(getTarget() instanceof ServerPlayer target)) {
                return false;
            }
            double d = target.distanceTo(TempleKnight.this);
            return d >= 5.0 && d <= chargeSkill().range();
        }

        @Override
        public boolean canContinueToUse() {
            return chargeTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            if (getTarget() != null) {
                startCharge(getTarget().position());
            }
        }

        @Override
        public void tick() {
            getNavigation().stop();
            if (chargeTimer >= 0 && --chargeTimer <= 0 && level() instanceof ServerLevel level) {
                landCharge(level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(chargeSkill().range() + 2.0)));
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ARMOR_EQUIP_CHAIN;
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
        return 1.2F;
    }
}
