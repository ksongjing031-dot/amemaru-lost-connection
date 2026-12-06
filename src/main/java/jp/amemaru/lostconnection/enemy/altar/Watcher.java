package jp.amemaru.lostconnection.enemy.altar;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.altar.AltarService;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.EnumSet;
import java.util.Map;

/**
 * 監視眼ウォッチャー（5階の雑魚。Phase 0-A 9章「浮かぶ目。見つかると守護者が強くなる」）。金の枠に囲まれた、宙に浮かぶ
 * 大きな目。
 *
 * <ul>
 *   <li>見つける：はじめて人を見つけると、目が赤く光り、階の「警戒」を {@code behavior.alert} 上げる（{@link AltarService}。
 *       同じ目は {@code behavior.alert_cooldown} 秒に1度だけ）。警戒が高いほど、祭壇の守護者が強くなる</li>
 *   <li>光線（ray）：少し離れて浮かび、一直線の予兆のあと、線の上の人を撃つ</li>
 *   <li>宙に浮いて動く。体はもろい</li>
 *   <li>監視の大眼（名のある魔物）：大きく、遠くまで見え、一度に警戒を2つ上げる</li>
 *   <li>11月30日（ゲーム体験改善の5階【提案】）：{@code behavior.sweep_seconds} があると、狙う相手のいない間、灯台の光のように
 *       ゆっくり回りながら見張る（1回りの秒数）。見える向きは {@code behavior.vision_angle} 度の扇で、扇のふちとまん中に視線の光を出す。
 *       見て見つけたときだけ、警報の区画（{@link jp.amemaru.lostconnection.tower.FloorRoute.Alarm}）の警報を鳴らす
 *       （気づかれる前に打てば、鳴らない）</li>
 * </ul>
 */
public class Watcher extends AmemaruMob {
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0.25F, 0.2F), 1.2F);
    /** 11月30日：見張りの視線（回りながら見張る目の、扇のまん中とふち）。 */
    private static final DustParticleOptions GAZE = new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.35F), 1.0F);
    private static final DustParticleOptions GAZE_EDGE = new DustParticleOptions(new Vector3f(1.0F, 0.6F, 0.25F), 0.7F);
    private long lastAlert = -100000L;

    public Watcher(EntityType<? extends Watcher> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createWatcherAttributes() {
        return createAttributes().add(Attributes.FLYING_SPEED, 0.45);
    }

    @Override
    public String assetName() {
        return "watcher";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_spot"};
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
        goalSelector.addGoal(1, new RayGoal());
        goalSelector.addGoal(2, new SweepGoal());
    }

    @Override
    protected void onAggro(ServerPlayer player, boolean hurt) {
        super.onAggro(player, hurt);
        spot(player, !hurt);
    }

    /** 人を見つけた：警戒を上げる（同じ目は決まった秒数に1度）。上げたら true。 */
    public boolean spot(ServerPlayer player) {
        return spot(player, true);
    }

    /**
     * 人を見つけた：警戒を上げる（同じ目は決まった秒数に1度）。上げたら true。{@code seen} は見て見つけたとき
     * （11月30日：打たれて気づいたときは、警報の区画の警報を鳴らさない）。
     */
    public boolean spot(ServerPlayer player, boolean seen) {
        if (!(level() instanceof ServerLevel level)) {
            return false;
        }
        EnemyDef def = def();
        long cooldown = Math.round((def == null ? 60.0 : def.behavior("alert_cooldown", 60.0)) * 20);
        if (level.getGameTime() - lastAlert < cooldown) {
            return false;
        }
        FloorDef floor = FloorDefs.floorAt(level, position());
        if (floor == null) {
            return false;
        }
        lastAlert = level.getGameTime();
        playAction("skill_spot");
        level.sendParticles(RED, getX(), getY() + getBbHeight() * 0.5, getZ(), 24, 0.5, 0.5, 0.5, 0.0);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ELDER_GUARDIAN_AMBIENT, SoundSource.HOSTILE, 1.0F, 1.8F);
        AltarService.raiseAlert(level, floor.number(), player, (int) Math.round(def == null ? 1.0 : def.behavior("alert", 1.0)));
        // 11月30日：警報の区画の中で見つかったら、警報が鳴って敵が駆けつける（5階の「監視の大眼に見つかると警報」）
        if (seen) {
            jp.amemaru.lostconnection.tower.RouteService.onSpotted(level, player, this);
        }
        return true;
    }

    // ---------------------------------------------------------------- 11月30日：回りながら見張る

    /** 1回りの秒数（0 なら回らない）。 */
    public double sweepSeconds() {
        EnemyDef def = def();
        return def == null ? 0.0 : def.behavior("sweep_seconds", 0.0);
    }

    /** 見える扇の開き（度。360 なら全方向）。 */
    public double visionAngle() {
        EnemyDef def = def();
        return def == null ? 360.0 : def.behavior("vision_angle", 360.0);
    }

    /** 自動テスト：今の向きで、その場所が見える扇の中か（距離と遮るものは見ない）。 */
    public boolean testInGaze(Vec3 point) {
        return visionAngle() >= 360.0 || inFront(point, visionAngle() / 2.0);
    }

    /** 自動テスト：回る見張りを tick だけ進める（狙う相手のいないとき）。 */
    public void testSweep(int ticks) {
        for (int i = 0; i < ticks; i++) {
            turn();
        }
    }

    private void turn() {
        double seconds = sweepSeconds();
        if (seconds <= 0.0) {
            return;
        }
        float yaw = (float) (getYRot() + 360.0 / (seconds * 20.0));
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
    }

    /** 狙う相手のいない間、灯台の光のように回りながら見張る。扇のまん中とふちに、視線の光を出す。 */
    private final class SweepGoal extends Goal {
        SweepGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() == null && sweepSeconds() > 0.0 && !isReturning();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!(level() instanceof ServerLevel level)) {
                return;
            }
            getNavigation().stop();
            setDeltaMovement(getDeltaMovement().scale(0.6));
            turn();
            if (tickCount % 4 != 0) {
                return;
            }
            EnemyDef def = def();
            double range = def == null ? 13.0 : def.aggroRange();
            double half = visionAngle() >= 360.0 ? 0.0 : visionAngle() / 2.0;
            Vec3 eye = position().add(0.0, getBbHeight() * 0.5, 0.0);
            for (double off : half > 0.0 ? new double[]{0.0, -half, half} : new double[]{0.0}) {
                Vec3 dir = Vec3.directionFromRotation(8.0F, (float) (getYRot() + off));
                for (double t = 2.0; t <= range; t += off == 0.0 ? 1.5 : 3.0) {
                    Vec3 at = eye.add(dir.scale(t));
                    level.sendParticles(off == 0.0 ? GAZE : GAZE_EDGE, at.x, at.y, at.z, 1, 0.04, 0.04, 0.04, 0.0);
                }
            }
        }
    }

    private EnemyDef.Skill ray() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(1.2, 1.0, 3.5, 14.0, Map.of()) : def.skill("ray", 1.2, 1.0, 3.5, 14.0);
    }

    /** 光線：離れて浮かび、一直線の予兆のあと撃つ。 */
    private final class RayGoal extends Goal {
        private int windup = -1;
        private Vec3 dir = Vec3.ZERO;
        private int wander;

        RayGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && getTarget().isAlive();
        }

        @Override
        public void stop() {
            windup = -1;
            clearTelegraph();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            EnemyDef.Skill skill = ray();
            double range = skill.range();
            if (windup >= 0) {
                setYRot((float) Math.toDegrees(Math.atan2(-dir.x, dir.z)));
                setYHeadRot(getYRot());
                getNavigation().stop();
                if (windup % 4 == 0) {
                    for (double t = 1.0; t <= range; t += 1.5) {
                        Vec3 at = position().add(0.0, getBbHeight() * 0.5, 0.0).add(dir.scale(t));
                        level.sendParticles(RED, at.x, at.y, at.z, 1, 0.05, 0.05, 0.05, 0.0);
                    }
                }
                if (--windup > 0) {
                    return;
                }
                windup = -1;
                clearTelegraph();
                fire(level, skill);
                return;
            }
            double dist = distanceTo(target);
            // 少し離れて、目の高さより少し上に浮かぶ
            Vec3 away = position().subtract(target.position()).multiply(1.0, 0.0, 1.0);
            if (away.lengthSqr() < 1.0E-4) {
                away = new Vec3(1.0, 0.0, 0.0);
            }
            away = away.normalize();
            if (--wander <= 0) {
                wander = 30 + random.nextInt(30);
                Vec3 side = new Vec3(-away.z, 0.0, away.x).scale(random.nextBoolean() ? 3.0 : -3.0);
                Vec3 want = target.position().add(away.scale(Math.min(range - 3.0, 8.0))).add(side).add(0.0, 3.0, 0.0);
                getNavigation().moveTo(want.x, want.y, want.z, 1.0);
            }
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (dist <= range && ready("ray") && !isBusy() && hasLineOfSight(target)) {
                dir = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0)
                        .subtract(position().add(0.0, getBbHeight() * 0.5, 0.0)).normalize();
                windup = Math.max(4, skill.windupTicks());
                setBusy(windup + 6);
                float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
                setTelegraph(TELEGRAPH_LINE, windup, yaw, (float) range, (float) skill.param("width", 1.2));
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 0.8F, 1.8F);
            }
        }

        private void fire(ServerLevel level, EnemyDef.Skill skill) {
            double range = skill.range();
            double half = skill.param("width", 1.2) / 2.0 + 0.4;
            Vec3 from = position().add(0.0, getBbHeight() * 0.5, 0.0);
            for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(range + 2.0))) {
                if (player.isSpectator() || player.isCreative()) {
                    continue;
                }
                Vec3 rel = player.position().add(0.0, player.getBbHeight() * 0.5, 0.0).subtract(from);
                double along = rel.dot(dir);
                double side = rel.subtract(dir.scale(along)).length();
                if (along >= 0.0 && along <= range + 0.6 && side <= half) {
                    EnemyCombat.strike(Watcher.this, player, skill.power(), null);
                }
            }
            for (double t = 0.5; t <= range; t += 0.5) {
                Vec3 at = from.add(dir.scale(t));
                level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 1, 0.02, 0.02, 0.02, 0.0);
                level.sendParticles(RED, at.x, at.y, at.z, 1, 0.05, 0.05, 0.05, 0.0);
            }
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.GUARDIAN_ATTACK, SoundSource.HOSTILE, 1.0F, 1.6F);
            startCooldown("ray", skill.cooldownTicks());
        }
    }
}
