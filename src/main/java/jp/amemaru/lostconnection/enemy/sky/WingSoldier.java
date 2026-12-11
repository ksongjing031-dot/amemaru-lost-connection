package jp.amemaru.lostconnection.enemy.sky;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import jp.amemaru.lostconnection.entity.GroundMarker;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;

/**
 * 天翼兵（16階の雑魚。Phase 0-A 9章の16階「天翼兵」）【補完】：天門を守っていた古い兵。白金の鎧に、背中の一対の白い翼。長柄の矛。
 * 名のある魔物「双翼の天翼長」（2体1組）も同じ体を借りる。
 *
 * <ul>
 *   <li>矛の薙ぎ（{@code skills.halberd}。前の扇）</li>
 *   <li>急降下（{@code skills.dive}）：少し離れた人の足もとに円の印を置いて、翼で高く舞い上がり、予兆のあとで印へ突き下ろす
 *       （{@code radius}）。円の外へ出ればよけられる</li>
 *   <li>対の契り（名のある魔物だけ。{@code behavior.pair_revive} 秒）：片方が倒れても、すぐには消えない。膝をつき（打たれない）、
 *       もう片方が呼び戻しを歌う。その秒のうちにもう片方も倒すと、2体とも消える。間に合わないと、倒れた方が
 *       {@code behavior.revive_hp} のHPで起き上がる（ボス「天門の双翼」の、10秒以内に両方を倒さないと互いを蘇らせる決まりを先に学ぶ）</li>
 * </ul>
 */
public class WingSoldier extends AmemaruMob {
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.86F, 0.5F), 1.1F);
    private int diveTimer = -1;
    @Nullable
    private Vec3 diveAt;
    /** 対の契りで膝をついている残りの tick（0：立っている）。 */
    private int fallen;
    private boolean finishing;

    public WingSoldier(EntityType<? extends WingSoldier> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "wing_soldier";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_halberd", "skill_dive", "fallen", "rise"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new DiveGoal());
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "halberd", "skill_halberd", TELEGRAPH_CONE, 0.95, SoundEvents.TRIDENT_THROW));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.45));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    private EnemyDef.Skill diveSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(1.4, 1.2, 9.0, 14.0, java.util.Map.of()) : def.skill("dive", 1.4, 1.2, 9.0, 14.0);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    // ---------------------------------------------------------------- 急降下

    /** 急降下を始める（自動テストからも）。始めたら true。 */
    public boolean startDive(Vec3 at) {
        if (!(level() instanceof ServerLevel level) || diveTimer >= 0 || fallen > 0) {
            return false;
        }
        EnemyDef.Skill s = diveSkill();
        diveAt = at;
        diveTimer = Math.max(10, s.windupTicks());
        setBusy(diveTimer + 10);
        getNavigation().stop();
        faceTowards(at);
        playAction("skill_dive");
        GroundMarker.place(level, at, (float) s.param("radius", 3.0), diveTimer);
        setDeltaMovement(0.0, 0.9, 0.0);
        hasImpulse = true;
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.HOSTILE, 1.6F, 1.2F);
        return true;
    }

    /** 急降下が印へ落ちる。当たった人の数（自動テストからも）。 */
    public int landDive(List<ServerPlayer> players) {
        diveTimer = -1;
        if (!(level() instanceof ServerLevel level) || diveAt == null) {
            return 0;
        }
        EnemyDef.Skill s = diveSkill();
        startCooldown("dive", s.cooldownTicks());
        Vec3 at = diveAt;
        diveAt = null;
        moveTo(at.x, at.y, at.z, getYRot(), getXRot());
        setDeltaMovement(Vec3.ZERO);
        double r = s.param("radius", 3.0) + 0.4;
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
                continue;
            }
            double dx = p.getX() - at.x;
            double dz = p.getZ() - at.z;
            if (dx * dx + dz * dz <= r * r && Math.abs(p.getY() - at.y) < 3.0) {
                EnemyCombat.strike(this, p, s.power(), null);
                hit++;
            }
        }
        level.sendParticles(GOLD, at.x, at.y + 0.3, at.z, 50, r * 0.5, 0.2, r * 0.5, 0.0);
        level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.2, at.z, 20, r * 0.4, 0.1, r * 0.4, 0.05);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_THUNDER, SoundSource.HOSTILE, 0.8F, 1.6F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.8F, 1.4F);
        return hit;
    }

    private final class DiveGoal extends Goal {
        DiveGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (diveTimer >= 0 || fallen > 0 || isBusy() || !ready("dive") || !(getTarget() instanceof ServerPlayer target)) {
                return false;
            }
            double d = target.distanceTo(WingSoldier.this);
            return d >= 4.0 && d <= diveSkill().range() && target.onGround();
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
            if (diveTimer > 0 && diveAt != null) {
                faceTowards(diveAt);
                // 舞い上がって、印の上で止まる
                Vec3 v = getDeltaMovement();
                setDeltaMovement(v.x * 0.5, Math.max(v.y * 0.85, diveTimer > 8 ? 0.02 : -0.4), v.z * 0.5);
            }
            if (diveTimer >= 0 && --diveTimer <= 0 && level() instanceof ServerLevel level) {
                landDive(level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(24.0)));
            }
        }

        @Override
        public void stop() {
            if (diveTimer >= 0) {
                diveTimer = -1;
                diveAt = null;
            }
        }
    }

    // ---------------------------------------------------------------- 対の契り（名のある魔物）

    /** 対の契りを持つか（名のある魔物「双翼の天翼長」）。 */
    public boolean paired() {
        return behavior("pair_revive", 0.0) > 0.0;
    }

    /** 膝をついているか（打たれない）。 */
    public boolean isFallen() {
        return fallen > 0;
    }

    /** そばの、対の相手（同じ定義の、もう1体）。 */
    @Nullable
    public WingSoldier partner() {
        if (!paired()) {
            return null;
        }
        WingSoldier best = null;
        double d = 40.0 * 40.0;
        for (WingSoldier other : level().getEntitiesOfClass(WingSoldier.class, getBoundingBox().inflate(40.0))) {
            if (other != this && other.isAlive() && other.paired() && java.util.Objects.equals(other.enemyId(), enemyId())) {
                double e = other.distanceToSqr(this);
                if (e < d) {
                    d = e;
                    best = other;
                }
            }
        }
        return best;
    }

    @Override
    public void die(DamageSource source) {
        if (finishing || !paired() || !(level() instanceof ServerLevel level) || isRemoved()) {
            super.die(source);
            return;
        }
        WingSoldier other = partner();
        if (other != null && other.isFallen()) {
            // 相方も膝をついている：2体とも消える
            other.finish(source);
            super.die(source);
            return;
        }
        if (other == null) {
            super.die(source);
            return;
        }
        List<ServerPlayer> near = new java.util.ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (p.distanceTo(this) < 32.0) {
                near.add(p);
            }
        }
        // 12月6日：近くのだれかが「天翼長の誓い羽」を持っていれば、対の契りの時間が長くなる（ボスと同じ）
        fallen = jp.amemaru.lostconnection.enemy.boss.HeavenWing.pactTicks((int) Math.round(behavior("pair_revive", 10.0) * 20.0), near);
        setHealth(getMaxHealth());
        setEnemyHp(Math.max(1.0, getEnemyMaxHp() * 0.001));
        getNavigation().stop();
        clearTelegraph();
        diveTimer = -1;
        playAction("fallen");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ARMOR_EQUIP_CHAIN, SoundSource.HOSTILE, 1.4F, 0.6F);
        Component text = Component.translatable("message.amemaru.wing_soldier.fallen", (fallen + 19) / 20).withStyle(ChatFormatting.GOLD);
        for (ServerPlayer p : near) {
            p.displayClientMessage(text, true);
        }
    }

    /** 対の相方とともに消える。 */
    void finish(DamageSource source) {
        finishing = true;
        fallen = 0;
        setEnemyHp(0.0);
        if (!isRemoved() && !isDeadOrDying()) {
            setHealth(0.0F);
            die(source);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (fallen > 0 && !level().isClientSide()) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        return fallen > 0 ? 0.0 : 1.0;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || fallen <= 0 || !isAlive()) {
            return;
        }
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        WingSoldier other = partner();
        if (other != null && fallen % 10 == 0) {
            // 相方が呼び戻しを歌う：金の光の糸
            Vec3 a = position().add(0, 1.2, 0);
            Vec3 b = other.position().add(0, 1.6, 0);
            for (int i = 0; i <= 8; i++) {
                Vec3 p = a.lerp(b, i / 8.0);
                level.sendParticles(GOLD, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
            }
        }
        if (--fallen <= 0) {
            if (other == null) {
                finish(damageSources().generic());
                return;
            }
            setEnemyHp(getEnemyMaxHp() * behavior("revive_hp", 0.5));
            playAction("rise");
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), 30, 0.5, 0.8, 0.5, 0.05);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.6F, 1.4F);
            Component text = Component.translatable("message.amemaru.wing_soldier.revived").withStyle(ChatFormatting.RED);
            for (ServerPlayer p : level.players()) {
                if (p.distanceTo(this) < 32.0) {
                    p.displayClientMessage(text, true);
                }
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ARMOR_EQUIP_IRON;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PHANTOM_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 1.3F;
    }
}
