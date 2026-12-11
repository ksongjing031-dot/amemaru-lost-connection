package jp.amemaru.lostconnection.enemy.garden;

import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.tower.garden.GardenService;
import net.minecraft.ChatFormatting;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

/**
 * 白い花（17階の雑魚。Phase 0-A 9章の17階「白い花（触れると「忘却」状態）」・ロストの侵食「白い花が記憶を消していく」）【補完】：
 * 記憶を吸いつくして真っ白になった、背の高い花。動かない。
 *
 * <ul>
 *   <li>白い吐息（{@code skills.breath}）：人が近づくと、まわりの小さな円に印を出し、予兆のあとで白い花粉を吐く。円の中の人を打ち、
 *       ロスト状態「忘却」（スキル枠ひとつ）</li>
 *   <li>触れると「忘却」：白い吐息に当たる・素手や刃でそばから打つ（{@code touch_reach} のうち）と、白い花に触れたことになる
 *       （ロスト状態「忘却」。隠し称号「白い花を摘まなかった人」を、もう取れない）。弓や魔法で離れて倒せば、触れない</li>
 * </ul>
 */
public class WhiteBloom extends AmemaruMob {
    private int breathTimer = -1;

    public WhiteBloom(EntityType<? extends WhiteBloom> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "white_bloom";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_breath"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new BreathGoal());
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    private EnemyDef.Skill breathSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(0.9, 1.2, 6.0, 2.6, java.util.Map.of()) : def.skill("breath", 0.9, 1.2, 6.0, 2.6);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    protected boolean usesLeash() {
        return false;
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    // ---------------------------------------------------------------- 白い吐息

    /** 白い吐息を始める（自動テストからも）。 */
    public boolean startBreath() {
        if (!(level() instanceof ServerLevel level) || breathTimer >= 0) {
            return false;
        }
        EnemyDef.Skill s = breathSkill();
        breathTimer = Math.max(10, s.windupTicks());
        setBusy(breathTimer + 6);
        playAction("skill_breath");
        setTelegraph(TELEGRAPH_CIRCLE, breathTimer, getYRot(), (float) (s.range() + getBbWidth() / 2.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 0.8F, 1.8F);
        return true;
    }

    /** 白い吐息が打つ。当たった（触れた）人の数（自動テストからも）。 */
    public int landBreath(List<ServerPlayer> players) {
        breathTimer = -1;
        clearTelegraph();
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = breathSkill();
        startCooldown("breath", s.cooldownTicks());
        double r = s.range() + getBbWidth() / 2.0 + 0.3;
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
                continue;
            }
            Vec3 rel = p.position().subtract(position());
            if (rel.x * rel.x + rel.z * rel.z <= r * r && Math.abs(rel.y) < 3.0) {
                EnemyCombat.strike(this, p, s.power(), null);
                touched(p);
                hit++;
            }
        }
        level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 0.8, getZ(), 60, r * 0.5, 0.4, r * 0.5, 0.02);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.SNOW_BREAK, SoundSource.HOSTILE, 1.4F, 0.6F);
        return hit;
    }

    /** 白い花に触れた（「忘却」。触れたことは本人に残る）。 */
    private void touched(ServerPlayer p) {
        GardenService.touchWhite(p, false);
        int ticks = (int) Math.round(behavior("oblivion_seconds", 6.0) * 20.0);
        LostService.inflictOblivion(p, p.getRandom().nextInt(LostService.SKILL_SLOTS), ticks);
        p.displayClientMessage(Component.translatable("message.amemaru.white_bloom.touched").withStyle(ChatFormatting.WHITE), true);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // 素手や刃で、そばから打った（直に打った人が、手の届く所にいる）：白い花に触れた
        if (!level().isClientSide() && source.getEntity() instanceof ServerPlayer p && source.getDirectEntity() == p && !p.isCreative()
                && p.distanceTo(this) <= behavior("touch_reach", 4.0) + getBbWidth() / 2.0) {
            touched(p);
        }
        return super.hurt(source, amount);
    }

    private final class BreathGoal extends Goal {
        BreathGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (breathTimer >= 0 || !ready("breath") || isBusy() || !(level() instanceof ServerLevel level)) {
                return false;
            }
            double reach = breathSkill().range() + getBbWidth() / 2.0 + 1.0;
            for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(reach))) {
                if (p.isAlive() && !p.isSpectator() && !p.isCreative()) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return breathTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            startBreath();
        }

        @Override
        public void tick() {
            if (breathTimer >= 0 && --breathTimer <= 0 && level() instanceof ServerLevel level) {
                landBreath(level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(breathSkill().range() + 3.0)));
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(0.0, Math.min(0.0, getDeltaMovement().y), 0.0);
        if (level().isClientSide() && isAlive() && random.nextInt(3) == 0) {
            level().addParticle(ParticleTypes.WHITE_ASH, getRandomX(0.8), getY() + getBbHeight() * (0.5 + random.nextDouble() * 0.5),
                    getRandomZ(0.8), 0.0, 0.01, 0.0);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_CLUSTER_STEP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SNOW_BREAK;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.POWDER_SNOW_BREAK;
    }
}
