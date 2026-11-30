package jp.amemaru.lostconnection.enemy.raid;

import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.entity.CrystalNeedle;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * 霧の射手（ロストの軍勢の弓兵。街の襲撃【提案】）：やせた白い影が、白い霧の弓を引く。外の軍勢にまじって来て、北門の外や塔の道の
 * 決まった所で待ち（{@code HOLD}）、近づく人を遠くから射る（{@code skills.shot}。弦が白く光る予兆のあとに、霧の矢）。
 * 近づかれると、保つ距離（{@code behavior.keep_distance}）まで下がる。
 */
public class MistArcher extends RaidEnemy {
    public MistArcher(EntityType<? extends MistArcher> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "mist_archer";
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new ShootGoal());
        goalSelector.addGoal(4, new MarchGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_shot"};
    }

    @Override
    public int projectileStyle() {
        return CrystalNeedle.STYLE_MIST;
    }

    /** 離れて射る（相手が近すぎれば下がる。見えていなければ近づく）。 */
    private final class ShootGoal extends Goal {
        private int windup = -1;
        private int repath;

        ShootGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && def() != null;
        }

        @Override
        public boolean canContinueToUse() {
            return windup >= 0 || canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            if (windup >= 0) {
                clearTelegraph();
            }
            windup = -1;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            EnemyDef def = def();
            LivingEntity target = getTarget();
            if (def == null || target == null) {
                return;
            }
            EnemyDef.Skill skill = def.skill("shot", 0.9, 1.0, 3.2, 18.0);
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (windup >= 0) {
                getNavigation().stop();
                faceTowards(target.position());
                if (windup-- == 0) {
                    clearTelegraph();
                    Vec3 from = position().add(0.0, getBbHeight() * 0.75, 0.0);
                    Vec3 lead = target.getDeltaMovement().multiply(3.0, 0.0, 3.0);
                    Vec3 to = target.position().add(0.0, target.getBbHeight() * 0.6, 0.0).add(lead);
                    CrystalNeedle.shoot(MistArcher.this, from, to.subtract(from), skill.param("speed", 1.1), skill.power());
                    level().playSound(null, getX(), getY(), getZ(), SoundEvents.ARROW_SHOOT, SoundSource.HOSTILE, 1.0F, 0.7F);
                    startCooldown("shot", skill.cooldownTicks());
                }
                return;
            }
            double distance = distanceTo(target);
            double keep = def.behavior("keep_distance", 9.0);
            if (distance <= skill.range() && hasLineOfSight(target) && ready("shot") && !isBusy()) {
                getNavigation().stop();
                windup = Math.max(1, skill.windupTicks());
                setBusy(windup + 6);
                playAction("skill_shot");
                setTelegraph(TELEGRAPH_LINE, windup, getYRot(), (float) skill.range());
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.CROSSBOW_LOADING_MIDDLE, SoundSource.HOSTILE, 0.9F, 0.6F);
                return;
            }
            if (--repath > 0) {
                return;
            }
            repath = 10;
            if (distance < keep - 3.0) {
                // 近すぎる：相手から離れる方へ
                Vec3 away = position().subtract(target.position()).multiply(1.0, 0.0, 1.0);
                away = away.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : away.normalize();
                Vec3 to = position().add(away.scale(5.0));
                getNavigation().moveTo(to.x, to.y, to.z, 1.2);
            } else if (distance > skill.range() * 0.9 || !hasLineOfSight(target)) {
                getNavigation().moveTo(target, 1.0);
            } else {
                getNavigation().stop();
            }
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SOUL_ESCAPE;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOOL_STEP, 0.4F, 0.8F);
    }
}
