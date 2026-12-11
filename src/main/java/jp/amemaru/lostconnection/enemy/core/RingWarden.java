package jp.amemaru.lostconnection.enemy.core;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import jp.amemaru.lostconnection.entity.GroundMarker;
import net.minecraft.ChatFormatting;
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
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 環の守り手（19階の雑魚。Phase 0-A 9章の19階「環の守り手」）【補完】：リンク・コアを守る、古代の防衛機構。暗い金属の体のまわりを、
 * 二つの環が回っている。名のある魔物「大いなる環の守り手」（{@code behavior.great}）も同じ体を借りる。
 *
 * <ul>
 *   <li>環の打ち（{@code skills.strike}。前の扇）</li>
 *   <li>環の投げ（{@code skills.throw}）：環を投げる。線の先（{@code range}）まで飛んで、戻ってくる（行きと帰りの2回当たる。
 *       {@code radius}）。大いなる環の守り手は、{@code count} 方向へ同時に（{@code spread} 度ずつ開く）</li>
 *   <li>環の守り（{@code skills.guard}）：環を速く回して {@code seconds} 秒守る。遠く（{@code near} ブロックより先）からの攻撃
 *       （矢・魔法）は {@code ranged} 倍。近くで打てば、ふつうに通る。大いなる環の守り手は、HPが半分を切ると {@code long_seconds} 秒</li>
 * </ul>
 */
public class RingWarden extends AmemaruMob {
    private static final EntityDataAccessor<Byte> DATA_FLAGS = SynchedEntityData.defineId(RingWarden.class, EntityDataSerializers.BYTE);
    private static final int FLAG_GUARD = 1;
    private static final int FLAG_THROWN = 2;
    private static final DustParticleOptions RING = new DustParticleOptions(new Vector3f(0.95F, 0.78F, 0.35F), 1.3F);

    private int throwTimer = -1;
    private int flight = -1;
    private int flightLength;
    private Vec3 throwFrom = Vec3.ZERO;
    private final List<Vec3> dirs = new ArrayList<>();
    private final List<Set<UUID>> hitOut = new ArrayList<>();
    private final List<Set<UUID>> hitBack = new ArrayList<>();
    private int guardTicks;
    private long toldAt = -1000L;

    public RingWarden(EntityType<? extends RingWarden> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_FLAGS, (byte) 0);
    }

    private boolean flag(int f) {
        return (entityData.get(DATA_FLAGS) & f) != 0;
    }

    private void setFlag(int f, boolean on) {
        byte b = entityData.get(DATA_FLAGS);
        entityData.set(DATA_FLAGS, (byte) (on ? b | f : b & ~f));
    }

    @Override
    public String assetName() {
        return "ring_warden";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_strike", "skill_throw", "skill_guard", "skill_catch"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ThrowGoal());
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "strike", "skill_strike", TELEGRAPH_CONE, 0.9, SoundEvents.ANVIL_PLACE));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.4));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 名のある魔物「大いなる環の守り手」か。 */
    public boolean great() {
        return behavior("great", 0.0) > 0.0;
    }

    public boolean guarding() {
        return flag(FLAG_GUARD);
    }

    /** 環を投げている途中か（手に環がない）。 */
    public boolean thrown() {
        return flag(FLAG_THROWN);
    }

    @Override
    public Map<String, Boolean> boneToggles() {
        return Map.of("rings", !thrown(), "guard_glow", guarding(), "crest", great());
    }

    private EnemyDef.Skill throwSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(1.2, 1.0, 7.0, 14.0, Map.of()) : def.skill("throw", 1.2, 1.0, 7.0, 14.0);
    }

    private EnemyDef.Skill guardSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(0.0, 0.3, 16.0, 0.0, Map.of()) : def.skill("guard", 0.0, 0.3, 16.0, 0.0);
    }

    // ---------------------------------------------------------------- 環の守り

    /** 環を速く回して守る（自動テストからも）。 */
    public void raiseGuard() {
        EnemyDef.Skill s = guardSkill();
        double seconds = great() && getEnemyHp() <= getEnemyMaxHp() * 0.5 ? s.param("long_seconds", 10.0) : s.param("seconds", 6.0);
        guardTicks = (int) Math.round(seconds * 20.0);
        setFlag(FLAG_GUARD, true);
        startCooldown("guard", s.cooldownTicks());
        playAction("skill_guard");
        if (level() instanceof ServerLevel level) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.2F, 1.4F);
        }
    }

    /** 環の守りの間、遠くからの攻撃（矢・魔法）は通りにくい。近くで打てば、ふつうに通る。 */
    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        if (!guarding() || attacker == null) {
            return 1.0;
        }
        EnemyDef.Skill s = guardSkill();
        if (attacker.distanceTo(this) - getBbWidth() / 2.0 > s.param("near", 4.5)) {
            if (attacker instanceof ServerPlayer p && level() instanceof ServerLevel level && level.getGameTime() - toldAt > 60) {
                toldAt = level.getGameTime();
                p.displayClientMessage(Component.translatable("message.amemaru.ring_warden.guard").withStyle(ChatFormatting.YELLOW), true);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 1.0F, 0.6F);
            }
            return s.param("ranged", 0.3);
        }
        return 1.0;
    }

    @Override
    public void onDamagedBy(@Nullable Entity attacker, double amount) {
        super.onDamagedBy(attacker, amount);
        // 遠くから打たれると、環の守りを始める
        if (attacker != null && !guarding() && ready("guard") && throwTimer < 0 && flight < 0 && isAlive()
                && attacker.distanceTo(this) > guardSkill().param("near", 4.5) + 1.0 && random.nextInt(3) == 0) {
            raiseGuard();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive() && random.nextInt(guarding() ? 1 : 4) == 0 && !thrown()) {
                double a = tickCount * (guarding() ? 0.5 : 0.15);
                for (int k = 0; k < 2; k++) {
                    double b = a + k * Math.PI;
                    level().addParticle(RING, getX() + Math.cos(b) * 1.1, getY() + 1.3 + k * 0.4, getZ() + Math.sin(b) * 1.1, 0.0, 0.0, 0.0);
                }
            }
            return;
        }
        if (!isAlive()) {
            return;
        }
        if (guardTicks > 0 && --guardTicks <= 0) {
            setFlag(FLAG_GUARD, false);
        }
        if (flight >= 0 && level() instanceof ServerLevel level) {
            tickFlight(level);
        }
    }

    // ---------------------------------------------------------------- 環の投げ

    /** 環を投げる構え（{@code at} へ向けて。自動テストからも）。始めたら true。 */
    public boolean startThrow(Vec3 at) {
        if (!(level() instanceof ServerLevel level) || throwTimer >= 0 || flight >= 0) {
            return false;
        }
        EnemyDef.Skill s = throwSkill();
        Vec3 d = at.subtract(position());
        Vec3 flat = new Vec3(d.x, 0.0, d.z);
        Vec3 main = flat.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0F, getYRot()) : flat.normalize();
        int count = Math.max(1, (int) Math.round(s.param("count", 1.0)));
        double spread = Math.toRadians(s.param("spread", 35.0));
        dirs.clear();
        for (int i = 0; i < count; i++) {
            double off = (i - (count - 1) / 2.0) * spread;
            dirs.add(new Vec3(main.x * Math.cos(off) - main.z * Math.sin(off), 0.0, main.x * Math.sin(off) + main.z * Math.cos(off)));
        }
        throwTimer = Math.max(10, s.windupTicks());
        setBusy(throwTimer + 6);
        getNavigation().stop();
        faceTowards(at);
        playAction("skill_throw");
        setTelegraph(TELEGRAPH_LINE, throwTimer, getYRot(), (float) s.range(), (float) (s.param("radius", 1.4) * 2.0));
        for (Vec3 dir : dirs) {
            if (dir != dirs.get(count / 2) || count % 2 == 0) {
                float yaw = (float) (Math.toDegrees(Math.atan2(-dir.x, dir.z)));
                GroundMarker.placeLane(level, position(), yaw, (float) s.range(), (float) (s.param("radius", 1.4) * 2.0), throwTimer);
            }
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ARMOR_EQUIP_CHAIN, SoundSource.HOSTILE, 1.2F, 0.7F);
        return true;
    }

    /** 環が手を離れる（予兆が終わった。自動テストからも）。 */
    public void release() {
        throwTimer = -1;
        clearTelegraph();
        EnemyDef.Skill s = throwSkill();
        throwFrom = position();
        flightLength = Math.max(4, (int) Math.round(s.range() / Math.max(0.2, s.param("speed", 0.9))));
        flight = 0;
        hitOut.clear();
        hitBack.clear();
        for (int i = 0; i < dirs.size(); i++) {
            hitOut.add(new HashSet<>());
            hitBack.add(new HashSet<>());
        }
        setFlag(FLAG_THROWN, true);
        startCooldown("throw", s.cooldownTicks());
        if (level() instanceof ServerLevel level) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_THROW, SoundSource.HOSTILE, 1.4F, 0.6F);
        }
    }

    /** 飛んでいる環の1 tick：線の先まで飛んで戻る。行きと帰りに1回ずつ当たる。 */
    private void tickFlight(ServerLevel level) {
        EnemyDef.Skill s = throwSkill();
        flight++;
        boolean back = flight > flightLength;
        double t = back ? Math.max(0.0, 2.0 - (double) flight / flightLength) : (double) flight / flightLength;
        double r = s.param("radius", 1.4);
        for (int i = 0; i < dirs.size(); i++) {
            Vec3 at = throwFrom.add(dirs.get(i).scale(s.range() * t)).add(0.0, 1.2, 0.0);
            level.sendParticles(RING, at.x, at.y, at.z, 4, 0.35, 0.1, 0.35, 0.0);
            if (flight % 3 == 0) {
                level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 2, 0.2, 0.1, 0.2, 0.0);
            }
            Set<UUID> hit = back ? hitBack.get(i) : hitOut.get(i);
            for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new net.minecraft.world.phys.AABB(at, at).inflate(r, 2.0, r))) {
                if (!p.isAlive() || p.isSpectator() || p.isCreative() || Math.hypot(p.getX() - at.x, p.getZ() - at.z) > r + 0.3) {
                    continue;
                }
                if (hit.add(p.getUUID())) {
                    EnemyCombat.strike(this, p, s.power(), null);
                }
            }
        }
        if (flight % 6 == 0) {
            level.playSound(null, throwFrom.x, throwFrom.y, throwFrom.z, SoundEvents.ELYTRA_FLYING, SoundSource.HOSTILE, 0.4F, 1.8F);
        }
        if (flight >= flightLength * 2) {
            flight = -1;
            setFlag(FLAG_THROWN, false);
            playAction("skill_catch");
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.6F, 1.6F);
        }
    }

    /** 自動テスト：飛んでいる環を、すぐに戻す。 */
    public void testFinishFlight() {
        if (flight >= 0) {
            flight = flightLength * 2 - 1;
        }
    }

    private final class ThrowGoal extends Goal {
        ThrowGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (throwTimer >= 0 || flight >= 0 || guarding() || !ready("throw") || isBusy() || !(getTarget() instanceof ServerPlayer target)) {
                return false;
            }
            double d = target.distanceTo(RingWarden.this);
            return d >= 4.0 && d <= throwSkill().range() && hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            return throwTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            if (getTarget() != null) {
                startThrow(getTarget().position());
            }
        }

        @Override
        public void tick() {
            getNavigation().stop();
            if (throwTimer >= 0 && --throwTimer <= 0) {
                release();
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BEACON_AMBIENT;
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
        return great() ? 0.6F : 0.85F;
    }
}
