package jp.amemaru.lostconnection.enemy.forge;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import jp.amemaru.lostconnection.tower.mine.HeatService;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * 自動槌（12階の雑魚。Phase 0-A 9章の12階「自動槌（固定された罠のような敵）」）：工房の柱に据えつけられた、黒い鉄の槌の腕。
 * 今も、決まった拍で金床を打ちつづけている【補完】。
 *
 * <ul>
 *   <li>動かない・押されない・吹き飛ばない。近づいた人の方へ腕を回し、前を打つ（{@code skills.slam}。前の扇に予兆。当たると熱がたまる）</li>
 *   <li>打ったあと {@code behavior.open_seconds} 秒は、腕が下りて継ぎ目が見える（受けるダメージ × {@code behavior.open_taken}）。
 *       ふだんは硬い（× {@code behavior.closed_taken}）。拍を読んで、打った直後に叩く</li>
 * </ul>
 */
public class AutoHammer extends AmemaruMob {
    private int openUntil = -1;

    public AutoHammer(EntityType<? extends AutoHammer> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "auto_hammer";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_slam"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new EnemyMeleeGoal(this, "slam", "skill_slam", TELEGRAPH_CONE, 0.0, SoundEvents.ANVIL_LAND));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 打った（クールダウンが始まった）：しばらく、腕が下りて弱い。 */
    @Override
    public void startCooldown(String skill, int ticks) {
        super.startCooldown(skill, ticks);
        if ("slam".equals(skill) && level() instanceof ServerLevel level) {
            openUntil = tickCount + (int) Math.round(behavior("open_seconds", 1.2) * 20);
            Vec3 at = position().add(Vec3.directionFromRotation(0.0F, getYRot()).scale(2.0));
            level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.2, at.z, 6, 0.6, 0.1, 0.6, 0.0);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 0.3, at.z, 8, 0.8, 0.1, 0.8, 0.02);
        }
    }

    /** 腕が下りて、継ぎ目が見えているか。 */
    public boolean open() {
        return tickCount <= openUntil;
    }

    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        return open() ? behavior("open_taken", 1.6) : behavior("closed_taken", 0.7);
    }

    @Override
    public void onSkillHit(String skill, ServerPlayer player) {
        super.onSkillHit(skill, player);
        if ("slam".equals(skill)) {
            EnemyDef def = def();
            HeatService.addHeat(player, def == null ? 8.0 : def.skill("slam", 1.2, 1.0, 2.4, 3.0).param("heat", 8.0));
        }
    }

    // 動かない・押されない
    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    protected boolean usesLeash() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && isAlive() && open() && random.nextInt(2) == 0) {
            level().addParticle(ParticleTypes.SMALL_FLAME, getRandomX(0.4), getY() + getBbHeight() * 0.7, getRandomZ(0.4), 0.0, 0.02, 0.0);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.CHAIN_STEP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ANVIL_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ANVIL_DESTROY;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.2F, 0.6F);
        }
    }
}
