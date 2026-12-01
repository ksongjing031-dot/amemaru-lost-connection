package jp.amemaru.lostconnection.enemy.nexus;

import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.enemy.CrystalBee;
import jp.amemaru.lostconnection.entity.CrystalNeedle;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * 観測装置の暴走体（15階の雑魚。Phase 0-A 9章の15階「観測装置の暴走体」）：異界観測環のまわりで動いていた観測の機械が、止まらずに
 * 暴走している。宙に浮く大きなレンズと、まわりを回る三つの小さな環【補完】。主観測機（名のある魔物）も同じ。
 *
 * <ul>
 *   <li>光の針（{@code skills.needle}。少し離れて浮き、レンズから撃つ。{@code keep_distance}・{@code hover_height}）</li>
 *   <li>観測の光（{@code skills.observe}）：そば {@code observe_range} の人のうち、まわり {@code alone_range} にほかの人がいちばん少ない人
 *       （{@code observe_count} 人）へ、レンズの光を当てつづけ、予兆のあとで、ロスト状態「孤立」{@code isolate_seconds} 秒と
 *       「届かぬ手」{@code unreached_seconds} 秒（離れた人ほど狙われる。孤立した人に、ほかの人の回復・強化は届かない）</li>
 * </ul>
 */
public class RunawayObserver extends CrystalBee {
    private static final DustParticleOptions BEAM = new DustParticleOptions(new Vector3f(0.55F, 0.95F, 0.9F), 0.9F);
    private int observeTimer = -1;
    private final List<ServerPlayer> watched = new ArrayList<>();

    public RunawayObserver(EntityType<? extends RunawayObserver> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "runaway_observer";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_needle", "skill_observe"};
    }

    @Override
    public int projectileStyle() {
        return CrystalNeedle.STYLE_CRYSTAL;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new ObserveGoal());
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    private EnemyDef.Skill observeSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(0.5, 1.4, 16.0, 16.0, java.util.Map.of()) : def.skill("observe", 0.5, 1.4, 16.0, 16.0);
    }

    /** 観測の光で狙う人（まわりにほかの人がいちばん少ない人から {@code observe_count} 人）。 */
    List<ServerPlayer> pick(ServerLevel level) {
        double range = observeSkill().range();
        double alone = behavior("alone_range", 6.0);
        List<ServerPlayer> near = new ArrayList<>();
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(range))) {
            if (p.isAlive() && !p.isSpectator() && !p.isCreative() && p.distanceTo(this) <= range) {
                near.add(p);
            }
        }
        near.sort(Comparator.<ServerPlayer>comparingInt(p -> neighbours(p, near, alone)).thenComparingDouble(p -> p.distanceToSqr(this)));
        int count = (int) Math.max(1, Math.round(behavior("observe_count", 1.0)));
        return near.size() <= count ? near : new ArrayList<>(near.subList(0, count));
    }

    private static int neighbours(ServerPlayer p, List<ServerPlayer> all, double range) {
        int n = 0;
        for (ServerPlayer other : all) {
            if (other != p && other.distanceTo(p) <= range) {
                n++;
            }
        }
        return n;
    }

    /** 観測の光を始める。始めたら true（自動テストからも）。 */
    public boolean startObserve() {
        if (!(level() instanceof ServerLevel level) || observeTimer >= 0) {
            return false;
        }
        List<ServerPlayer> targets = pick(level);
        if (targets.isEmpty()) {
            return false;
        }
        watched.clear();
        watched.addAll(targets);
        observeTimer = Math.max(10, observeSkill().windupTicks());
        setBusy(observeTimer + 8);
        getNavigation().stop();
        faceTowards(targets.get(0).position());
        playAction("skill_observe");
        setTelegraph(TELEGRAPH_ALERT, observeTimer, getYRot(), 2.0F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 1.6F, 1.6F);
        return true;
    }

    private void drawBeams(ServerLevel level) {
        Vec3 from = position().add(0.0, getBbHeight() * 0.5, 0.0);
        for (ServerPlayer p : watched) {
            Vec3 to = p.position().add(0.0, 1.1, 0.0);
            int n = (int) Math.min(30, Math.max(4, from.distanceTo(to) * 1.5));
            for (int i = 0; i <= n; i++) {
                Vec3 q = from.lerp(to, i / (double) n);
                level.sendParticles(BEAM, q.x, q.y, q.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }

    /** 観測の光を当てる（自動テストからも）。当たった人の数。 */
    public int landObserve() {
        observeTimer = -1;
        clearTelegraph();
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = observeSkill();
        startCooldown("observe", s.cooldownTicks());
        int isolate = (int) Math.round(behavior("isolate_seconds", 8.0) * 20.0);
        int unreached = (int) Math.round(behavior("unreached_seconds", 4.0) * 20.0);
        int hit = 0;
        for (ServerPlayer p : watched) {
            if (!p.isAlive() || p.isRemoved() || p.distanceTo(this) > s.range() * 1.4) {
                continue;
            }
            EnemyCombat.strike(this, p, s.power(), null);
            LostService.inflict(p, ModEffects.LOST_ISOLATION.get(), isolate);
            LostService.inflict(p, ModEffects.LOST_UNREACHED.get(), unreached);
            hit++;
        }
        watched.clear();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.6F, 1.4F);
        return hit;
    }

    /** 自動テスト：決めた人へ、観測の光を始める。 */
    public void testObserve(List<ServerPlayer> targets) {
        watched.clear();
        watched.addAll(targets);
        observeTimer = 1;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        if (observeTimer > 0 && observeTimer % 3 == 0) {
            drawBeams(level);
        }
    }

    private final class ObserveGoal extends Goal {
        ObserveGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return observeTimer < 0 && ready("observe") && getTarget() instanceof ServerPlayer && !RunawayObserver.super.isBusy()
                    && level() instanceof ServerLevel level && !pick(level).isEmpty();
        }

        @Override
        public boolean canContinueToUse() {
            return observeTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            startObserve();
        }

        @Override
        public void tick() {
            getNavigation().stop();
            setDeltaMovement(getDeltaMovement().scale(0.5));
            if (observeTimer >= 0 && --observeTimer <= 0) {
                landObserve();
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BEACON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BEACON_DEACTIVATE;
    }
}
