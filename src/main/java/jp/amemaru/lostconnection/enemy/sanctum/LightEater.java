package jp.amemaru.lostconnection.enemy.sanctum;

import jp.amemaru.lostconnection.enemy.CrystalBee;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.HoverShootGoal;
import jp.amemaru.lostconnection.enemy.throne.BuffEater;
import jp.amemaru.lostconnection.entity.CrystalNeedle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * 光喰い（18階の雑魚。Phase 0-A 9章の18階「光喰い」）【補完】：神殿の灯を食べて生きる、白い膜のような浮かぶもの。膜の中に、
 * 食べた光が弱くまたたく。離れた所から、暗い粒を飛ばす（{@code skills.needle}。{@link HoverShootGoal}）。NULLの力「零化」のかけら。
 *
 * <ul>
 *   <li>光喰らい（{@code skills.devour}）：ひとりへ膜を伸ばし、予兆のあいだ光を吸う（崩せる構え：高い鈴。決まった量を削るか、
 *       よろめかせると止まる）。止められないと、その人の強化をすべて食べ（{@link BuffEater#devourAll}）、目の光も食べる
 *       （暗闇 {@code dark_seconds} 秒）</li>
 *   <li>闇の帳（名のある魔物「大いなる光喰い」だけ。{@code skills.veil}）：まわりの大きな円。円の中の人みなの強化を食べ、暗闇にする。
 *       光喰らいも2人へ</li>
 * </ul>
 *
 * <p>追跡のできごと「金箔をかかえた光喰い」（{@code gilded_eater}）は、巣へ逃げる {@link jp.amemaru.lostconnection.enemy.DenRunner}。
 * だれも狙わず、人に気づくか傷つくと、参道の柱の陰のくぼみへ飛んで逃げ、ときどき金箔の重さで止まる（追いつける）。</p>
 */
public class LightEater extends CrystalBee implements jp.amemaru.lostconnection.enemy.DenRunner {
    private static final int RUN_TICKS = 60;
    private static final int REST_TICKS = 25;
    private static final DustParticleOptions DIM = new DustParticleOptions(new Vector3f(0.62F, 0.58F, 0.7F), 1.0F);
    private static final DustParticleOptions GILT = new DustParticleOptions(new Vector3f(1.0F, 0.84F, 0.42F), 0.9F);
    private int devourTimer = -1;
    private final List<UUID> devouring = new ArrayList<>();
    private int veilTimer = -1;
    @Nullable
    private BlockPos den;
    private double notice = 12.0;
    private int fleeClock;

    public LightEater(EntityType<? extends LightEater> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "light_eater";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_needle", "skill_devour", "skill_veil"};
    }

    @Override
    public int projectileStyle() {
        return CrystalNeedle.STYLE_MIST;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new FleeToDenGoal());
        goalSelector.addGoal(1, new VeilGoal());
        goalSelector.addGoal(1, new DevourGoal());
        goalSelector.addGoal(2, new HoverShootGoal(this));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 名のある魔物「大いなる光喰い」か。 */
    public boolean great() {
        return behavior("great", 0.0) > 0.0;
    }

    @Override
    public java.util.Map<String, Boolean> boneToggles() {
        return java.util.Map.of("gilt", behavior("gilded", 0.0) > 0.0, "crown", great());
    }

    private EnemyDef.Skill devourSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(0.6, 1.8, 13.0, 9.0, java.util.Map.of()) : def.skill("devour", 0.6, 1.8, 13.0, 9.0);
    }

    private EnemyDef.Skill veilSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(0.8, 1.8, 18.0, 10.0, java.util.Map.of()) : def.skill("veil", 0.8, 1.8, 18.0, 10.0);
    }

    // ---------------------------------------------------------------- 光喰らい

    /** 光喰らいを始める（{@code targets} のうち、はじめの1人〈大いなる光喰いなら2人〉。自動テストからも）。始めたら true。 */
    public boolean startDevour(List<ServerPlayer> targets) {
        if (!(level() instanceof ServerLevel level) || devourTimer >= 0 || veilTimer >= 0 || targets.isEmpty() || den != null) {
            return false;
        }
        EnemyDef.Skill s = devourSkill();
        devouring.clear();
        int n = great() ? 2 : 1;
        for (ServerPlayer p : targets) {
            if (devouring.size() >= n) {
                break;
            }
            devouring.add(p.getUUID());
        }
        devourTimer = Math.max(20, s.windupTicks());
        setBusy(devourTimer + 6);
        getNavigation().stop();
        playAction("skill_devour");
        setTelegraph(TELEGRAPH_WINDUP, devourTimer, getYRot(), 0.0F);
        beginStance(level, devourTimer, getEnemyMaxHp() * s.param("break", 0.12));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.0F, 1.6F);
        for (ServerPlayer p : targets) {
            if (devouring.contains(p.getUUID())) {
                p.displayClientMessage(Component.translatable("message.amemaru.light_eater.devour").withStyle(ChatFormatting.GRAY), true);
            }
        }
        return true;
    }

    /** 光喰らいが決まる（吸っていた人の強化を食べ、暗闇に）。食べた人の数（自動テストからも）。 */
    public int landDevour(List<ServerPlayer> players) {
        devourTimer = -1;
        clearTelegraph();
        endStance();
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = devourSkill();
        startCooldown("devour", s.cooldownTicks());
        int dark = (int) Math.round(s.param("dark_seconds", 4.0) * 20.0);
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!devouring.contains(p.getUUID()) || !p.isAlive() || p.isSpectator() || p.isCreative() || p.distanceTo(this) > s.range() + 4.0) {
                continue;
            }
            EnemyCombat.strike(this, p, s.power(), null);
            eat(level, p, dark);
            hit++;
        }
        devouring.clear();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ALLAY_ITEM_TAKEN, SoundSource.HOSTILE, 1.4F, 0.5F);
        return hit;
    }

    private void eat(ServerLevel level, ServerPlayer p, int dark) {
        int ate = BuffEater.devourAll(p);
        p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, dark, 0, false, false, true));
        level.sendParticles(DIM, p.getX(), p.getY() + 1.2, p.getZ(), 24, 0.4, 0.5, 0.4, 0.02);
        p.displayClientMessage(Component.translatable(ate > 0 ? "message.amemaru.light_eater.ate" : "message.amemaru.light_eater.dark")
                .withStyle(ChatFormatting.GRAY), true);
    }

    private void breakDevour(ServerLevel level) {
        devourTimer = -1;
        devouring.clear();
        clearTelegraph();
        startCooldown("devour", devourSkill().cooldownTicks());
        setBusy(30);
        level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.6, getZ(), 16, 0.4, 0.4, 0.4, 0.1);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 1.2F, 1.6F);
    }

    /** 光を吸っている人（自動テスト）。 */
    public List<UUID> devouring() {
        return List.copyOf(devouring);
    }

    // ---------------------------------------------------------------- 闇の帳（大いなる光喰い）

    public boolean startVeil() {
        if (!(level() instanceof ServerLevel level) || veilTimer >= 0 || devourTimer >= 0) {
            return false;
        }
        EnemyDef.Skill s = veilSkill();
        veilTimer = Math.max(20, s.windupTicks());
        setBusy(veilTimer + 6);
        getNavigation().stop();
        playAction("skill_veil");
        setTelegraph(TELEGRAPH_CIRCLE, veilTimer, getYRot(), (float) s.range());
        cue(level, Cue.AREA);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.6F, 0.8F);
        return true;
    }

    public int landVeil(List<ServerPlayer> players) {
        veilTimer = -1;
        clearTelegraph();
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = veilSkill();
        startCooldown("veil", s.cooldownTicks());
        double r = s.range() + 0.4;
        int dark = (int) Math.round(s.param("dark_seconds", 6.0) * 20.0);
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative() || p.distanceTo(this) > r) {
                continue;
            }
            EnemyCombat.strike(this, p, s.power(), null);
            eat(level, p, dark);
            hit++;
        }
        level.sendParticles(DIM, getX(), getY() + 0.5, getZ(), 120, r * 0.4, 1.0, r * 0.4, 0.02);
        return hit;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive() && random.nextInt(4) == 0) {
                level().addParticle(behavior("gilded", 0.0) > 0.0 ? GILT : DIM, getRandomX(0.6), getY() + random.nextDouble() * 0.8,
                        getRandomZ(0.6), 0.0, -0.01, 0.0);
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        if (devourTimer >= 0) {
            if (tickStance() == STANCE_BROKEN) {
                breakDevour(level);
            } else if (--devourTimer <= 0) {
                landDevour(level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(devourSkill().range() + 6.0)));
            }
        }
        if (veilTimer >= 0 && --veilTimer <= 0) {
            landVeil(level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(veilSkill().range() + 4.0)));
        }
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

    /** 巣（参道の柱の陰のくぼみ）へ飛んで逃げる（人が気づく距離にいる間・傷ついたあと。ときどき止まる）。 */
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
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.HOSTILE, 1.0F, 1.8F);
            }
            if (fleeClock > RUN_TICKS) {
                getNavigation().stop();
                setDeltaMovement(getDeltaMovement().scale(0.5));
                if (fleeClock % 10 == 0) {
                    level.sendParticles(GILT, getX(), getY() + 0.4, getZ(), 3, 0.2, 0.1, 0.2, 0.01);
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
                level.sendParticles(GILT, getX(), getY() + 0.3, getZ(), 2, 0.15, 0.1, 0.15, 0.0);
            }
        }
    }

    private final class DevourGoal extends Goal {
        DevourGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return den == null && devourTimer < 0 && veilTimer < 0 && ready("devour") && !isBusy() && getTarget() instanceof ServerPlayer target
                    && target.distanceTo(LightEater.this) <= devourSkill().range() && hasLineOfSight(target);
        }

        @Override
        public void start() {
            if (!(level() instanceof ServerLevel level) || !(getTarget() instanceof ServerPlayer target)) {
                return;
            }
            List<ServerPlayer> order = new ArrayList<>();
            order.add(target);
            for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(devourSkill().range()))) {
                if (p != target && !p.isSpectator() && !p.isCreative()) {
                    order.add(p);
                }
            }
            startDevour(order);
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }
    }

    private final class VeilGoal extends Goal {
        VeilGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return great() && den == null && veilTimer < 0 && devourTimer < 0 && ready("veil") && !isBusy()
                    && getTarget() instanceof ServerPlayer target && target.distanceTo(LightEater.this) <= veilSkill().range();
        }

        @Override
        public void start() {
            startVeil();
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ALLAY_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ALLAY_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.5F;
    }
}
