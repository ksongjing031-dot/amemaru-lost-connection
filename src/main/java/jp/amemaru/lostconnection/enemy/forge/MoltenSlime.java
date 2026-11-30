package jp.amemaru.lostconnection.enemy.forge;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.mine.HeatService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * 溶鉄スライム（12階の雑魚。Phase 0-A 9章の12階「溶鉄スライム」）：鋳型からこぼれた溶けた鉄が、冷えきらないまま動き出したもの【補完】。
 *
 * <ul>
 *   <li>押しつぶし（{@code skills.slam}。まわりの円）と体当たり（{@code skills.touch}）。当たると熱がたまる</li>
 *   <li>通った後に、しばらく溶鉄の跡が残る（踏むと熱がたまる。{@code behavior.trail_heat}）</li>
 *   <li><b>冷えて固まる</b>：冷気の魔法（11階と同じ氷の技）か冷却材の瓶が当たると、{@code behavior.harden_seconds} 秒動けず、
 *       受けるダメージ × {@code behavior.harden_taken}</li>
 *   <li>倒すと、小さな溶鉄スライム（{@link #SMALL}）に分かれる（{@code behavior.split} 匹。小さいものは分かれない）</li>
 * </ul>
 */
public class MoltenSlime extends AmemaruMob {
    public static final ResourceLocation SMALL = AmemaruMod.id("molten_slime_small");
    private static final int TRAIL_LIFE = 100;
    private final Deque<long[]> trail = new ArrayDeque<>();
    private int hardenUntil = -1;

    public MoltenSlime(EntityType<? extends MoltenSlime> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "molten_slime";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_slam", "hardened"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new EnemyMeleeGoal(this, "slam", "skill_slam", TELEGRAPH_CIRCLE, 0.9, SoundEvents.LAVA_POP) {
            @Override
            public boolean canUse() {
                return !hardened() && super.canUse();
            }
        });
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "touch", "attack", TELEGRAPH_WINDUP, 1.0, SoundEvents.MAGMA_CUBE_SQUISH) {
            @Override
            public boolean canUse() {
                return !hardened() && super.canUse();
            }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    // ---------------------------------------------------------------- 冷えて固まる

    /** 冷えて固まる（冷気の魔法・冷却材の瓶。自動テストからも）。 */
    public void harden() {
        hardenUntil = tickCount + (int) Math.round(behavior("harden_seconds", 3.0) * 20);
        setBusy((int) Math.round(behavior("harden_seconds", 3.0) * 20));
        getNavigation().stop();
        clearTelegraph();
        playAction("hardened");
        if (level() instanceof ServerLevel level) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 1.0F, 0.8F);
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.6, getZ(), 12, 0.5, 0.3, 0.5, 0.02);
            for (ServerPlayer player : level.players()) {
                if (player.distanceTo(this) < 10.0) {
                    player.displayClientMessage(Component.translatable("message.amemaru.molten_slime.hardened")
                            .withStyle(ChatFormatting.AQUA), true);
                }
            }
        }
    }

    public boolean hardened() {
        return tickCount <= hardenUntil;
    }

    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        return hardened() ? behavior("harden_taken", 1.5) : 1.0;
    }

    /** 冷気の魔法（その階の熱の決まりの氷の技）が当たると固まる。 */
    @Override
    public void onPlayerSkill(ResourceLocation skill, ServerPlayer caster) {
        super.onPlayerSkill(skill, caster);
        FloorDef def = FloorDefs.floorAt(level(), position());
        FloorFeatures.Heat heat = def == null ? null : def.features().heat();
        if (heat != null && heat.frostSkills().contains(skill)) {
            harden();
        }
    }

    @Override
    public void onSkillHit(String skill, ServerPlayer player) {
        super.onSkillHit(skill, player);
        HeatService.addHeat(player, behavior("slam".equals(skill) ? "slam_heat" : "touch_heat", "slam".equals(skill) ? 10.0 : 5.0));
    }

    // ---------------------------------------------------------------- 溶鉄の跡

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            if (isAlive() && random.nextInt(4) == 0) {
                level().addParticle(hardened() ? ParticleTypes.SMOKE : ParticleTypes.LAVA, getRandomX(0.4), getY() + getBbHeight() * 0.6,
                        getRandomZ(0.4), 0.0, 0.0, 0.0);
            }
            return;
        }
        if (tickCount % 10 != 0 || !isAlive()) {
            return;
        }
        long now = level.getGameTime();
        while (!trail.isEmpty() && now - trail.peekFirst()[3] > TRAIL_LIFE) {
            trail.pollFirst();
        }
        BlockPos here = blockPosition();
        if (!hardened() && (trail.isEmpty() || trail.peekLast()[0] != here.getX() || trail.peekLast()[2] != here.getZ())) {
            trail.addLast(new long[]{here.getX(), here.getY(), here.getZ(), now});
            if (trail.size() > 10) {
                trail.pollFirst();
            }
        }
        double heat = behavior("trail_heat", 2.0);
        for (long[] p : trail) {
            Vec3 at = new Vec3(p[0] + 0.5, p[1], p[2] + 0.5);
            if (random.nextInt(3) == 0) {
                level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.1, at.z, 1, 0.3, 0.0, 0.3, 0.0);
            }
            for (ServerPlayer player : level.players()) {
                if (!player.isSpectator() && player.position().distanceToSqr(at) < 1.4) {
                    HeatService.addHeat(player, heat);
                }
            }
        }
    }

    /** 溶鉄の跡の数（自動テスト）。 */
    public int trailSize() {
        return trail.size();
    }

    // ---------------------------------------------------------------- 分かれる

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        EnemyDef def = def();
        int count = def == null ? 0 : (int) Math.round(def.behavior("split", 0.0));
        for (int i = 0; i < count; i++) {
            MoltenSlime small = ModEntities.MOLTEN_SLIME.get().create(level);
            if (small == null) {
                continue;
            }
            double a = Math.PI * 2.0 * i / Math.max(1, count) + random.nextDouble() * 0.6;
            small.moveTo(getX() + Math.cos(a) * 0.8, getY() + 0.2, getZ() + Math.sin(a) * 0.8, random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(small)) {
                small.moveTo(getX(), getY() + 0.2, getZ(), random.nextFloat() * 360.0F, 0.0F);
            }
            small.setVariant(SMALL);
            small.setHome(BlockPos.containing(position()));
            small.setTransient(true);
            small.setDeltaMovement(Math.cos(a) * 0.25, 0.35, Math.sin(a) * 0.25);
            level.addFreshEntity(small);
            if (source.getEntity() instanceof ServerPlayer killer) {
                small.addThreat(killer, 1.0);
            }
        }
        if (count > 0) {
            level.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.5, getZ(), 16, 0.5, 0.4, 0.5, 0.0);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.MAGMA_CUBE_SQUISH, SoundSource.HOSTILE, 1.0F, 0.8F);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.MAGMA_CUBE_SQUISH_SMALL;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.MAGMA_CUBE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.MAGMA_CUBE_DEATH;
    }
}
