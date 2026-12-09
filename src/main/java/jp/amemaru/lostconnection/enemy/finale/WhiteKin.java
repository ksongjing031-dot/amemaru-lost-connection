package jp.amemaru.lostconnection.enemy.finale;

import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/**
 * 白の眷属（12月7日。20階「世界の中枢」の雑魚。Phase 0-A 9章の20階「敵：白の眷属（波のように押し寄せる）」・3章の白の眷属「切れた糸から
 * 白い兵を作る」）【補完】：小さな NULL のような白い人型。目鼻のない白い面に一本の線。手の先は、ほどけた白い糸。
 *
 * <ul>
 *   <li>白い指（{@code skills.grasp}。前の扇）。当たると、ときどき「薄れ」（{@code behavior.fade_chance} %・{@code fade_seconds} 秒）</li>
 *   <li>ひとりの者を狙う：まわり {@code behavior.alone_range} ブロックに仲間のいない人を、先にねらう。ひとりの人へは、与えるダメージ
 *       {@code alone_power} 倍（固まって戦えば、ふつう）</li>
 *   <li>波（{@code tower.finale.FinaleService}）で、環の奥の縁から押し寄せる。倒れると、ほどけて糸くずになる</li>
 * </ul>
 */
public class WhiteKin extends AmemaruMob {
    public WhiteKin(EntityType<? extends WhiteKin> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "white_kin";
    }

    /** 12月9日：20階の白い床の上で戦う（予兆を、暗い影の上に濃い赤で描く）。 */
    @Override
    public boolean whiteGround() {
        return true;
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_grasp"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "grasp", "skill_grasp", TELEGRAPH_CONE, 1.1, SoundEvents.PLAYER_ATTACK_WEAK));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.5));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** {@code player} のまわりに、ほかの人（倒れていない）がいないか。 */
    public static boolean alone(ServerPlayer player, double range) {
        return alone(player, range, player.serverLevel().players());
    }

    /** {@code among} の人のうち、{@code player} のまわりに、ほかの人（倒れていない）がいないか（自動テストからも）。 */
    public static boolean alone(ServerPlayer player, double range, Iterable<? extends ServerPlayer> among) {
        for (ServerPlayer other : among) {
            if (other != player && other.isAlive() && !other.isSpectator() && !jp.amemaru.lostconnection.tower.BossRoom.isDown(other)
                    && other.distanceToSqr(player) <= range * range) {
                return false;
            }
        }
        return true;
    }

    /** ひとりの人を先にねらう（敵視を足す）。 */
    @Override
    @Nullable
    protected ServerPlayer findAggroTarget(ServerLevel level) {
        ServerPlayer near = super.findAggroTarget(level);
        double range = behavior("alone_range", 6.0);
        double aggro = def() == null ? 16.0 : def().aggroRange();
        ServerPlayer best = null;
        double bestDistance = aggro * aggro;
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator() || player.isCreative()) {
                continue;
            }
            double d = player.distanceToSqr(this);
            if (d < bestDistance && alone(player, range)) {
                best = player;
                bestDistance = d;
            }
        }
        return best != null ? best : near;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive() && random.nextInt(6) == 0) {
                level().addParticle(ParticleTypes.WHITE_ASH, getRandomX(0.4), getY() + random.nextDouble() * getBbHeight(), getRandomZ(0.4),
                        0.0, -0.01, 0.0);
            }
            return;
        }
        if (tickCount % 20 == 7 && getTarget() instanceof ServerPlayer target && level() instanceof ServerLevel) {
            // ひとりの人へは強く（固まっていれば、ふつう）
            boolean lone = alone(target, behavior("alone_range", 6.0));
            setAttackMultiplier(lone ? behavior("alone_power", 1.3) : 1.0);
            if (lone) {
                addThreat(target, 0.5);
            }
        }
    }

    @Override
    public void onSkillHit(String skill, ServerPlayer player) {
        if ("grasp".equals(skill) && random.nextDouble() * 100.0 < behavior("fade_chance", 30.0)) {
            LostService.inflict(player, ModEffects.LOST_FADE.get(), (int) Math.round(behavior("fade_seconds", 4.0) * 20.0));
        }
    }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + getBbHeight() * 0.5, getZ(), 30, 0.3, 0.5, 0.3, 0.02);
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + getBbHeight() * 0.5, getZ(), 6, 0.2, 0.4, 0.2, 0.03);
        }
        super.die(source);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.GLASS_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_CLUSTER_BREAK;
    }

    @Override
    public float getVoicePitch() {
        return 1.6F + (random.nextFloat() - 0.5F) * 0.2F;
    }
}
