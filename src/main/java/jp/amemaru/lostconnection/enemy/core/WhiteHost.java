package jp.amemaru.lostconnection.enemy.core;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.DenRunner;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.Map;

/**
 * 白の軍勢（19階の雑魚。群れ。Phase 0-A 9章の19階「白の軍勢（群れ）」・3章の白の眷属「切れた糸から白い兵を作る。白い幾何学の敵」）
 * 【補完】：白い多面体の兵。ひとつひとつは弱い。名のある魔物「白の軍勢の旗手」（{@code behavior.bearer}）と、追跡のできごと
 * 「糸をくわえた白い影」（{@link DenRunner}）も同じ体を借りる。
 *
 * <ul>
 *   <li>突き（{@code skills.thrust}。前の扇）</li>
 *   <li>隊列：まわり {@code behavior.formation_range} ブロックに仲間が {@code formation_need} 体以上いると、受けるダメージ
 *       {@code formation_taken} 倍（ばらせば、ふつうに通る）</li>
 *   <li>旗のもとへ：白の軍勢の旗手がいる間（{@code rally_range} の中）、だれも狙っていない白の軍勢は、旗手のまわりへ集まる</li>
 *   <li>旗手：はじめて敵に気づくと、まわり（{@code call_range}）の白の軍勢を呼び集め、同じ人を狙わせる。倒すと、階の白の軍勢は散る
 *       （階の定義の {@code route.scatter}。10分）</li>
 *   <li>糸をくわえた白い影：だれも襲わず、人が近づくと巣へ逃げる（追跡のできごと）</li>
 * </ul>
 */
public class WhiteHost extends AmemaruMob implements DenRunner {
    private static final DustParticleOptions WHITE = new DustParticleOptions(new Vector3f(0.97F, 0.98F, 1.0F), 1.0F);
    private static final DustParticleOptions THREAD = new DustParticleOptions(new Vector3f(0.55F, 0.92F, 1.0F), 1.0F);
    private static final int RUN_TICKS = 80;
    private static final int REST_TICKS = 24;

    @Nullable
    private BlockPos den;
    private double notice = 12.0;
    private int fleeClock;
    private boolean called;
    private long toldAt = -1000L;

    public WhiteHost(EntityType<? extends WhiteHost> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "white_host";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_thrust", "skill_call"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new FleeToDenGoal());
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "thrust", "skill_thrust", TELEGRAPH_CONE, 1.0, SoundEvents.PLAYER_ATTACK_WEAK) {
            @Override
            public boolean canUse() {
                return den == null && super.canUse();
            }
        });
        goalSelector.addGoal(4, new RallyGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.45));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 名のある魔物「白の軍勢の旗手」か。 */
    public boolean bearer() {
        return behavior("bearer", 0.0) > 0.0;
    }

    @Override
    public Map<String, Boolean> boneToggles() {
        return Map.of("banner", bearer(), "thread", den != null || behavior("thread", 0.0) > 0.0);
    }

    // ---------------------------------------------------------------- 隊列

    /** まわりの、隊列を組んでいる仲間の数（自分は数えない）。 */
    public int formation() {
        double r = behavior("formation_range", 4.0);
        int n = 0;
        for (WhiteHost other : level().getEntitiesOfClass(WhiteHost.class, getBoundingBox().inflate(r))) {
            if (other != this && other.isAlive() && other.den == null && other.distanceTo(this) <= r) {
                n++;
            }
        }
        return n;
    }

    /** 隊列を組んでいれば、受けるダメージが減る（ばらせば、ふつうに通る）。旗手と、逃げる影は隊列を組まない。 */
    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        if (bearer() || den != null || formation() < (int) Math.round(behavior("formation_need", 2.0))) {
            return 1.0;
        }
        if (attacker instanceof ServerPlayer p && level() instanceof ServerLevel level && level.getGameTime() - toldAt > 100) {
            toldAt = level.getGameTime();
            p.displayClientMessage(Component.translatable("message.amemaru.white_host.formation").withStyle(ChatFormatting.YELLOW), true);
        }
        return behavior("formation_taken", 0.7);
    }

    // ---------------------------------------------------------------- 旗手

    @Override
    protected void onAggro(ServerPlayer player, boolean hurt) {
        super.onAggro(player, hurt);
        if (bearer() && !called && level() instanceof ServerLevel level) {
            called = true;
            callHosts(level, player);
        }
    }

    /** 旗手が旗を振る：まわりの白の軍勢が、同じ人を狙う（自動テストからも）。呼んだ数。 */
    public int callHosts(ServerLevel level, ServerPlayer target) {
        double r = behavior("call_range", 24.0);
        int n = 0;
        playAction("skill_call");
        for (WhiteHost other : level.getEntitiesOfClass(WhiteHost.class, getBoundingBox().inflate(r))) {
            if (other == this || !other.isAlive() || other.den != null || other.bearer()) {
                continue;
            }
            other.addThreat(target, 2.0);
            n++;
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.2F, 1.4F);
        level.sendParticles(WHITE, getX(), getY() + getBbHeight() + 0.5, getZ(), 30, 0.6, 0.6, 0.6, 0.02);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(r + 8.0))) {
            p.displayClientMessage(Component.translatable("message.amemaru.white_host.call").withStyle(ChatFormatting.YELLOW), true);
        }
        return n;
    }

    /** まわりで生きている旗手（いなければ null）。 */
    @Nullable
    private WhiteHost bearerNear() {
        double r = behavior("rally_range", 32.0);
        WhiteHost best = null;
        double bestDistance = r * r;
        for (WhiteHost other : level().getEntitiesOfClass(WhiteHost.class, getBoundingBox().inflate(r))) {
            if (other != this && other.isAlive() && other.bearer()) {
                double d = other.distanceToSqr(this);
                if (d < bestDistance) {
                    best = other;
                    bestDistance = d;
                }
            }
        }
        return best;
    }

    /** だれも狙っていない白の軍勢は、旗手のまわりへ集まる。 */
    private final class RallyGoal extends Goal {
        @Nullable
        private WhiteHost banner;
        private int repath;

        RallyGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (bearer() || den != null || getTarget() != null || isBusy() || tickCount % 20 != 0) {
                return false;
            }
            banner = bearerNear();
            return banner != null && banner.distanceTo(WhiteHost.this) > behavior("rally_keep", 5.0);
        }

        @Override
        public boolean canContinueToUse() {
            return banner != null && banner.isAlive() && getTarget() == null && banner.distanceTo(WhiteHost.this) > behavior("rally_keep", 5.0) - 1.0;
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void stop() {
            banner = null;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (banner != null && --repath <= 0) {
                repath = 20;
                double a = random.nextDouble() * Math.PI * 2.0;
                double k = behavior("rally_keep", 5.0) * 0.7;
                getNavigation().moveTo(banner.getX() + Math.cos(a) * k, banner.getY(), banner.getZ() + Math.sin(a) * k, 0.9);
            }
        }
    }

    // ---------------------------------------------------------------- 追跡のできごと（糸をくわえて、巣へ逃げる）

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
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.4F, 0.6F);
            }
            if (fleeClock > RUN_TICKS) {
                getNavigation().stop();
                if (fleeClock % 10 == 0) {
                    level.sendParticles(WHITE, getX(), getY() + getBbHeight(), getZ(), 3, 0.2, 0.1, 0.2, 0.01);
                }
                if (fleeClock >= RUN_TICKS + REST_TICKS) {
                    fleeClock = chaser() != null ? 1 : 0;
                    repath = 0;
                }
                return;
            }
            if (--repath <= 0) {
                repath = 10;
                getNavigation().moveTo(den.getX() + 0.5, den.getY(), den.getZ() + 0.5, 1.5);
            }
            if (fleeClock % 3 == 0) {
                // くわえた光の糸が光る（追いかける目印）
                level.sendParticles(THREAD, getX(), getY() + getBbHeight() * 0.7, getZ(), 2, 0.1, 0.05, 0.1, 0.0);
            }
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (den != null && level() instanceof ServerLevel level) {
            jp.amemaru.lostconnection.tower.RouteService.onChaseKilled(level, this, source);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && isAlive() && random.nextInt(8) == 0) {
            level().addParticle(ParticleTypes.WHITE_ASH, getRandomX(0.5), getY() + random.nextDouble() * getBbHeight(), getRandomZ(0.5),
                    0.0, 0.01, 0.0);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_CLUSTER_STEP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.GLASS_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GLASS_BREAK;
    }

    @Override
    public float getVoicePitch() {
        return bearer() ? 0.8F : 1.1F + (random.nextFloat() - 0.5F) * 0.2F;
    }
}
