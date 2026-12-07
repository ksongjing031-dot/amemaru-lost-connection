package jp.amemaru.lostconnection.enemy.raid;

import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import jp.amemaru.lostconnection.raid.TownRaidEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * 白い角笛の旗手（ロストの軍勢の頭。街の襲撃の最後の波【提案】）：背の高い白い騎士の形の霧。ぼろぼろの白い旗と、骨のような
 * 白い角笛。顔は白く抜けている。外の軍勢の先頭に立って、北門から大結晶へ歩く。
 *
 * <ul>
 *   <li>旗の薙ぎ払い（{@code skills.sweep}。前の広い扇）</li>
 *   <li>白い角笛（{@code behavior.horn_interval} 秒ごと）：角笛を構える（崩せる構え。低い角笛の音＝広い範囲の合図）。溜めの間に
 *       よろめきを当てるか、最大HPの {@code horn_break} の割合を削ると止まり、{@code stagger_seconds} 秒よろける。止められないと、
 *       まわり {@code horn_range} のロストの軍勢が奮い立ち（攻撃 ×{@code horn_power}、{@code horn_seconds} 秒）、
 *       白抜けの兵を {@code horn_call} 体呼ぶ</li>
 *   <li>倒れると、外の軍勢が散っていき、大結晶の光が少し戻る（{@link TownRaidEvent}）</li>
 * </ul>
 */
public class LostHerald extends RaidEnemy {
    private int hornClock;
    private boolean stancing;
    private int staggered;

    public LostHerald(EntityType<? extends LostHerald> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "lost_herald";
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "sweep", "attack", TELEGRAPH_CONE, 1.0, SoundEvents.PLAYER_ATTACK_SWEEP));
        goalSelector.addGoal(4, new MarchGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_horn", "skill_stagger"};
    }

    /** 角笛で呼ぶ兵（12月7日：白の軍勢の大旗手は、白の軍勢の兵を呼ぶ）。 */
    public net.minecraft.resources.ResourceLocation callEnemy() {
        return jp.amemaru.lostconnection.AmemaruMod.id("lost_soldier");
    }

    /** 角笛が鳴ったときの知らせ（12月7日：白の軍勢の大旗手は、白い大旗）。 */
    public String hornMessage() {
        return "message.amemaru.raid.horn";
    }

    /** 角笛を止めたときの知らせ。 */
    protected String hornBrokenMessage() {
        return "message.amemaru.raid.horn_broken";
    }

    @Override
    protected double marchSpeed() {
        return 0.85;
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
        if (tickCount % 6 == 0) {
            // 旗から落ちる白い灰
            level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + getBbHeight() * 0.9, getZ(), 3, 0.5, 0.4, 0.5, 0.0);
        }
        if (staggered > 0) {
            staggered--;
            getNavigation().stop();
            return;
        }
        if (stancing) {
            getNavigation().stop();
            int result = tickStance();
            if (tickCount % 4 == 0) {
                level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + getBbHeight() * 0.85, getZ(), 2, 0.3, 0.2, 0.3, 0.01);
            }
            if (result == STANCE_BROKEN) {
                stancing = false;
                clearTelegraph();
                staggered = (int) Math.round(def.behavior("stagger_seconds", 4.0) * 20.0);
                setBusy(staggered);
                playAction("skill_stagger");
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHIELD_BREAK, SoundSource.HOSTILE, 1.4F, 0.6F);
                for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(24.0))) {
                    p.displayClientMessage(Component.translatable(hornBrokenMessage()).withStyle(ChatFormatting.AQUA), true);
                }
            } else if (result == STANCE_DONE) {
                stancing = false;
                clearTelegraph();
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 3.0F, 0.7F);
                level.sendParticles(ParticleTypes.SONIC_BOOM, getX(), getY() + getBbHeight() * 0.8, getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                TownRaidEvent.heraldHorn(this, def.behavior("horn_range", 20.0), def.behavior("horn_power", 1.3),
                        (int) Math.round(def.behavior("horn_seconds", 20.0) * 20.0), (int) Math.round(def.behavior("horn_call", 3.0)));
            }
            return;
        }
        int interval = (int) Math.round(def.behavior("horn_interval", 25.0) * 20.0);
        if (++hornClock >= interval && !isBusy()) {
            hornClock = 0;
            stancing = true;
            int windup = (int) Math.round(def.behavior("horn_windup", 2.5) * 20.0);
            beginStance(level, windup, getEnemyMaxHp() * def.behavior("horn_break", 0.04));
            cue(level, Cue.AREA);
            setBusy(windup + 4);
            playAction("skill_horn");
            setTelegraph(TELEGRAPH_WINDUP, windup, getYRot(), 0.0F);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SOUL_ESCAPE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WITHER_SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_SKELETON_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.NETHERITE_BLOCK_STEP, 0.6F, 0.7F);
    }
}
