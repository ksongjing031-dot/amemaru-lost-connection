package jp.amemaru.lostconnection.enemy.forge;

import jp.amemaru.lostconnection.enemy.CrystalBee;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.entity.CrystalNeedle;
import jp.amemaru.lostconnection.tower.mine.HeatService;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * 火花の精（12階の雑魚。Phase 0-A 9章の12階「火花の精」）：金床を打つたびに飛び散った火花が、消えずに集まって形になったもの。
 * 小さく、速い【補完】。
 *
 * <ul>
 *   <li>相手から少し離れた高さに浮き、火花の弾を吐く（11階の火喰いコウモリと同じ動き）。当たると熱が {@code behavior.heat} たまる</li>
 *   <li>倒れると、ぱっと爆ぜる（まわり {@code behavior.burst_radius} の人に熱が {@code behavior.burst_heat}）。冷却材の瓶で、すぐ消える</li>
 * </ul>
 */
public class SparkSprite extends CrystalBee {
    public SparkSprite(EntityType<? extends SparkSprite> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "spark_sprite";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_needle"};
    }

    @Override
    public int projectileStyle() {
        return CrystalNeedle.STYLE_EMBER;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    @Override
    public void onStruck(ServerPlayer player, double coefficient) {
        HeatService.addHeat(player, behavior("heat", 5.0));
    }

    /** 冷却材の瓶が当たった：すぐ消える。 */
    public void quench(ServerPlayer by) {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.4, getZ(), 10, 0.3, 0.3, 0.3, 0.02);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 1.0F, 1.4F);
        }
        setEnemyHp(Math.min(getEnemyHp(), 0.01));
        hurt(damageSources().playerAttack(by), getMaxHealth() * 4.0F);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            double radius = behavior("burst_radius", 3.0);
            level.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.3, getZ(), 8, 0.4, 0.3, 0.4, 0.0);
            level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.3, getZ(), 16, 0.6, 0.4, 0.6, 0.05);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.HOSTILE, 0.8F, 1.6F);
            for (ServerPlayer player : level.players()) {
                if (!player.isSpectator() && player.distanceTo(this) <= radius) {
                    HeatService.addHeat(player, behavior("burst_heat", 8.0));
                }
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && isAlive() && random.nextInt(2) == 0) {
            level().addParticle(ParticleTypes.SMALL_FLAME, getRandomX(0.4), getY() + getBbHeight() * 0.5, getRandomZ(0.4), 0.0, -0.01, 0.0);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.FIRE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BLAZE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.FIRE_EXTINGUISH;
    }

    @Override
    public float getVoicePitch() {
        return 1.6F + (random.nextFloat() - 0.5F) * 0.2F;
    }
}
