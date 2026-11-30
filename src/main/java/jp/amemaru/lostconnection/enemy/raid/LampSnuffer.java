package jp.amemaru.lostconnection.enemy.raid;

import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.raid.TownRaidEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * 灯消し（ロストの軍勢の小さな影。街の襲撃【提案】）：灰色の羽の、白い小さな影。長い柄の先に、釣り鐘の形の「火消しの笠」を
 * 抱えて飛ぶ。人は襲わない（攻撃は0）。いちばん近い、ともっている結晶灯へ飛び、頭の上で笠をかぶせて
 * （{@code behavior.snuff_seconds} 秒）灯を消す。消している間に打たれると、はじかれてやり直す。近くに灯がなくなると、霧に消える。
 */
public class LampSnuffer extends RaidEnemy {
    private int snuffTicks;
    private int idleTicks;
    private int flinch;

    public LampSnuffer(EntityType<? extends LampSnuffer> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
    }

    @Override
    public String assetName() {
        return "lamp_snuffer";
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.setCanPassDoors(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SnuffGoal());
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_snuff"};
    }

    /** 人は狙わない。 */
    @Nullable
    @Override
    protected ServerPlayer findAggroTarget(ServerLevel level) {
        return null;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(null);
    }

    /** 消している途中か（自動テスト・見た目）。 */
    public int snuffTicks() {
        return snuffTicks;
    }

    @Override
    public void onDamagedBy(@Nullable Entity attacker, double amount) {
        super.onDamagedBy(attacker, amount);
        if (snuffTicks > 0 && level() instanceof ServerLevel level) {
            // はじかれて、やり直す
            snuffTicks = 0;
            flinch = 16;
            level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.4, getZ(), 6, 0.2, 0.2, 0.2, 0.02);
            setDeltaMovement(getDeltaMovement().add(0.0, 0.25, 0.0));
        }
    }

    private int snuffNeeded() {
        EnemyDef def = def();
        return (int) Math.round((def == null ? 3.0 : def.behavior("snuff_seconds", 3.0)) * 20.0);
    }

    /** 灯へ飛んで、笠をかぶせる。 */
    private final class SnuffGoal extends Goal {
        SnuffGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return true;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!(level() instanceof ServerLevel level)) {
                return;
            }
            if (flinch > 0) {
                flinch--;
                return;
            }
            Vec3 point = objectivePoint();
            if (objective() != Objective.LAMP || point == null || !TownRaidEvent.lampLit(objectiveKey())) {
                snuffTicks = 0;
                if (!TownRaidEvent.nextLamp(LampSnuffer.this)) {
                    // 近くに灯がない：漂って、しばらくしたら霧に消える
                    if (++idleTicks > 200) {
                        level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.4, getZ(), 10, 0.3, 0.3, 0.3, 0.02);
                        discard();
                    }
                    return;
                }
                idleTicks = 0;
                point = objectivePoint();
                if (point == null) {
                    return;
                }
            }
            Vec3 hover = point.add(0.0, 1.25, 0.0);
            double distance = position().distanceTo(hover);
            if (distance > 1.0) {
                getMoveControl().setWantedPosition(hover.x, hover.y, hover.z, distance > 24.0 ? 1.4 : 1.0);
                getLookControl().setLookAt(point.x, point.y, point.z, 30.0F, 30.0F);
                if (snuffTicks > 0) {
                    snuffTicks = Math.max(0, snuffTicks - 2);
                }
                return;
            }
            getMoveControl().setWantedPosition(hover.x, hover.y, hover.z, 0.2);
            if (snuffTicks == 0) {
                playAction("skill_snuff");
                level.playSound(null, point.x, point.y, point.z, SoundEvents.CANDLE_EXTINGUISH, SoundSource.HOSTILE, 0.8F, 0.6F);
            }
            snuffTicks++;
            if (snuffTicks % 4 == 0) {
                level.sendParticles(ParticleTypes.SMOKE, point.x, point.y + 0.6, point.z, 3, 0.25, 0.15, 0.25, 0.01);
                level.sendParticles(ParticleTypes.WHITE_ASH, point.x, point.y + 0.8, point.z, 4, 0.3, 0.2, 0.3, 0.0);
            }
            if (snuffTicks >= snuffNeeded()) {
                snuffTicks = 0;
                TownRaidEvent.snuffLamp(LampSnuffer.this, objectiveKey());
            }
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PHANTOM_FLAP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VEX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VEX_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }
}
