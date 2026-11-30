package jp.amemaru.lostconnection.enemy.raid;

import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 白抜けの兵（ロストの軍勢の兵。街の襲撃【提案】）：白い霧が、昔の兵の形を取ったもの。ひびの入った灰色の胸当てとぼろの外套、
 * 鈍い白の剣。顔は白く抜けている。結界の柱か大結晶へ歩き、着いたら叩く（{@code behavior.pillar_wear}・{@code crystal_wear}）。
 * 近くの人（{@code stats.aggro_range}）には、前を斬る（{@code skills.slash}）。
 */
public class LostSoldier extends RaidEnemy {
    public LostSoldier(EntityType<? extends LostSoldier> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "lost_soldier";
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "slash", "attack", TELEGRAPH_CONE, 1.1, SoundEvents.PLAYER_ATTACK_SWEEP));
        goalSelector.addGoal(4, new MarchGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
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
        return SoundEvents.SOUL_ESCAPE;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.CHAIN_STEP, 0.4F, 0.8F);
    }
}
