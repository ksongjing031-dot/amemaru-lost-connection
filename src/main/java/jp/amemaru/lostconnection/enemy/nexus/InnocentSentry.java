package jp.amemaru.lostconnection.enemy.nexus;

import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;

/**
 * 無垢の歩哨（15階の雑魚。Phase 0-A 9章の15階「無垢の歩哨（白い幾何学の兵）」。0-A 5章の NULL の力「白の眷属：切れた糸から白い兵を
 * 作る＝白い幾何学の敵（ヌル体）」）：白い立方体の胴に、八面体の頭と、細い輪をつけた兵【補完】。
 *
 * <ul>
 *   <li>槍の突き（{@code skills.thrust}。前の扇）</li>
 *   <li>白の閃き（{@code skills.flash}）：前の扇の中の人を少し打ち、ロスト状態「名奪い」{@code flash_seconds} 秒（ほかの人の名前と姿が
 *       白い影に見える。15階のボスの「名を奪う」の前触れ）</li>
 *   <li>隊列：そば {@code formation_range} に、ほかの歩哨が2体以上いると、受けるダメージ × {@code formation_taken}（隊を崩せ）</li>
 * </ul>
 */
public class InnocentSentry extends AmemaruMob {
    private int flashTimer = -1;
    private float lockedYaw;

    public InnocentSentry(EntityType<? extends InnocentSentry> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "innocent_sentry";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_thrust", "skill_flash"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FlashGoal());
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "thrust", "skill_thrust", TELEGRAPH_CONE, 0.85, SoundEvents.TRIDENT_THROW));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.4));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    private EnemyDef.Skill flashSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(0.6, 1.0, 12.0, 7.0, java.util.Map.of()) : def.skill("flash", 0.6, 1.0, 12.0, 7.0);
    }

    /** そばの、ほかの歩哨の数。 */
    public int formation() {
        double range = behavior("formation_range", 5.0);
        int n = 0;
        for (InnocentSentry other : level().getEntitiesOfClass(InnocentSentry.class, getBoundingBox().inflate(range))) {
            if (other != this && other.isAlive() && other.distanceTo(this) <= range) {
                n++;
            }
        }
        return n;
    }

    /** 隊列：ほかの歩哨が2体以上そばにいると、受けるダメージが減る。 */
    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        return formation() >= 2 ? behavior("formation_taken", 0.7) : 1.0;
    }

    /** 白の閃きを始める。始めたら true（自動テストからも）。 */
    public boolean startFlash() {
        if (!(level() instanceof ServerLevel level) || flashTimer >= 0) {
            return false;
        }
        EnemyDef.Skill s = flashSkill();
        if (getTarget() != null) {
            faceTowards(getTarget().position());
        }
        lockedYaw = getYRot();
        flashTimer = Math.max(1, s.windupTicks());
        setBusy(flashTimer + 8);
        getNavigation().stop();
        playAction("skill_flash");
        setTelegraph(TELEGRAPH_CONE, flashTimer, lockedYaw, (float) (s.range() + getBbWidth() / 2.0), (float) s.param("angle", 70.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.4F, 1.8F);
        return true;
    }

    /** 白の閃き。当たった人の数。 */
    public int landFlash() {
        if (!(level() instanceof ServerLevel level)) {
            flashTimer = -1;
            clearTelegraph();
            return 0;
        }
        return flashAt(level, level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(flashSkill().range() + 1.0)));
    }

    /**
     * 自動テスト：決めた人たちへ、白の閃きを当てる（自動テストの人は、世界の人の一覧にいないため）。前の扇の中の人だけに当たる。
     * 当たった人の数。
     */
    public int testFlash(List<ServerPlayer> players) {
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        lockedYaw = getYRot();
        return flashAt(level, players);
    }

    private int flashAt(ServerLevel level, List<ServerPlayer> players) {
        flashTimer = -1;
        clearTelegraph();
        EnemyDef.Skill s = flashSkill();
        startCooldown("flash", s.cooldownTicks());
        double half = s.param("angle", 70.0) / 2.0;
        int ticks = (int) Math.round(behavior("flash_seconds", 6.0) * 20.0);
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative() || p.distanceTo(this) - getBbWidth() / 2.0 > s.range() + 0.6
                    || !inFront(p.position(), half) || Math.abs(p.getY() - getY()) > 3.0) {
                continue;
            }
            EnemyCombat.strike(this, p, s.power(), null);
            LostService.inflict(p, ModEffects.LOST_NAMELESS.get(), ticks);
            hit++;
        }
        level.sendParticles(ParticleTypes.FLASH, getX(), getY() + getBbHeight() * 0.7, getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + getBbHeight() * 0.7, getZ(), 30, 1.2, 0.6, 1.2, 0.1);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.4F, 1.6F);
        return hit;
    }

    private final class FlashGoal extends Goal {
        FlashGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return flashTimer < 0 && ready("flash") && getTarget() instanceof ServerPlayer target && !InnocentSentry.super.isBusy()
                    && target.distanceTo(InnocentSentry.this) <= flashSkill().range();
        }

        @Override
        public boolean canContinueToUse() {
            return flashTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            startFlash();
        }

        @Override
        public void tick() {
            getNavigation().stop();
            setYRot(lockedYaw);
            setYBodyRot(lockedYaw);
            if (flashTimer >= 0 && --flashTimer <= 0) {
                landFlash();
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_BLOCK_STEP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_CLUSTER_BREAK;
    }
}
