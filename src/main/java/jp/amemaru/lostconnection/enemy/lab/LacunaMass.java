package jp.amemaru.lostconnection.enemy.lab;

import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * 欠落の塊（14階の雑魚。Phase 0-A 9章の14階「欠落の塊（触れるとロスト状態）」）：ロストの発生地点から湧く、白い空白のかたまり。
 * 輪郭だけがかすかに揺れる【補完】。
 *
 * <ul>
 *   <li>ゆっくり近づき、触れた人（{@code behavior.contact}）を1秒ごとに少し打ち（{@code skills.touch}）、ロスト状態「乱れ」
 *       （{@code behavior.disorder_seconds} 秒）にする。{@code behavior.sever_chance} で「断線」も（{@code behavior.sever_seconds} 秒）。
 *       近づかずに倒す（遠くから・範囲の技）か、触れたら仲間と結び直す</li>
 *   <li>欠落の母塊（名のある魔物。{@code skills.birth}・{@code skills.pulse}）：小さな塊を {@code birth.count} 体産み落とし、白い脈動
 *       （まわりの円。当たると乱れ）を打つ</li>
 * </ul>
 */
public class LacunaMass extends AmemaruMob {
    private int pulseTimer = -1;
    private int births;

    public LacunaMass(EntityType<? extends LacunaMass> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "lacuna_mass";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_touch", "skill_birth", "skill_pulse"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MotherGoal());
        goalSelector.addGoal(2, new CreepGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.35));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 母塊か（小さな塊を産む）。 */
    public boolean mother() {
        EnemyDef def = def();
        return def != null && def.skills().containsKey("birth");
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        if (tickCount % 3 == 0) {
            level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + getBbHeight() * 0.6, getZ(), 2, getBbWidth() * 0.4,
                    getBbHeight() * 0.3, getBbWidth() * 0.4, 0.0);
        }
        if (tickCount % 20 == 0) {
            touch(level);
        }
        if (pulseTimer >= 0 && --pulseTimer <= 0) {
            landPulse();
        }
    }

    /** 触れている人を打ち、乱れにする（自動テストからも）。触れた人の数。 */
    public int touch(ServerLevel level) {
        EnemyDef def = def();
        if (def == null) {
            return 0;
        }
        double reach = behavior("contact", 1.3) + getBbWidth() / 2.0;
        EnemyDef.Skill touch = def.skill("touch", 0.5, 0.0, 1.0, reach);
        int n = 0;
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(reach, 1.0, reach))) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
                continue;
            }
            double dx = p.getX() - getX();
            double dz = p.getZ() - getZ();
            if (Math.sqrt(dx * dx + dz * dz) - p.getBbWidth() / 2.0 > reach) {
                continue;
            }
            EnemyCombat.strike(this, p, touch.power(), null);
            lose(p);
            n++;
        }
        if (n > 0) {
            playAction("skill_touch");
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 0.8F, 0.4F);
        }
        return n;
    }

    /** ロスト状態にする（乱れ。ときどき断線も）。 */
    private void lose(ServerPlayer p) {
        LostService.inflict(p, ModEffects.LOST_DISORDER.get(), (int) Math.round(behavior("disorder_seconds", 8.0) * 20.0));
        if (random.nextDouble() < behavior("sever_chance", 0.3)) {
            LostService.inflict(p, ModEffects.LOST_SEVER.get(), (int) Math.round(behavior("sever_seconds", 4.0) * 20.0));
        }
    }

    // ---------------------------------------------------------------- 母塊

    /** 小さな塊を産み落とす（自動テストからも）。産んだ数。 */
    public int birth() {
        EnemyDef def = def();
        if (!mother() || def == null || !(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill birth = def.skill("birth", 0.0, 0.8, 16.0, 12.0);
        startCooldown("birth", birth.cooldownTicks());
        playAction("skill_birth");
        int count = (int) Math.round(birth.param("count", 2.0));
        int cap = (int) Math.round(behavior("birth_cap", 6.0));
        long alive = level.getEntitiesOfClass(LacunaMass.class, getBoundingBox().inflate(24.0), m -> m != this && m.isAlive() && !m.mother()).size();
        int made = 0;
        for (int i = 0; i < count && alive + made < cap; i++) {
            LacunaMass child = (LacunaMass) getType().create(level);
            if (child == null) {
                continue;
            }
            double a = Math.PI * 2.0 * i / Math.max(1, count) + random.nextDouble();
            child.moveTo(getX() + Math.cos(a) * 2.5, getY(), getZ() + Math.sin(a) * 2.5, random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(child)) {
                child.moveTo(getX(), getY(), getZ(), random.nextFloat() * 360.0F, 0.0F);
            }
            child.setHome(BlockPos.containing(position()));
            child.setTransient(true);
            level.addFreshEntity(child);
            if (getTarget() instanceof ServerPlayer target) {
                child.addThreat(target, 1.0);
            }
            level.sendParticles(ParticleTypes.WHITE_ASH, child.getX(), child.getY() + 0.5, child.getZ(), 30, 0.4, 0.4, 0.4, 0.02);
            made++;
        }
        births += made;
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1.4F, 0.4F);
        return made;
    }

    /** 白い脈動の予兆を始める。 */
    public boolean startPulse() {
        EnemyDef def = def();
        if (!mother() || def == null || pulseTimer >= 0 || !(level() instanceof ServerLevel level)) {
            return false;
        }
        EnemyDef.Skill pulse = def.skill("pulse", 1.2, 1.6, 12.0, 7.0);
        pulseTimer = Math.max(10, pulse.windupTicks());
        setBusy(pulseTimer + 8);
        getNavigation().stop();
        playAction("skill_pulse");
        setTelegraph(TELEGRAPH_CIRCLE, pulseTimer, getYRot(), (float) pulse.range());
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.6F, 1.4F);
        return true;
    }

    /** 白い脈動を打つ（自動テストからも）。当たった人の数。 */
    public int landPulse() {
        pulseTimer = -1;
        clearTelegraph();
        EnemyDef def = def();
        if (def == null || !(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill pulse = def.skill("pulse", 1.2, 1.6, 12.0, 7.0);
        startCooldown("pulse", pulse.cooldownTicks());
        int n = 0;
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(pulse.range()))) {
            if (p.distanceTo(this) - p.getBbWidth() / 2.0 > pulse.range() || !p.isAlive() || p.isSpectator()) {
                continue;
            }
            if (EnemyCombat.strike(this, p, pulse.power(), null)) {
                lose(p);
                n++;
            }
        }
        for (int k = 0; k < 24; k++) {
            double a = Math.PI * 2.0 * k / 24.0;
            Vec3 at = position().add(Math.cos(a) * pulse.range(), 0.3, Math.sin(a) * pulse.range());
            level.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y, at.z, 4, 0.2, 0.2, 0.2, 0.0);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 0.8F, 1.6F);
        return n;
    }

    /** 産んだ数（自動テスト）。 */
    public int births() {
        return births;
    }

    /** 近づいて、触れる（体当たりの代わりに、そばに居続ける）。 */
    private final class CreepGoal extends Goal {
        private int repath;

        CreepGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && getTarget().isAlive() && !isReturning() && !LacunaMass.super.isBusy();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (getTarget() == null) {
                return;
            }
            getLookControl().setLookAt(getTarget(), 20.0F, 20.0F);
            if (--repath <= 0) {
                repath = 12;
                getNavigation().moveTo(getTarget(), 0.8);
            }
        }
    }

    /** 母塊：産む・脈動。 */
    private final class MotherGoal extends Goal {
        MotherGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!mother() || !(getTarget() instanceof ServerPlayer target) || LacunaMass.super.isBusy() || pulseTimer >= 0) {
                return false;
            }
            return ready("birth") || ready("pulse") && target.distanceTo(LacunaMass.this) < 7.0;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            if (ready("pulse") && getTarget() != null && getTarget().distanceTo(LacunaMass.this) < 7.0) {
                startPulse();
            } else {
                birth();
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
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
