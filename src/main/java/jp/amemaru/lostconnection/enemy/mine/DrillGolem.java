package jp.amemaru.lostconnection.enemy.mine;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.ChargeGoal;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import jp.amemaru.lostconnection.tower.mine.HeatService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import javax.annotation.Nullable;

/**
 * 掘削ゴーレム（11階の雑魚。Phase 0-A 9章の11階「掘削ゴーレム」）：古代の採掘局が使っていた、岩を掘るための機械の人形。
 * 煤けた鉄の体を真鍮の帯で留め、右の腕の先が黒い鋼の掘削の刃（ドリル）。胸の奥で、青い回路が光る【補完】。
 *
 * <ul>
 *   <li>掘削の刃（{@code skills.drill}。前の扇）</li>
 *   <li>掘進（{@code skills.charge}。地面に線を見せてから、まっすぐ掘り進む。{@link ChargeGoal}）。壁にぶつかると、しばらく止まる</li>
 *   <li><b>前の装甲</b>：正面から受けるダメージは {@code behavior.front_taken} 倍（硬い）、背中は {@code behavior.back_taken} 倍
 *       （回りこむ・ローグの背後の心得が光る）</li>
 *   <li>錆鉄の掘削長（名のある魔物。{@code skills.quake} がある）：<b>地鳴り</b>。まわりの円を打ち、当たると熱が
 *       {@code quake.heat} たまる</li>
 * </ul>
 */
public class DrillGolem extends AmemaruMob {
    public DrillGolem(EntityType<? extends DrillGolem> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "drill_golem";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_charge", "skill_quake"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new EnemyMeleeGoal(this, "quake", "skill_quake", TELEGRAPH_CIRCLE, 1.0, SoundEvents.GENERIC_EXPLODE) {
            @Override
            public boolean canUse() {
                return foreman() && getTarget() != null && ready("quake") && super.canUse();
            }
        });
        goalSelector.addGoal(2, new ChargeGoal(this, SoundEvents.PISTON_EXTEND));
        goalSelector.addGoal(3, new EnemyMeleeGoal(this, "drill", "attack", TELEGRAPH_CONE, 1.0, SoundEvents.ANVIL_PLACE));
        goalSelector.addGoal(5, new net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal(this, 0.5));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    /** 錆鉄の掘削長か（地鳴りがある）。 */
    public boolean foreman() {
        EnemyDef def = def();
        return def != null && def.skills().containsKey("quake");
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 正面は硬く、背中はもろい。 */
    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        if (attacker == null) {
            return 1.0;
        }
        if (inFront(attacker.position(), behavior("front_angle", 60.0))) {
            return behavior("front_taken", 0.6);
        }
        if (!inFront(attacker.position(), 180.0 - behavior("back_angle", 60.0))) {
            return behavior("back_taken", 1.3);
        }
        return 1.0;
    }

    @Override
    public void onSkillHit(String skill, ServerPlayer player) {
        super.onSkillHit(skill, player);
        EnemyDef def = def();
        if ("quake".equals(skill) && def != null) {
            HeatService.addHeat(player, def.skill("quake", 1.4, 1.4, 9.0, 5.0).param("heat", 12.0));
            player.push(0.0, 0.5, 0.0);
            player.hurtMarked = true;
        }
    }

    @Override
    public int onChargeEnded(boolean hitWall) {
        if (hitWall && level() instanceof ServerLevel level) {
            // 壁を掘りかけて、刃が岩にかむ：しばらく止まる（攻めどき）
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACKSTONE.defaultBlockState()), getX(), getY() + 1.0, getZ(),
                    30, 0.6, 0.6, 0.6, 0.15);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.0F, 0.6F);
            return (int) Math.round(behavior("stuck_seconds", 2.5) * 20);
        }
        return 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && isAlive() && random.nextInt(8) == 0) {
            // 胸の青い回路と、背中の排気
            level().addParticle(ParticleTypes.SMOKE, getRandomX(0.3), getY() + getBbHeight() * 0.95, getRandomZ(0.3), 0.0, 0.03, 0.0);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level && foreman()) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_GOLEM_DEATH, SoundSource.HOSTILE, 1.4F, 0.6F);
            for (ServerPlayer player : level.players()) {
                if (player.distanceTo(this) < 24.0) {
                    player.displayClientMessage(Component.translatable("message.amemaru.drill_golem.foreman_last")
                            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), false);
                }
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.IRON_GOLEM_STEP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.7F + (random.nextFloat() - 0.5F) * 0.1F;
    }
}
