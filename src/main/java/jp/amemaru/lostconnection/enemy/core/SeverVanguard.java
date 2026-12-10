package jp.amemaru.lostconnection.enemy.core;

import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import jp.amemaru.lostconnection.tower.core.CoreService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 断絶の尖兵（19階の雑魚。Phase 0-A 9章の19階「断絶の尖兵」）【補完】：NULLの白の軍勢の先ぶれ。白い刃の体の、すばやい兵。
 * 名のある魔物「断絶の尖兵長」（{@code behavior.captain}）も同じ体を借りる。
 *
 * <ul>
 *   <li><b>光の糸を運ぶ人を先にねらう</b>（{@code behavior.carrier_range} の中に運ぶ人がいれば、その人へ）</li>
 *   <li>断ち（{@code skills.cut}。前の扇）</li>
 *   <li>断ちの刃（{@code skills.dash}）：線の印のあと、線の上を駆け抜けて切る。当たると「断線」{@code seconds} 秒。光の糸を運ぶ人なら、
 *       糸が切れる（循環路の守り霊が受け止めなければ。{@code CoreService.cutBy}）。尖兵長は2回続けて（{@code twice}）</li>
 *   <li>断絶の号令（尖兵長だけ。{@code skills.order}）：まわりの円の印のあと、円の中の人みなを「断線」{@code seconds} 秒</li>
 * </ul>
 */
public class SeverVanguard extends AmemaruMob {
    private static final DustParticleOptions BLADE = new DustParticleOptions(new Vector3f(0.96F, 0.97F, 1.0F), 1.2F);

    private int dashPhase;
    private int dashTimer;
    private Vec3 dashDir = Vec3.ZERO;
    private double dashLength;
    private double traveled;
    private int dashesLeft;
    private final Set<UUID> dashHit = new HashSet<>();
    private int orderTimer = -1;
    /** 自動テスト：号令の円に入っているかを調べる人（自動テストの人は、世界の人の一覧に入らないので）。 */
    @Nullable
    private java.util.List<ServerPlayer> testTargets;

    public SeverVanguard(EntityType<? extends SeverVanguard> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "sever_vanguard";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_cut", "skill_dash", "skill_order"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OrderGoal());
        goalSelector.addGoal(1, new DashGoal());
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "cut", "skill_cut", TELEGRAPH_CONE, 1.15, SoundEvents.PLAYER_ATTACK_SWEEP));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.5));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 名のある魔物「断絶の尖兵長」か。 */
    public boolean captain() {
        return behavior("captain", 0.0) > 0.0;
    }

    @Override
    public Map<String, Boolean> boneToggles() {
        return Map.of("crest", captain());
    }

    private EnemyDef.Skill dashSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(1.4, 0.9, 9.0, 12.0, Map.of()) : def.skill("dash", 1.4, 0.9, 9.0, 12.0);
    }

    private EnemyDef.Skill orderSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(0.6, 1.5, 20.0, 10.0, Map.of()) : def.skill("order", 0.6, 1.5, 20.0, 10.0);
    }

    // ---------------------------------------------------------------- 糸を運ぶ人を先にねらう

    @Override
    @Nullable
    protected ServerPlayer findAggroTarget(ServerLevel level) {
        ServerPlayer carrier = carrierNear(level);
        return carrier != null ? carrier : super.findAggroTarget(level);
    }

    /** まわりで光の糸を運んでいる、いちばん近い人（見えている人だけ）。 */
    @Nullable
    public ServerPlayer carrierNear(ServerLevel level) {
        return carrierAmong(level.players());
    }

    /** その人たちの中で、光の糸を運んでいる、いちばん近い人（見えている人だけ。自動テストからも）。 */
    @Nullable
    public ServerPlayer carrierAmong(java.util.Collection<ServerPlayer> players) {
        double range = behavior("carrier_range", 18.0);
        ServerPlayer best = null;
        double bestDistance = range * range;
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative() || CoreService.carrying(p).isEmpty()) {
                continue;
            }
            double d = p.distanceToSqr(this);
            if (d < bestDistance && hasLineOfSight(p)) {
                best = p;
                bestDistance = d;
            }
        }
        return best;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive() && random.nextInt(5) == 0) {
                level().addParticle(BLADE, getRandomX(0.5), getY() + 0.4 + random.nextDouble() * 1.4, getRandomZ(0.5), 0.0, 0.0, 0.0);
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        if (tickCount % 10 == 0 && dashPhase == 0) {
            ServerPlayer carrier = carrierNear(level);
            if (carrier != null && getTarget() != carrier) {
                // 運ぶ人の敵視を、いちばん上へ
                ServerPlayer top = topThreat();
                double above = top == null ? 0.0 : threatOf(top.getUUID()) - threatOf(carrier.getUUID());
                addThreat(carrier, Math.max(0.0, above) + 3.0);
                setTarget(carrier);
            }
        }
    }

    // ---------------------------------------------------------------- 断ちの刃

    /** 断ちの刃を始める（{@code at} へ向けて。自動テストからも）。始めたら true。 */
    public boolean startDash(Vec3 at) {
        if (!(level() instanceof ServerLevel level) || dashPhase != 0 || orderTimer >= 0) {
            return false;
        }
        dashesLeft = captain() ? (int) Math.round(dashSkill().param("twice", 2.0)) : 1;
        aimDash(level, at);
        return true;
    }

    private void aimDash(ServerLevel level, Vec3 at) {
        EnemyDef.Skill s = dashSkill();
        Vec3 d = at.subtract(position());
        Vec3 flat = new Vec3(d.x, 0.0, d.z);
        dashDir = flat.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0F, getYRot()) : flat.normalize();
        dashLength = Math.min(s.range(), Math.sqrt(flat.lengthSqr()) + 3.0);
        faceTowards(at);
        dashTimer = Math.max(8, dashesLeft < (captain() ? 2 : 1) ? (int) Math.round(s.param("second_windup", 0.6) * 20.0) : s.windupTicks());
        dashPhase = 1;
        traveled = 0.0;
        dashHit.clear();
        setBusy(dashTimer + 40);
        getNavigation().stop();
        playAction("skill_dash");
        setTelegraph(TELEGRAPH_LINE, dashTimer, getYRot(), (float) dashLength, (float) s.param("width", 1.3));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_RETURN, SoundSource.HOSTILE, 1.2F, 1.4F);
    }

    /** 断ちの刃の1 tick。 */
    private void tickDash(ServerLevel level) {
        EnemyDef.Skill s = dashSkill();
        float yaw = (float) Math.toDegrees(Math.atan2(-dashDir.x, dashDir.z));
        setYRot(yaw);
        setYBodyRot(yaw);
        if (dashPhase == 1) {
            getNavigation().stop();
            setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
            if (--dashTimer <= 0) {
                dashPhase = 2;
                clearTelegraph();
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.4F, 1.5F);
            }
            return;
        }
        if (dashPhase == 2) {
            double speed = s.param("speed", 1.1);
            setDeltaMovement(dashDir.x * speed, getDeltaMovement().y, dashDir.z * speed);
            hasImpulse = true;
            traveled += speed;
            level.sendParticles(BLADE, getX(), getY() + 0.9, getZ(), 3, 0.25, 0.4, 0.25, 0.0);
            double width = s.param("width", 1.3);
            for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(width))) {
                if (p.isAlive() && !p.isSpectator() && !p.isCreative() && dashHit.add(p.getUUID())) {
                    dashHit(p, s);
                }
            }
            if (traveled >= dashLength || horizontalCollision) {
                setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
                if (--dashesLeft > 0 && getTarget() instanceof ServerPlayer next && next.isAlive()) {
                    aimDash(level, next.position());
                    return;
                }
                dashPhase = 3;
                dashTimer = (int) Math.round(s.param("recover", 0.8) * 20.0);
            }
            return;
        }
        getNavigation().stop();
        if (--dashTimer <= 0) {
            dashPhase = 0;
            clearBusy();
            startCooldown("dash", s.cooldownTicks());
        }
    }

    /** 断ちの刃が当たった：一撃と「断線」。光の糸を運ぶ人なら、糸が切れる（守り霊が受け止めなければ）。 */
    private void dashHit(ServerPlayer p, EnemyDef.Skill s) {
        EnemyCombat.strike(this, p, s.power(), null);
        LostService.inflict(p, ModEffects.LOST_SEVER.get(), (int) Math.round(s.param("seconds", 8.0) * 20.0));
        CoreService.cutBy(p);
    }

    public boolean dashing() {
        return dashPhase != 0;
    }

    /** 自動テスト：断ちの刃の予兆を縮める。 */
    public void testDashTimer(int ticks) {
        if (dashPhase == 1) {
            dashTimer = Math.max(1, ticks);
        }
    }

    // ---------------------------------------------------------------- 断絶の号令（尖兵長）

    /** 断絶の号令を始める（尖兵長。自動テストからも）。始めたら true。 */
    public boolean startOrder() {
        if (!(level() instanceof ServerLevel level) || !captain() || orderTimer >= 0 || dashPhase != 0) {
            return false;
        }
        EnemyDef.Skill s = orderSkill();
        orderTimer = Math.max(16, s.windupTicks());
        setBusy(orderTimer + 10);
        getNavigation().stop();
        playAction("skill_order");
        setTelegraph(TELEGRAPH_CIRCLE, orderTimer, getYRot(), (float) (s.range() + getBbWidth() / 2.0));
        cue(level, Cue.AREA);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(s.range() + 8.0))) {
            p.displayClientMessage(Component.translatable("message.amemaru.sever_vanguard.order").withStyle(ChatFormatting.YELLOW), true);
        }
        return true;
    }

    /** 自動テスト：号令の円に入っているかを調べる人を決める（null で、世界の人に戻す）。 */
    public void testTargets(@Nullable java.util.List<ServerPlayer> players) {
        testTargets = players == null ? null : java.util.List.copyOf(players);
    }

    /** 断絶の号令：円の中の人みなを「断線」にする。当たった人の数（自動テストからも）。 */
    public int landOrder() {
        orderTimer = -1;
        clearTelegraph();
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = orderSkill();
        startCooldown("order", s.cooldownTicks());
        double r = s.range() + getBbWidth() / 2.0;
        int hit = 0;
        java.util.List<ServerPlayer> inRange = testTargets != null ? testTargets
                : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(r));
        for (ServerPlayer p : inRange) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative() || p.distanceTo(this) > r) {
                continue;
            }
            EnemyCombat.strike(this, p, s.power(), null);
            LostService.inflict(p, ModEffects.LOST_SEVER.get(), (int) Math.round(s.param("seconds", 8.0) * 20.0));
            hit++;
        }
        level.sendParticles(BLADE, getX(), getY() + 0.4, getZ(), 120, r * 0.5, 0.3, r * 0.5, 0.02);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, getX(), getY() + 1.0, getZ(), 10, r * 0.4, 0.2, r * 0.4, 0.0);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.4F, 1.6F);
        return hit;
    }

    private final class DashGoal extends Goal {
        DashGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (dashPhase != 0 || orderTimer >= 0 || !ready("dash") || isBusy() || !(getTarget() instanceof ServerPlayer target) || !onGround()) {
                return false;
            }
            double d = target.distanceTo(SeverVanguard.this);
            return d >= dashSkill().param("min_range", 4.0) && d <= dashSkill().range() && hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            return dashPhase != 0 && isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            LivingEntity target = getTarget();
            if (target != null) {
                startDash(target.position());
            }
        }

        @Override
        public void stop() {
            if (dashPhase != 0) {
                dashPhase = 0;
                clearTelegraph();
                clearBusy();
                startCooldown("dash", dashSkill().cooldownTicks());
            }
        }

        @Override
        public void tick() {
            if (level() instanceof ServerLevel level) {
                tickDash(level);
            }
        }
    }

    private final class OrderGoal extends Goal {
        OrderGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!captain() || orderTimer >= 0 || dashPhase != 0 || !ready("order") || isBusy() || !(getTarget() instanceof ServerPlayer target)) {
                return false;
            }
            return target.distanceTo(SeverVanguard.this) <= orderSkill().range();
        }

        @Override
        public boolean canContinueToUse() {
            return orderTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            startOrder();
        }

        @Override
        public void tick() {
            getNavigation().stop();
            if (orderTimer >= 0 && --orderTimer <= 0) {
                landOrder();
            }
        }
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
        return SoundEvents.AMETHYST_BLOCK_BREAK;
    }

    @Override
    public float getVoicePitch() {
        return captain() ? 0.8F : 1.2F;
    }
}
