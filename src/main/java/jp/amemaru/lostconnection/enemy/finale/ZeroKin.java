package jp.amemaru.lostconnection.enemy.finale;

import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.throne.BuffEater;
import jp.amemaru.lostconnection.entity.GroundMarker;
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
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * 零の眷属（12月7日。20階の雑魚）【補完】：宙に浮かぶ白い面（体はなく、面のまわりを白い糸が回る）。0-A 3章の NULL の力「零化」
 * （強化を消し、回復を届かなくする）を、小さく使う。
 *
 * <ul>
 *   <li>相手から {@code behavior.keep_distance} ブロックほど離れて浮く（近づくと退く）</li>
 *   <li>零の輪（{@code skills.zero}）：狙った人の足もとに灰の輪（{@code windup} 秒）。輪の中に {@code share_need} 人以上いれば、
 *       みなで分けて受け、強化をひとつずつ失うだけ。ひとりで受けると、強化をすべて失い「届かぬ手」（{@code unreached} 秒）。
 *       溜めの間に {@code break} × 最大HP を削るか、よろめかせると止まる（崩せる構え）</li>
 * </ul>
 */
public class ZeroKin extends AmemaruMob {
    private static final DustParticleOptions GREY = new DustParticleOptions(new Vector3f(0.42F, 0.42F, 0.48F), 1.2F);

    @Nullable
    private Vec3 ringAt;
    private int ringTicks = -1;

    public ZeroKin(EntityType<? extends ZeroKin> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
    }

    @Override
    public String assetName() {
        return "zero_kin";
    }

    /** 12月9日：20階の白い床の上で戦う（予兆を、暗い影の上に濃い赤で描く）。 */
    @Override
    public boolean whiteGround() {
        return true;
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_zero"};
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new HoverCastGoal());
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    private EnemyDef.Skill zero() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(0.8, 2.0, 9.0, 2.8, java.util.Map.of()) : def.skill("zero", 0.8, 2.0, 9.0, 2.8);
    }

    /** 零の輪の溜めの最中か（自動テスト）。 */
    public boolean casting() {
        return ringTicks >= 0;
    }

    /** 零の輪を始める（自動テストからも）。 */
    public boolean startZero(ServerLevel level, ServerPlayer target) {
        if (ringTicks >= 0) {
            return false;
        }
        EnemyDef.Skill s = zero();
        ringAt = target.position();
        ringTicks = Math.max(10, s.windupTicks());
        GroundMarker.place(level, ringAt, (float) s.range(), ringTicks, GroundMarker.KIND_SHARE, true);
        beginStance(level, ringTicks, getEnemyMaxHp() * s.param("break", 0.35));
        cue(level, Cue.BREAKABLE);
        playAction("skill_zero");
        faceTowards(ringAt);
        startCooldown("zero", s.cooldownTicks());
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 1.4F, 1.6F);
        return true;
    }

    private void tickZero(ServerLevel level) {
        if (ringTicks < 0 || ringAt == null) {
            return;
        }
        int stance = tickStance();
        if (stance == STANCE_BROKEN) {
            ringTicks = -1;
            ringAt = null;
            endStance();
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.5, getZ(), 12, 0.3, 0.3, 0.3, 0.04);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHIELD_BREAK, SoundSource.HOSTILE, 1.0F, 1.4F);
            setBusy(30);
            return;
        }
        if (ringTicks % 5 == 0) {
            level.sendParticles(GREY, ringAt.x, ringAt.y + 0.2, ringAt.z, 6, zero().range() * 0.5, 0.05, zero().range() * 0.5, 0.0);
        }
        if (--ringTicks > 0 && stance == STANCE_HOLD) {
            return;
        }
        land(level);
    }

    private void land(ServerLevel level) {
        Vec3 at = ringAt;
        ringTicks = -1;
        ringAt = null;
        endStance();
        if (at != null) {
            landAt(level, at, level.players());
        }
    }

    /**
     * 零の輪が落ちる（{@code among} の人のうち、輪の中の人へ）。輪の中に {@code share_need} 人以上いれば分けて受け、ひとりなら強化をすべて
     * 失い「届かぬ手」。自動テストからも（仮の人は、世界の人の一覧にいないので、渡す）。輪の中にいた人の数。
     */
    public int landAt(ServerLevel level, Vec3 at, List<? extends ServerPlayer> among) {
        EnemyDef.Skill s = zero();
        List<ServerPlayer> inside = new ArrayList<>();
        for (ServerPlayer p : among) {
            if (p.isAlive() && !p.isSpectator() && Math.hypot(p.getX() - at.x, p.getZ() - at.z) <= s.range() + 0.3
                    && Math.abs(p.getY() - at.y) < 3.0) {
                inside.add(p);
            }
        }
        level.sendParticles(GREY, at.x, at.y + 0.5, at.z, 40, s.range() * 0.5, 0.3, s.range() * 0.5, 0.02);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.HOSTILE, 1.2F, 0.6F);
        int need = (int) Math.round(s.param("share_need", 2.0));
        if (inside.size() >= need) {
            for (ServerPlayer p : inside) {
                EnemyCombat.strike(this, p, s.power() / inside.size() * need * 0.5, null);
                BuffEater.devourOne(p);
            }
            return inside.size();
        }
        for (ServerPlayer p : inside) {
            EnemyCombat.strike(this, p, s.power(), null);
            BuffEater.devourAll(p);
            LostService.inflict(p, ModEffects.LOST_UNREACHED.get(), (int) Math.round(s.param("unreached", 5.0) * 20.0));
            p.displayClientMessage(Component.translatable("message.amemaru.zero_kin.alone").withStyle(ChatFormatting.GRAY), true);
        }
        return inside.size();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive() && random.nextInt(4) == 0) {
                level().addParticle(ParticleTypes.WHITE_ASH, getRandomX(0.6), getY() + random.nextDouble() * getBbHeight(), getRandomZ(0.6),
                        0.0, 0.0, 0.0);
            }
            return;
        }
        if (level() instanceof ServerLevel level) {
            tickZero(level);
        }
    }

    /** 浮いて、相手から離れた所で零の輪を唱える。 */
    private final class HoverCastGoal extends Goal {
        private int repath;

        HoverCastGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return def() != null && !isReturning();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (!(level() instanceof ServerLevel level)) {
                return;
            }
            if (!(target instanceof ServerPlayer player) || !player.isAlive()) {
                if (--repath <= 0) {
                    repath = 40;
                    Vec3 home = Vec3.atBottomCenterOf(home());
                    getNavigation().moveTo(home.x + (random.nextDouble() - 0.5) * 6.0, home.y + 2.5, home.z + (random.nextDouble() - 0.5) * 6.0,
                            0.6);
                }
                return;
            }
            getLookControl().setLookAt(player, 30.0F, 30.0F);
            if (ringTicks >= 0) {
                getNavigation().stop();
                return;
            }
            double keep = behavior("keep_distance", 7.0);
            double d = distanceTo(player);
            if (--repath <= 0) {
                repath = 12;
                Vec3 away = position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
                if (away.lengthSqr() < 1.0E-4) {
                    away = new Vec3(1.0, 0.0, 0.0);
                }
                away = away.normalize();
                Vec3 want = player.position().add(away.scale(keep)).add(0.0, behavior("hover_height", 2.5), 0.0);
                getNavigation().moveTo(want.x, want.y, want.z, d < keep * 0.6 ? 1.2 : 0.8);
            }
            if (ready("zero") && !isBusy() && d <= zero().param("cast_range", 16.0) && hasLineOfSight(player)) {
                startZero(level, player);
            }
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void die(DamageSource source) {
        ringTicks = -1;
        ringAt = null;
        if (level() instanceof ServerLevel level) {
            level.sendParticles(GREY, getX(), getY() + 0.5, getZ(), 30, 0.4, 0.4, 0.4, 0.02);
        }
        super.die(source);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_BLOCK_RESONATE;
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
        return 1.9F;
    }
}
