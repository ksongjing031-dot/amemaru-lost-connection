package jp.amemaru.lostconnection.enemy.sky;

import jp.amemaru.lostconnection.enemy.CrystalBee;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.HoverShootGoal;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;

/**
 * 風切りの残響（16階の雑魚。Phase 0-A 9章の16階「風切りの残響」）【補完】：回廊を吹き抜けた古い風の名残り。半ば透ける、刃の形の
 * 風の精。宙を素早く舞い、離れた所から風の刃を飛ばす（{@code skills.needle}。{@link HoverShootGoal}）。
 *
 * <ul>
 *   <li>つむじ（{@code skills.whirl}）：そばに人が来ると、自分のまわりに円の印を出し、予兆のあとで渦を巻いて打ち、外へ押し出す
 *       （{@code push}。しゃがんでいると押されにくい：{@code crouch} 倍）</li>
 * </ul>
 *
 * <p>追跡のできごと「白銀羽を運ぶ風切りの残響」（{@code feather_bearer}）の残響は、巣へ逃げる {@link
 * jp.amemaru.lostconnection.enemy.DenRunner}（15階の星図を抱えた観測装置と同じ）。だれも狙わず、人に気づくか傷つくと、宿営の羽根置き場へ
 * 飛んで逃げ、ときどき抱えた羽根の重さで止まる（追いつける）。巣に着く前に倒すと、ごほうび。</p>
 */
public class GaleEcho extends CrystalBee implements jp.amemaru.lostconnection.enemy.DenRunner {
    private static final int RUN_TICKS = 60;
    private static final int REST_TICKS = 25;
    private int whirlTimer = -1;
    @Nullable
    private BlockPos den;
    private double notice = 12.0;
    private int fleeClock;

    public GaleEcho(EntityType<? extends GaleEcho> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "gale_echo";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_needle", "skill_whirl"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new FleeToDenGoal());
        goalSelector.addGoal(1, new WhirlGoal());
        goalSelector.addGoal(2, new HoverShootGoal(this));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    // ---------------------------------------------------------------- 追跡のできごと（DenRunner）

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
        if (den != null && level() instanceof ServerLevel level) {
            jp.amemaru.lostconnection.tower.RouteService.onChaseKilled(level, this, source);
        }
    }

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

    /** 巣（羽根置き場）へ飛んで逃げる（人が気づく距離にいる間・傷ついたあと。ときどき、抱えた羽根の重さで止まる）。 */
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
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.PHANTOM_SWOOP, SoundSource.HOSTILE, 1.0F, 1.9F);
            }
            if (fleeClock > RUN_TICKS) {
                getNavigation().stop();
                setDeltaMovement(getDeltaMovement().scale(0.5));
                if (fleeClock % 10 == 0) {
                    level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.4, getZ(), 2, 0.2, 0.1, 0.2, 0.01);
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
            if (fleeClock % 3 == 0) {
                level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.3, getZ(), 2, 0.15, 0.1, 0.15, 0.0);
            }
        }
    }

    private EnemyDef.Skill whirlSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(1.0, 1.0, 9.0, 4.0, java.util.Map.of()) : def.skill("whirl", 1.0, 1.0, 9.0, 4.0);
    }

    /** つむじを始める（自動テストからも）。 */
    public boolean startWhirl() {
        if (!(level() instanceof ServerLevel level) || whirlTimer >= 0) {
            return false;
        }
        EnemyDef.Skill s = whirlSkill();
        whirlTimer = Math.max(1, s.windupTicks());
        setBusy(whirlTimer + 8);
        getNavigation().stop();
        playAction("skill_whirl");
        setTelegraph(TELEGRAPH_CIRCLE, whirlTimer, getYRot(), (float) (s.range() + getBbWidth() / 2.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PHANTOM_SWOOP, SoundSource.HOSTILE, 1.6F, 1.6F);
        return true;
    }

    /** つむじが打つ。当たった人の数（自動テストからも）。 */
    public int landWhirl(List<ServerPlayer> players) {
        whirlTimer = -1;
        clearTelegraph();
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = whirlSkill();
        startCooldown("whirl", s.cooldownTicks());
        double r = s.range() + getBbWidth() / 2.0 + 0.4;
        double push = s.param("push", 0.9);
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
                continue;
            }
            Vec3 rel = p.position().subtract(position());
            double flat = Math.sqrt(rel.x * rel.x + rel.z * rel.z);
            if (flat > r || Math.abs(rel.y) > 3.5) {
                continue;
            }
            EnemyCombat.strike(this, p, s.power(), null);
            double k = push * (p.isShiftKeyDown() ? s.param("crouch", 0.3) : 1.0);
            Vec3 out = flat < 1.0E-3 ? new Vec3(1, 0, 0) : new Vec3(rel.x / flat, 0, rel.z / flat);
            p.setDeltaMovement(p.getDeltaMovement().add(out.x * k, 0.25 * k, out.z * k));
            p.hurtMarked = true;
            hit++;
        }
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, getX(), getY() + 0.8, getZ(), 6, r * 0.4, 0.2, r * 0.4, 0.0);
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.6, getZ(), 40, r * 0.5, 0.3, r * 0.5, 0.1);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.6F, 1.4F);
        return hit;
    }

    private final class WhirlGoal extends Goal {
        WhirlGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return den == null && whirlTimer < 0 && ready("whirl") && !isBusy() && getTarget() instanceof ServerPlayer target
                    && target.distanceTo(GaleEcho.this) <= whirlSkill().range() + getBbWidth() / 2.0;
        }

        @Override
        public boolean canContinueToUse() {
            return whirlTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            startWhirl();
        }

        @Override
        public void tick() {
            getNavigation().stop();
            setDeltaMovement(getDeltaMovement().scale(0.5));
            if (whirlTimer >= 0 && --whirlTimer <= 0 && level() instanceof ServerLevel level) {
                landWhirl(level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(whirlSkill().range() + 2.0)));
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && isAlive() && random.nextInt(2) == 0) {
            level().addParticle(ParticleTypes.CLOUD, getRandomX(0.6), getY() + getBbHeight() * random.nextDouble(), getRandomZ(0.6),
                    -getDeltaMovement().x * 0.5, 0.0, -getDeltaMovement().z * 0.5);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PHANTOM_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PHANTOM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PHANTOM_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 1.6F;
    }
}
