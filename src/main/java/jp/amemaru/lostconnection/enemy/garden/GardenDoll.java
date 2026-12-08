package jp.amemaru.lostconnection.enemy.garden;

import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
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

import java.util.EnumSet;
import java.util.List;

/**
 * 庭師人形（17階の雑魚。Phase 0-A 9章の17階「庭師人形」）【補完】：記憶の庭園の手入れをつづける、白い陶器の人形。大きな剪定鋏。
 * 名のある魔物「庭師頭」（{@code behavior.head}）も同じ体を借りる。
 *
 * <ul>
 *   <li>刈りこみ（{@code skills.shears}。前の扇）</li>
 *   <li>踏みこみ刈り（{@code skills.lunge}）：少し離れた人へ向けて線の印を出し、予兆のあとで線の上をまっすぐ踏みこみながら刈る
 *       （{@code width}）。線の外へ出ればよけられる</li>
 *   <li>剪定の嵐（庭師頭だけ。{@code skills.spin}）：まわりの円を、鋏を開いて回りながら刈る</li>
 *   <li>呼び集め（庭師頭だけ。{@code behavior.call_count}）：HPが半分を切ると一度だけ、庭師人形を呼ぶ</li>
 * </ul>
 */
public class GardenDoll extends AmemaruMob {
    private int lungeTimer = -1;
    private Vec3 lungeDir = Vec3.ZERO;
    private int spinTimer = -1;
    private boolean called;

    public GardenDoll(EntityType<? extends GardenDoll> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "garden_doll";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_shears", "skill_lunge", "skill_spin", "skill_call"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SpinGoal());
        goalSelector.addGoal(1, new LungeGoal());
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "shears", "skill_shears", TELEGRAPH_CONE, 0.95, SoundEvents.SHEEP_SHEAR));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.4));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 名のある魔物「庭師頭」か。 */
    public boolean head() {
        return behavior("head", 0.0) > 0.0;
    }

    private EnemyDef.Skill lungeSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(1.3, 1.1, 8.0, 9.0, java.util.Map.of()) : def.skill("lunge", 1.3, 1.1, 8.0, 9.0);
    }

    private EnemyDef.Skill spinSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(1.4, 1.4, 12.0, 4.5, java.util.Map.of()) : def.skill("spin", 1.4, 1.4, 12.0, 4.5);
    }

    // ---------------------------------------------------------------- 踏みこみ刈り

    /** 踏みこみ刈りを始める（{@code at} へ向けて。自動テストからも）。始めたら true。 */
    public boolean startLunge(Vec3 at) {
        if (!(level() instanceof ServerLevel level) || lungeTimer >= 0 || spinTimer >= 0) {
            return false;
        }
        EnemyDef.Skill s = lungeSkill();
        Vec3 d = at.subtract(position());
        Vec3 flat = new Vec3(d.x, 0.0, d.z);
        lungeDir = flat.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0F, getYRot()) : flat.normalize();
        lungeTimer = Math.max(10, s.windupTicks());
        setBusy(lungeTimer + 10);
        getNavigation().stop();
        faceTowards(at);
        playAction("skill_lunge");
        setTelegraph(TELEGRAPH_LINE, lungeTimer, getYRot(), (float) s.range(), (float) s.param("width", 1.6));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.HOSTILE, 1.4F, 0.6F);
        return true;
    }

    /** 踏みこみ刈りが打つ（線の上の人）。当たった人の数（自動テストからも）。 */
    public int landLunge(List<ServerPlayer> players) {
        lungeTimer = -1;
        clearTelegraph();
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = lungeSkill();
        startCooldown("lunge", s.cooldownTicks());
        double length = s.range();
        double half = s.param("width", 1.6) / 2.0 + 0.4;
        Vec3 from = position();
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
                continue;
            }
            Vec3 rel = p.position().subtract(from);
            double along = rel.x * lungeDir.x + rel.z * lungeDir.z;
            double side = Math.abs(rel.x * lungeDir.z - rel.z * lungeDir.x);
            if (along >= -0.5 && along <= length + 0.5 && side <= half && Math.abs(rel.y) < 3.0) {
                EnemyCombat.strike(this, p, s.power(), null);
                hit++;
            }
        }
        // 線の先まで踏みこむ（壁があれば手前で止まる）
        Vec3 to = from.add(lungeDir.scale(Math.max(0.0, length - 1.0)));
        setDeltaMovement(lungeDir.scale(Math.min(1.6, length * 0.18)).add(0.0, 0.1, 0.0));
        hasImpulse = true;
        for (int k = 1; k < (int) length; k++) {
            Vec3 p = from.add(lungeDir.scale(k));
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y + 1.0, p.z, 1, 0.1, 0.1, 0.1, 0.0);
        }
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, to.x, to.y + 1.0, to.z, 12, 0.6, 0.4, 0.6, 0.02);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.4F, 1.2F);
        return hit;
    }

    // ---------------------------------------------------------------- 剪定の嵐（庭師頭）

    /** 剪定の嵐を始める（自動テストからも）。 */
    public boolean startSpin() {
        if (!(level() instanceof ServerLevel level) || spinTimer >= 0 || lungeTimer >= 0) {
            return false;
        }
        EnemyDef.Skill s = spinSkill();
        spinTimer = Math.max(10, s.windupTicks());
        setBusy(spinTimer + 10);
        getNavigation().stop();
        playAction("skill_spin");
        setTelegraph(TELEGRAPH_CIRCLE, spinTimer, getYRot(), (float) (s.range() + getBbWidth() / 2.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.HOSTILE, 1.6F, 0.5F);
        return true;
    }

    /** 剪定の嵐が打つ。当たった人の数（自動テストからも）。 */
    public int landSpin(List<ServerPlayer> players) {
        spinTimer = -1;
        clearTelegraph();
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = spinSkill();
        startCooldown("spin", s.cooldownTicks());
        double r = s.range() + getBbWidth() / 2.0 + 0.4;
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
                continue;
            }
            Vec3 rel = p.position().subtract(position());
            if (rel.x * rel.x + rel.z * rel.z <= r * r && Math.abs(rel.y) < 3.5) {
                EnemyCombat.strike(this, p, s.power(), null);
                hit++;
            }
        }
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, getX(), getY() + 1.0, getZ(), 8, r * 0.4, 0.2, r * 0.4, 0.0);
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, getX(), getY() + 1.0, getZ(), 40, r * 0.5, 0.4, r * 0.5, 0.05);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.8F, 0.7F);
        return hit;
    }

    // ---------------------------------------------------------------- 呼び集め（庭師頭）

    @Override
    public void onDamagedBy(@javax.annotation.Nullable net.minecraft.world.entity.Entity attacker, double amount) {
        super.onDamagedBy(attacker, amount);
        if (!called && head() && getEnemyHp() <= getEnemyMaxHp() * 0.5 && level() instanceof ServerLevel level && isAlive()) {
            called = true;
            callHelpers(level);
        }
    }

    /** 庭師人形を {@code behavior.call_count} 体呼ぶ。呼んだ数。 */
    public int callHelpers(ServerLevel level) {
        int n = (int) Math.round(behavior("call_count", 2.0));
        int made = 0;
        playAction("skill_call");
        for (int i = 0; i < n; i++) {
            GardenDoll doll = ModEntities.GARDEN_DOLL.get().create(level);
            if (doll == null) {
                continue;
            }
            double a = Math.PI * 2.0 * i / Math.max(1, n) + random.nextDouble() * 0.5;
            Vec3 at = position().add(Math.cos(a) * 3.0, 0.0, Math.sin(a) * 3.0);
            doll.moveTo(at.x, at.y, at.z, getYRot(), 0.0F);
            doll.setTransient(true);
            doll.finalizeSpawn(level, level.getCurrentDifficultyAt(blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
            level.addFreshEntity(doll);
            if (getTarget() != null) {
                doll.setTarget(getTarget());
            }
            made++;
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.4F, 1.4F);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(24.0))) {
            p.displayClientMessage(Component.translatable("message.amemaru.garden_doll.call").withStyle(ChatFormatting.YELLOW), true);
        }
        return made;
    }

    private final class LungeGoal extends Goal {
        LungeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (lungeTimer >= 0 || !ready("lunge") || isBusy() || !(getTarget() instanceof ServerPlayer target)) {
                return false;
            }
            double d = target.distanceTo(GardenDoll.this);
            return d >= 3.5 && d <= lungeSkill().range();
        }

        @Override
        public boolean canContinueToUse() {
            return lungeTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            if (getTarget() != null) {
                startLunge(getTarget().position());
            }
        }

        @Override
        public void tick() {
            getNavigation().stop();
            if (lungeTimer >= 0 && --lungeTimer <= 0 && level() instanceof ServerLevel level) {
                landLunge(level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(lungeSkill().range() + 2.0)));
            }
        }
    }

    private final class SpinGoal extends Goal {
        SpinGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return head() && spinTimer < 0 && ready("spin") && !isBusy() && getTarget() instanceof ServerPlayer target
                    && target.distanceTo(GardenDoll.this) <= spinSkill().range() + getBbWidth() / 2.0;
        }

        @Override
        public boolean canContinueToUse() {
            return spinTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            startSpin();
        }

        @Override
        public void tick() {
            getNavigation().stop();
            if (spinTimer >= 0 && --spinTimer <= 0 && level() instanceof ServerLevel level) {
                landSpin(level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(spinSkill().range() + 3.0)));
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WOOD_STEP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.GLASS_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GLASS_BREAK;
    }

    @Override
    public float getVoicePitch() {
        return 1.3F;
    }
}
