package jp.amemaru.lostconnection.enemy.nexus;

import jp.amemaru.lostconnection.combat.CutService;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * 断絶の刃（15階の雑魚。Phase 0-A 9章の15階「断絶の刃（白い刃の人形。仲間をつなぐ線を切る）」）：切れた糸で吊られた、白い刃の人形
 * 【補完】。白鋏の処刑人形（名のある魔物）も同じ。
 *
 * <ul>
 *   <li>刃の薙ぎ（{@code skills.slash}。前の扇）</li>
 *   <li>糸断ち（{@code skills.sever}）：そば {@code sever_range} にいる、まだ断ち切られていない2人（あいだが {@code sever_apart} まで）の
 *       あいだに白い線を引き、予兆のあとで断ち切る（{@code sever_seconds} 秒。{@link CutService#cut}）。そばにひとりしかいなければ、
 *       その人だけを断ち切る（ひとりで結び直す）。断ち切られたふたりは、近づいてしゃがみ、3秒触れ合えば結び直せる</li>
 * </ul>
 */
public class SeveringBlade extends AmemaruMob {
    private static final DustParticleOptions LINE = new DustParticleOptions(new Vector3f(0.96F, 0.97F, 1.0F), 1.0F);
    private int severTimer = -1;
    @Nullable
    private ServerPlayer severA;
    @Nullable
    private ServerPlayer severB;

    public SeveringBlade(EntityType<? extends SeveringBlade> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "severing_blade";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_slash", "skill_sever"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SeverGoal());
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "slash", "skill_slash", TELEGRAPH_CONE, 1.0, SoundEvents.PLAYER_ATTACK_SWEEP));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.5));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    private EnemyDef.Skill severSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(0.0, 1.2, 14.0, 10.0, java.util.Map.of()) : def.skill("sever", 0.0, 1.2, 14.0, 10.0);
    }

    /** 断ち切る2人（そばの、まだ断ち切られていない人のうち、いちばん近い2人。ひとりなら [その人, null]。いなければ null）。 */
    @Nullable
    ServerPlayer[] pick(ServerLevel level) {
        double range = behavior("sever_range", 10.0);
        List<ServerPlayer> near = new ArrayList<>();
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(range))) {
            if (p.isAlive() && !p.isSpectator() && !p.isCreative() && p.distanceTo(this) <= range && !CutService.isCut(p)) {
                near.add(p);
            }
        }
        if (near.isEmpty()) {
            return null;
        }
        near.sort(Comparator.comparingDouble(p -> p.distanceToSqr(this)));
        if (near.size() == 1) {
            return new ServerPlayer[]{near.get(0), null};
        }
        ServerPlayer a = near.get(0);
        for (int i = 1; i < near.size(); i++) {
            ServerPlayer b = near.get(i);
            double apart = a.distanceTo(b);
            if (apart >= 1.0 && apart <= behavior("sever_apart", 16.0)) {
                return new ServerPlayer[]{a, b};
            }
        }
        return new ServerPlayer[]{a, null};
    }

    /** 糸断ちの予兆を始める。始めたら true（自動テストからも）。 */
    public boolean startSever() {
        if (!(level() instanceof ServerLevel level) || severTimer >= 0) {
            return false;
        }
        ServerPlayer[] pair = pick(level);
        if (pair == null) {
            return false;
        }
        severA = pair[0];
        severB = pair[1];
        severTimer = Math.max(10, severSkill().windupTicks());
        setBusy(severTimer + 10);
        getNavigation().stop();
        faceTowards(pair[0].position());
        playAction("skill_sever");
        setTelegraph(TELEGRAPH_ALERT, severTimer, getYRot(), 2.5F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.HOSTILE, 1.2F, 1.6F);
        drawLine(level, pair[0], pair[1]);
        return true;
    }

    private void drawLine(ServerLevel level, ServerPlayer a, @Nullable ServerPlayer b) {
        Vec3 from = a.position().add(0.0, 1.1, 0.0);
        Vec3 to = b == null ? position().add(0.0, getBbHeight() * 0.6, 0.0) : b.position().add(0.0, 1.1, 0.0);
        int n = (int) Math.min(30, Math.max(4, from.distanceTo(to) * 2.0));
        for (int i = 0; i <= n; i++) {
            Vec3 p = from.lerp(to, i / (double) n);
            level.sendParticles(LINE, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /** 糸を断つ（自動テストからも）。断ち切った人の数。 */
    public int landSever() {
        severTimer = -1;
        clearTelegraph();
        if (!(level() instanceof ServerLevel level) || severA == null) {
            return 0;
        }
        EnemyDef.Skill s = severSkill();
        startCooldown("sever", s.cooldownTicks());
        double reach = behavior("sever_range", 10.0) * 1.6;
        ServerPlayer a = severA;
        ServerPlayer b = severB;
        severA = null;
        severB = null;
        int ticks = (int) Math.round(behavior("sever_seconds", 40.0) * 20.0);
        if (!a.isAlive() || a.isRemoved() || a.distanceTo(this) > reach) {
            return 0;
        }
        if (b != null && b.isAlive() && !b.isRemoved() && b.distanceTo(this) <= reach) {
            CutService.cut(a, b, ticks, "severing_blade");
            return 2;
        }
        CutService.cutAlone(a, ticks, "severing_blade");
        return 1;
    }

    /** 自動テスト：決めた2人のあいだで、糸断ちを始める（{@code b} が null ならひとり）。 */
    public void testSever(ServerPlayer a, @Nullable ServerPlayer b) {
        severA = a;
        severB = b;
        severTimer = 1;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        if (severTimer > 0 && severTimer % 4 == 0 && severA != null) {
            drawLine(level, severA, severB);
        }
    }

    private final class SeverGoal extends Goal {
        SeverGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return severTimer < 0 && ready("sever") && getTarget() instanceof ServerPlayer && !SeveringBlade.super.isBusy()
                    && level() instanceof ServerLevel level && pick(level) != null;
        }

        @Override
        public boolean canContinueToUse() {
            return severTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            startSever();
        }

        @Override
        public void tick() {
            getNavigation().stop();
            if (severTimer >= 0 && --severTimer <= 0) {
                landSever();
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.CHAIN_STEP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.CHAIN_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CHAIN_BREAK;
    }
}
