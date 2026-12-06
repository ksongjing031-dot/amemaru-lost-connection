package jp.amemaru.lostconnection.enemy.raid;

import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.raid.TownRaidEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * 柱かじり（ロストの軍勢の大きな獣。街の襲撃【提案】）：白い石のような霧の体の、背の低い大きな獣。幅の広いあごで、結界の柱を
 * かじる。人は追わない（いちばん近い柱へまっすぐ歩き、かじり続ける）。そばに立つ人は、ときどき体を振って払う
 * （{@code skills.swipe}。まわり全部）。
 *
 * <ul>
 *   <li>大かじり（{@code behavior.big_bite_interval} 秒ごと）：あごを大きく開いて溜める（崩せる構え。高い鈴の音）。溜めの間に
 *       よろめきを当てるか、最大HPの {@code big_bite_break} の割合を削ると止まり、{@code stagger_seconds} 秒よろける
 *       （受けるダメージ ×{@code stagger_taken}）。止められないと、柱の耐久を {@code big_bite} 削る</li>
 * </ul>
 */
public class PillarGnawer extends RaidEnemy {
    private int biteClock;
    private int staggered;
    private boolean stancing;
    private int swipeWindup = -1;

    public PillarGnawer(EntityType<? extends PillarGnawer> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "pillar_gnawer";
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(4, new MarchGoal());
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_charge", "skill_bite", "skill_swipe", "skill_stagger"};
    }

    @Override
    protected double marchSpeed() {
        return 0.9;
    }

    @Override
    protected String strikeAnimation() {
        return "attack";
    }

    @Override
    protected int strikeInterval() {
        return 24;
    }

    /** 人は追わない。 */
    @Nullable
    @Override
    protected ServerPlayer findAggroTarget(ServerLevel level) {
        return null;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(null);
    }

    public boolean stancing() {
        return stancing;
    }

    public boolean isStaggered() {
        return staggered > 0;
    }

    @Override
    public double damageTakenMultiplier(@Nullable net.minecraft.world.entity.Entity attacker) {
        EnemyDef def = def();
        return staggered > 0 ? (def == null ? 1.5 : def.behavior("stagger_taken", 1.5)) : 1.0;
    }

    @Override
    public boolean inOpening() {
        return staggered > 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        EnemyDef def = def();
        if (def == null) {
            return;
        }
        if (staggered > 0) {
            staggered--;
            getNavigation().stop();
            if (staggered % 10 == 0) {
                level.sendParticles(ParticleTypes.CRIT, getX(), getY() + getBbHeight() + 0.3, getZ(), 4, 0.4, 0.1, 0.4, 0.05);
            }
            return;
        }
        tickSwipe(level, def);
        if (stancing) {
            getNavigation().stop();
            int result = tickStance();
            if (tickCount % 5 == 0 && objectivePoint() != null) {
                Vec3 p = objectivePoint();
                level.sendParticles(ParticleTypes.WHITE_ASH, p.x, p.y, p.z, 8, 0.4, 0.6, 0.4, 0.0);
            }
            if (result == STANCE_BROKEN) {
                stancing = false;
                clearTelegraph();
                staggered = (int) Math.round(def.behavior("stagger_seconds", 4.0) * 20.0);
                setBusy(staggered);
                playAction("skill_stagger");
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHIELD_BREAK, SoundSource.HOSTILE, 1.2F, 0.7F);
                for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(16.0))) {
                    p.displayClientMessage(Component.translatable("message.amemaru.raid.gnawer_broken").withStyle(ChatFormatting.AQUA), true);
                }
            } else if (result == STANCE_DONE) {
                stancing = false;
                clearTelegraph();
                playAction("skill_bite");
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 1.4F, 0.6F);
                Vec3 p = objectivePoint();
                if (p != null) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.QUARTZ_PILLAR.defaultBlockState()),
                            p.x, p.y, p.z, 40, 0.5, 0.8, 0.5, 0.2);
                }
                TownRaidEvent.bigBite(this, def.behavior("big_bite", 25.0));
            }
            return;
        }
        if (atObjective() && objective() == Objective.PILLAR && !isBusy()) {
            if (++biteClock >= (int) Math.round(def.behavior("big_bite_interval", 14.0) * 20.0)) {
                biteClock = 0;
                stancing = true;
                int windup = (int) Math.round(def.behavior("big_bite_windup", 2.5) * 20.0);
                beginStance(level, windup, getEnemyMaxHp() * def.behavior("big_bite_break", 0.06));
                setBusy(windup + 4);
                playAction("skill_charge");
                setTelegraph(TELEGRAPH_WINDUP, windup, getYRot(), 0.0F);
            }
        } else {
            biteClock = Math.max(0, biteClock - 1);
        }
    }

    /** そばに立つ人を、体を振って払う（予兆のあと、まわり全部）。 */
    private void tickSwipe(ServerLevel level, EnemyDef def) {
        EnemyDef.Skill skill = def.skill("swipe", 1.1, 1.0, 6.0, 3.2);
        if (swipeWindup >= 0) {
            if (swipeWindup-- == 0) {
                clearTelegraph();
                double range = skill.range() + 0.5;
                AABB box = getBoundingBox().inflate(range, 1.5, range);
                for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, box)) {
                    if (player.position().distanceTo(position()) - player.getBbWidth() / 2.0 <= range + getBbWidth() / 2.0) {
                        EnemyCombat.strike(this, player, skill.power(), null);
                    }
                }
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ATTACK, SoundSource.HOSTILE, 1.0F, 1.2F);
                startCooldown("swipe", skill.cooldownTicks());
            }
            return;
        }
        if (stancing || !ready("swipe") || isBusy()) {
            return;
        }
        double range = skill.range() + getBbWidth() / 2.0;
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(range, 1.5, range))) {
            if (player.isAlive() && !player.isCreative() && !player.isSpectator()) {
                swipeWindup = Math.max(1, skill.windupTicks());
                setBusy(swipeWindup + 6);
                playAction("skill_swipe");
                setTelegraph(TELEGRAPH_CIRCLE, swipeWindup, getYRot(), (float) skill.range());
                return;
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.RAVAGER_STEP, 0.6F, 0.8F);
    }
}
