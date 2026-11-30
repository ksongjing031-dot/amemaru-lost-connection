package jp.amemaru.lostconnection.enemy.raid;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.raid.TownRaidEvent;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * ロストの軍勢（街の襲撃の敵。Phase 0-A 15章「ロストの軍勢がコネリアを襲う」・「強さ：輝き段階＝結界の強さで、敵の数と強さが変わる」）
 * の土台【補完】。どれも襲撃の間だけの敵で、ワールドには保存しない（{@link #setTransient}）。追うのをやめて戻る仕組みは使わない。
 *
 * <p>狙い（{@link Objective}）は {@link TownRaidEvent} が決める：結界の柱・大結晶・結晶灯（灯消し）・待つ所（霧の射手）。
 * 狙いまでの道筋（道の要の点をつないだ曲がり角）を歩き、着いたら狙いを叩く（柱と大結晶の削りは {@link TownRaidEvent} が数える）。
 * 人に気づいたら（定義の aggro_range）、まず人と戦う。人がいなくなったら、いちばん近い道の点から歩き直す。
 * 6秒進めないときは、霧になって次の曲がり角へ抜ける（ロストの軍勢は、白い霧から形を取っている【提案】）。</p>
 */
public abstract class RaidEnemy extends AmemaruMob {
    /** 狙いの種類。 */
    public enum Objective {
        NONE, PILLAR, CRYSTAL, LAMP, HOLD
    }

    private final List<Vec3> route = new ArrayList<>();
    private int routeIndex;
    private Objective objective = Objective.NONE;
    private String objectiveKey = "";
    @Nullable
    private Vec3 objectivePoint;
    /** 外の軍勢か（頭が倒れると、散っていく）。 */
    private boolean outside;
    private double bestDistance = Double.MAX_VALUE;
    private long lastProgress;
    /** 戦っていた（人を狙っていた）か。戦いが終わったら、歩き直す。 */
    private boolean fought;
    /** 白い角笛で奮い立った（攻撃が上がる）時刻と倍率。 */
    private long empoweredUntil;
    private double empowerFactor = 1.0;

    protected RaidEnemy(EntityType<? extends RaidEnemy> type, Level level) {
        super(type, level);
        setTransient(true);
    }

    // ---------------------------------------------------------------- 狙いと道筋

    /** 狙いと道筋を決める（{@code route} は世界の位置。最後が狙いの前。{@code point} は叩く相手の真ん中）。 */
    public void setOrders(List<Vec3> path, Objective kind, String key, @Nullable Vec3 point) {
        route.clear();
        route.addAll(path);
        routeIndex = 0;
        objective = kind;
        objectiveKey = key == null ? "" : key;
        objectivePoint = point;
        bestDistance = Double.MAX_VALUE;
        lastProgress = level().getGameTime();
        getNavigation().stop();
    }

    public void setOutside(boolean value) {
        outside = value;
    }

    public boolean outside() {
        return outside;
    }

    public Objective objective() {
        return objective;
    }

    public String objectiveKey() {
        return objectiveKey;
    }

    @Nullable
    public Vec3 objectivePoint() {
        return objectivePoint;
    }

    /** 道筋の次の曲がり角（歩き終えていれば null）。 */
    @Nullable
    public Vec3 waypoint() {
        return routeIndex < route.size() ? route.get(routeIndex) : null;
    }

    /** 狙いの前に着いているか（柱・大結晶・待つ所）。 */
    public boolean atObjective() {
        return objective != Objective.NONE && objective != Objective.LAMP && routeIndex >= route.size();
    }

    /** 自動テスト：道筋の残り。 */
    public int routeLeft() {
        return Math.max(0, route.size() - routeIndex);
    }

    @Override
    protected boolean usesLeash() {
        return false;
    }

    /** 狙いを叩く動き（アニメーションの名前）。 */
    protected String strikeAnimation() {
        return "attack";
    }

    /** 狙いを叩く間（tick）。 */
    protected int strikeInterval() {
        return 30;
    }

    /** 曲がり角に着いたとみなす距離。 */
    protected double reachDistance() {
        return 2.0;
    }

    /** 歩く速さの倍率。 */
    protected double marchSpeed() {
        return 1.0;
    }

    // ---------------------------------------------------------------- 白い角笛（旗手）で奮い立つ

    /** 白い角笛を聞いた：{@code ticks} の間、攻撃が {@code factor} 倍。 */
    public void empower(double factor, int ticks) {
        empowerFactor = Math.max(1.0, factor);
        empoweredUntil = level().getGameTime() + Math.max(0, ticks);
    }

    public boolean empowered() {
        return level().getGameTime() < empoweredUntil;
    }

    @Override
    public double attackPower() {
        return super.attackPower() * (empowered() ? empowerFactor : 1.0);
    }

    // ---------------------------------------------------------------- 戦いの記録（役割の貢献）

    @Override
    public void onDamagedBy(@Nullable Entity attacker, double amount) {
        super.onDamagedBy(attacker, amount);
        if (attacker instanceof ServerPlayer player && level() instanceof ServerLevel) {
            TownRaidEvent.onRaidMobDamaged(this, player, amount);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel) {
            TownRaidEvent.onRaidMobDied(this, source);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level) {
            if (getTarget() != null) {
                fought = true;
            }
            if (empowered() && tickCount % 8 == 0) {
                level.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), getY() + getBbHeight() + 0.2, getZ(), 1, 0.2, 0.1, 0.2, 0.0);
            }
        }
    }

    /** 霧になって、次の曲がり角へ抜ける（進めないとき・戦いのあとで道から離れすぎたとき）。 */
    protected void mistStep(Vec3 to) {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + getBbHeight() * 0.5, getZ(), 14, 0.4, 0.6, 0.4, 0.02);
        level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + getBbHeight() * 0.5, getZ(), 20, 0.5, 0.8, 0.5, 0.0);
        teleportTo(to.x, to.y, to.z);
        getNavigation().stop();
        level.sendParticles(ParticleTypes.CLOUD, to.x, to.y + getBbHeight() * 0.5, to.z, 14, 0.4, 0.6, 0.4, 0.02);
        level.playSound(null, to.x, to.y, to.z, SoundEvents.PHANTOM_FLAP, SoundSource.HOSTILE, 0.6F, 1.6F);
    }

    /**
     * 道筋を歩く（人を狙っていない間）。着いたら狙いを向いて、決まった間ごとに叩く動きをする（削りは {@link TownRaidEvent}）。
     * 戦いのあと、道筋から離れていたら、{@link TownRaidEvent#replan} で歩き直す。
     */
    protected class MarchGoal extends Goal {
        private int repath;
        private int strikeClock;

        public MarchGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() == null && objective != Objective.NONE && objective != Objective.LAMP && !isBusy();
        }

        @Override
        public boolean canContinueToUse() {
            return getTarget() == null && objective != Objective.NONE && objective != Objective.LAMP;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            repath = 0;
            bestDistance = Double.MAX_VALUE;
            lastProgress = level().getGameTime();
            if (fought && level() instanceof ServerLevel) {
                fought = false;
                Vec3 next = waypoint();
                if (next == null || next.distanceTo(position()) > 14.0 || atObjective() && objectivePoint != null
                        && objectivePoint.distanceTo(position()) > 10.0) {
                    TownRaidEvent.replan(RaidEnemy.this);
                }
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            Vec3 next = waypoint();
            long now = level().getGameTime();
            if (next != null) {
                double dx = next.x - getX();
                double dz = next.z - getZ();
                double flat = Math.sqrt(dx * dx + dz * dz);
                if (flat <= reachDistance() && Math.abs(next.y - getY()) < 3.0) {
                    routeIndex++;
                    bestDistance = Double.MAX_VALUE;
                    lastProgress = now;
                    repath = 0;
                    return;
                }
                if (flat < bestDistance - 1.0) {
                    bestDistance = flat;
                    lastProgress = now;
                } else if (now - lastProgress > 120) {
                    // 6秒進めない：霧になって抜ける
                    mistStep(next);
                    routeIndex++;
                    bestDistance = Double.MAX_VALUE;
                    lastProgress = now;
                    return;
                }
                if (--repath <= 0) {
                    repath = 10;
                    getNavigation().moveTo(next.x, next.y, next.z, marchSpeed());
                }
                return;
            }
            // 狙いの前：向いて、叩く
            getNavigation().stop();
            if (objectivePoint != null) {
                getLookControl().setLookAt(objectivePoint.x, objectivePoint.y, objectivePoint.z, 30.0F, 30.0F);
                faceTowards(objectivePoint);
            }
            if (objective != Objective.HOLD && ++strikeClock >= strikeInterval()) {
                strikeClock = 0;
                playAction(strikeAnimation());
                swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            }
        }
    }
}
