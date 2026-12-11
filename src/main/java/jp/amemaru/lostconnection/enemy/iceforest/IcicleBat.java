package jp.amemaru.lostconnection.enemy.iceforest;

import jp.amemaru.lostconnection.combat.PlayerColdService;
import jp.amemaru.lostconnection.enemy.CrystalBee;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/**
 * つらら蝙蝠（7階の雑魚。Phase 0-A 9章の7階）：氷の木々の枝から舞い降りる蝙蝠。相手から少し離れた高さに浮き、翼を広げて
 * つららを撃つ（1階の結晶蜂と同じ動き。{@code needle}）。つららに当たると凍える【補完】。
 *
 * <p>11月30日（7階の追跡のできごと「鏡のかけらを抱えたつらら蝙蝠」【提案】）：巣があると、だれも狙わず、人が気づく距離に来るか
 * 傷つくと、巣へ飛んで逃げる（2.5秒飛んで、1.5秒止まる【補完】。6階の凍て鳥と同じ動き。{@link jp.amemaru.lostconnection.enemy.ai.DenFlight}）。</p>
 */
public class IcicleBat extends CrystalBee implements jp.amemaru.lostconnection.enemy.DenRunner {
    /** 巣へ飛んで逃げる動き。動きの登録は親の作り始めに呼ばれるので、初めて使うときに作る（初めの値を書かない）。 */
    private jp.amemaru.lostconnection.enemy.ai.DenFlight flight;

    public IcicleBat(EntityType<? extends IcicleBat> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, flight().goal());
    }

    private jp.amemaru.lostconnection.enemy.ai.DenFlight flight() {
        if (flight == null) {
            flight = new jp.amemaru.lostconnection.enemy.ai.DenFlight(this, 50, 30, ParticleTypes.SNOWFLAKE, SoundEvents.BAT_TAKEOFF);
        }
        return flight;
    }

    @Override
    public void setDen(@Nullable net.minecraft.core.BlockPos den, double notice) {
        flight().setDen(den, notice);
    }

    @Override
    @Nullable
    public net.minecraft.core.BlockPos den() {
        return flight().den();
    }

    @Override
    public boolean running() {
        return flight().running();
    }

    @Override
    public void setTarget(@Nullable net.minecraft.world.entity.LivingEntity target) {
        // 逃げる蝙蝠は、だれも狙わない
        if (target != null && flight().blocksTarget()) {
            return;
        }
        super.setTarget(target);
    }

    @Override
    protected boolean usesLeash() {
        return flight().den() == null && super.usesLeash();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (flight().den() != null && level() instanceof net.minecraft.server.level.ServerLevel level) {
            jp.amemaru.lostconnection.tower.RouteService.onChaseKilled(level, this, source);
        }
    }

    @Override
    public String assetName() {
        return "icicle_bat";
    }

    @Override
    public void onStruck(ServerPlayer player, double coefficient) {
        PlayerColdService.chill(player, 1, 60);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && isAlive() && random.nextInt(6) == 0) {
            level().addParticle(ParticleTypes.SNOWFLAKE, getRandomX(0.5), getY(), getRandomZ(0.5), 0.0, -0.05, 0.0);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BAT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BAT_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.75F + (random.nextFloat() - 0.5F) * 0.1F;
    }
}
