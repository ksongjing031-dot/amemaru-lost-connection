package jp.amemaru.lostconnection.enemy.forest;

import jp.amemaru.lostconnection.enemy.DenRunner;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
 * 迷い灯（2階の雑魚。Phase 0-A 9章「道から外れた方へ誘う光の玉」）。
 *
 * <ul>
 *   <li>人が近づくと、少し離れた所（9ブロックほど）を保って逃げ、近くの仲間（ほかの魔物）のいる方へ誘う【補完】</li>
 *   <li>追いつかれると、まわりへ光の火花（周りの円の予兆のあと）</li>
 *   <li>打たれると、まぶしく光って（近くの人は少しの間、目がくらむ）6〜8ブロック離れた所へ消えて現れる（6秒に1回）</li>
 * </ul>
 * <p>11月30日（ゲーム体験改善の2階。改善計画 Stage B-7【提案】）：定義の {@code behavior.carrier} があるもの（灯を運ぶ迷い灯）は、
 * 倒すと「森番の灯」を落とす（持つと霧の奥が見える＝ボスの暗い森の灯の予習）。追跡のできごとでは、巣（灯だまり）へ逃げる
 * （{@link DenRunner}。1階の光を帯びた狼と同じ動き）。</p>
 */
public class MayoiBi extends AmemaruMob implements DenRunner {
    /** 追跡のできごと：走る時間（tick）と、息を切らして止まる時間。 */
    private static final int RUN_TICKS = 70;
    private static final int REST_TICKS = 25;
    @Nullable
    private BlockPos den;
    private double notice = 14.0;
    private int fleeClock;

    public MayoiBi(EntityType<? extends MayoiBi> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createLightAttributes() {
        return createAttributes().add(Attributes.FLYING_SPEED, 0.5);
    }

    @Override
    public String assetName() {
        return "mayoi_bi";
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
        // 11月30日：追跡のできごとの迷い灯は、灯だまりへ逃げる（ほかの動きをしない）
        goalSelector.addGoal(0, new FleeToDenGoal());
        goalSelector.addGoal(1, new LureGoal(this));
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "spark", "attack", TELEGRAPH_CIRCLE, 1.0, SoundEvents.AMETHYST_CLUSTER_BREAK));
    }

    @Override
    public void onDamagedBy(@Nullable Entity attacker, double amount) {
        super.onDamagedBy(attacker, amount);
        // 11月30日：倒れる一撃では消えない（落とす森番の灯が、倒した所に落ちるように）
        if (!(level() instanceof ServerLevel level) || isDeadOrDying() || getEnemyHp() <= 0.0 || !ready("blink")) {
            return;
        }
        EnemyDef def = def();
        startCooldown("blink", (int) Math.round((def == null ? 6.0 : def.behavior("blink_cooldown", 6.0)) * 20));
        // まぶしく光る（近くの人は少しの間、目がくらむ）
        level.sendParticles(ParticleTypes.FLASH, getX(), getY() + 0.3, getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 1.0F, 1.8F);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(5.0))) {
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 25, 0, false, false, true));
        }
        // 6〜8ブロック離れた所へ消えて現れる
        for (int tries = 0; tries < 12; tries++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double dist = 6.0 + random.nextDouble() * 2.0;
            double x = getX() + Math.cos(angle) * dist;
            double z = getZ() + Math.sin(angle) * dist;
            BlockPos ground = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    BlockPos.containing(x, getY(), z));
            double y = Math.min(getY() + 2.0, ground.getY() + 1.5);
            if (Math.abs(y - getY()) > 4.0) {
                continue;
            }
            Vec3 to = new Vec3(x, y, z);
            if (level.noCollision(this, getBoundingBox().move(to.subtract(position())))) {
                level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.3, getZ(), 8, 0.2, 0.2, 0.2, 0.05);
                teleportTo(x, y, z);
                level.sendParticles(ParticleTypes.END_ROD, x, y + 0.3, z, 8, 0.2, 0.2, 0.2, 0.05);
                break;
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && isAlive() && random.nextInt(2) == 0) {
            level().addParticle(ParticleTypes.GLOW, getRandomX(0.5), getY() + 0.3 + random.nextDouble() * 0.3, getRandomZ(0.5), 0.0, 0.01, 0.0);
        }
        if (!level().isClientSide() && isAlive() && tickCount % 5 == 0 && (carrier() || den != null)
                && level() instanceof ServerLevel level) {
            // 灯を運ぶ迷い灯：抱えた灯の炎（遠くからでも見つけられるように）
            level.sendParticles(ParticleTypes.SMALL_FLAME, getX(), getY() + 0.5, getZ(), 2, 0.15, 0.15, 0.15, 0.005);
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.4, getZ(), 1, 0.3, 0.3, 0.3, 0.01);
        }
    }

    // ---------------------------------------------------------------- 11月30日：灯を運ぶ迷い灯・追跡のできごと

    /** 灯を運ぶ迷い灯か（定義の {@code behavior.carrier}）。 */
    public boolean carrier() {
        EnemyDef def = def();
        return def != null && def.behavior("carrier", 0.0) > 0.0;
    }

    @Override
    public void setDen(@Nullable BlockPos den, double notice) {
        this.den = den;
        this.notice = notice;
        fleeClock = 0;
    }

    @Override
    @Nullable
    public BlockPos den() {
        return den;
    }

    @Override
    public boolean running() {
        return den != null && fleeClock > 0 && fleeClock <= RUN_TICKS;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        // 逃げる迷い灯は、だれも狙わない（叩かれても、灯だまりへ逃げ続ける）
        if (target != null && den != null) {
            return;
        }
        super.setTarget(target);
    }

    @Override
    protected boolean usesLeash() {
        return den == null && super.usesLeash();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            if (carrier()) {
                // 抱えていた森番の灯を落とす
                net.minecraft.world.entity.item.ItemEntity drop = new net.minecraft.world.entity.item.ItemEntity(level, getX(), getY() + 0.3,
                        getZ(), new net.minecraft.world.item.ItemStack(jp.amemaru.lostconnection.core.registry.ModItems.MANIFEST
                        .get("warden_light").get()));
                drop.setDefaultPickUpDelay();
                level.addFreshEntity(drop);
                level.sendParticles(ParticleTypes.GLOW, getX(), getY() + 0.4, getZ(), 16, 0.3, 0.3, 0.3, 0.05);
            }
            if (den != null) {
                jp.amemaru.lostconnection.tower.RouteService.onChaseKilled(level, this, source);
            }
        }
    }

    /** いちばん近い、気づく距離の中の人（だれもいなければ null）。 */
    @Nullable
    private ServerPlayer chaser() {
        if (!(level() instanceof ServerLevel level)) {
            return null;
        }
        ServerPlayer best = null;
        double bestDistance = notice * notice;
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator() || player.isCreative()) {
                continue;
            }
            double distance = player.distanceToSqr(this);
            if (distance < bestDistance) {
                best = player;
                bestDistance = distance;
            }
        }
        return best;
    }

    /** 灯だまりへ逃げる（人が気づく距離にいる間。飛んで、ときどき息を切らして止まる）。 */
    private final class FleeToDenGoal extends Goal {
        private int repath;

        FleeToDenGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return den != null;
        }

        @Override
        public boolean canContinueToUse() {
            return den != null && isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (den == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            boolean chased = fleeClock > 0 || chaser() != null || getEnemyHp() < getEnemyMaxHp();
            if (!chased) {
                getNavigation().stop();
                return;
            }
            fleeClock++;
            if (fleeClock == 1) {
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 1.4F, 1.6F);
            }
            if (fleeClock > RUN_TICKS) {
                // 灯が重くて、ひと休み（追いつける）
                getNavigation().stop();
                setDeltaMovement(getDeltaMovement().scale(0.5));
                if (fleeClock % 10 == 0) {
                    level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.6, getZ(), 3, 0.2, 0.1, 0.2, 0.01);
                }
                if (fleeClock >= RUN_TICKS + REST_TICKS) {
                    fleeClock = chaser() != null ? 1 : 0;
                    repath = 0;
                }
                return;
            }
            if (--repath <= 0) {
                repath = 10;
                getNavigation().moveTo(den.getX() + 0.5, den.getY() + 1.5, den.getZ() + 0.5, 1.2);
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
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_CLUSTER_BREAK;
    }

    /** 誘う：追いかけてくる人から、少し離れた所を保って逃げる（仲間のいる方へ）。追いつかれたら火花に任せる。 */
    static class LureGoal extends Goal {
        private final MayoiBi light;
        private int repath;

        LureGoal(MayoiBi light) {
            this.light = light;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = light.getTarget();
            return target != null && target.isAlive() && !light.isReturning() && !light.isBusy() && light.distanceTo(target) > 3.5;
        }

        @Override
        public void tick() {
            LivingEntity target = light.getTarget();
            if (target == null || --repath > 0) {
                return;
            }
            repath = 12;
            EnemyDef def = light.def();
            double keep = def == null ? 9.0 : def.behavior("lure_distance", 9.0);
            Vec3 away = light.position().subtract(target.position()).multiply(1.0, 0.0, 1.0);
            if (away.lengthSqr() < 1.0E-4) {
                away = new Vec3(1, 0, 0);
            }
            away = away.normalize();
            // 近くの仲間のいる方へ、少し曲げる（誘い込み）
            AmemaruMob ally = null;
            double best = 24.0 * 24.0;
            for (AmemaruMob mob : light.level().getEntitiesOfClass(AmemaruMob.class, light.getBoundingBox().inflate(24.0))) {
                if (mob != light && !(mob instanceof MayoiBi) && mob.isAlive()) {
                    double d = mob.distanceToSqr(light);
                    if (d < best) {
                        best = d;
                        ally = mob;
                    }
                }
            }
            Vec3 dir = away;
            if (ally != null) {
                Vec3 toAlly = ally.position().subtract(light.position()).multiply(1.0, 0.0, 1.0);
                if (toAlly.lengthSqr() > 1.0E-4) {
                    dir = away.add(toAlly.normalize().scale(0.8)).normalize();
                }
            }
            Vec3 goal = target.position().add(dir.scale(keep)).add(0.0, 1.5, 0.0);
            light.getNavigation().moveTo(goal.x, goal.y, goal.z, 1.0);
        }

        @Override
        public void stop() {
            light.getNavigation().stop();
        }
    }
}
