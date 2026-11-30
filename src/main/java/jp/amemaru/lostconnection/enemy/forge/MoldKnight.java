package jp.amemaru.lostconnection.enemy.forge;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * 鋳型の騎士（12階の雑魚。Phase 0-A 9章の12階「鋳型の騎士」）：工房の鋳型で鋳られた、黒い鉄の騎士。誰の命令もないまま、今も
 * 工房を見回っている【補完】。
 *
 * <ul>
 *   <li>斬りつけ（{@code skills.slash}。前の扇）。左手の盾で、正面からの攻撃は × {@code behavior.front_taken}</li>
 *   <li><b>鋳型に戻る</b>：初めて倒れると、その場で鋳型に戻り（動かない・傷つかない）、{@code behavior.recast_seconds} 秒で
 *       HPの {@code behavior.recast_hp} の割合で鋳直される。鋳型を {@code behavior.mold_hits} 回打てば、鋳型ごと砕ける（戻らない）</li>
 *   <li>鋳型の騎士長（名のある魔物。{@code skills.summon} がある）：鋳型から騎士を {@code summon.count} 体呼ぶ（呼んだ騎士は鋳型に戻らない）</li>
 * </ul>
 */
public class MoldKnight extends AmemaruMob {
    /** 騎士長が呼んだ騎士の定義（鋳型に戻らない）。 */
    public static final ResourceLocation CAST = AmemaruMod.id("mold_knight_cast");
    private boolean recastDone;
    private int moldTicks;
    private int moldHits;
    private int summonTimer = -1;

    public MoldKnight(EntityType<? extends MoldKnight> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "mold_knight";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_slash", "mold", "recast", "skill_summon"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SummonGoal());
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "slash", "skill_slash", TELEGRAPH_CONE, 1.0, SoundEvents.PLAYER_ATTACK_SWEEP) {
            @Override
            public boolean canUse() {
                return !inMold() && super.canUse();
            }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.5) {
            @Override
            public boolean canUse() {
                return !inMold() && super.canUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 鋳型の騎士長か（騎士を呼ぶ）。 */
    public boolean captain() {
        EnemyDef def = def();
        return def != null && def.skills().containsKey("summon");
    }

    /** 鋳型に戻っているか。 */
    public boolean inMold() {
        return moldTicks > 0;
    }

    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        if (attacker != null && !inMold() && inFront(attacker.position(), behavior("front_angle", 70.0))) {
            return behavior("front_taken", 0.5);
        }
        return 1.0;
    }

    // ---------------------------------------------------------------- 鋳型に戻る

    @Override
    public void die(DamageSource source) {
        boolean canRecast = behavior("recast_seconds", 6.0) > 0.0 && !CAST.equals(variantId()) && !captain();
        if (!recastDone && canRecast && level() instanceof ServerLevel level && !isRemoved()) {
            recastDone = true;
            moldTicks = (int) Math.round(behavior("recast_seconds", 6.0) * 20);
            moldHits = 0;
            setHealth(getMaxHealth());
            setEnemyHp(Math.max(1.0, getEnemyMaxHp() * 0.01));
            getNavigation().stop();
            clearTelegraph();
            setTarget(null);
            playAction("mold");
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.0F, 0.5F);
            level.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.8, getZ(), 10, 0.4, 0.5, 0.4, 0.0);
            for (ServerPlayer player : level.players()) {
                if (player.distanceTo(this) < 16.0) {
                    player.displayClientMessage(Component.translatable("message.amemaru.mold_knight.mold",
                            (int) Math.round(behavior("mold_hits", 3.0))).withStyle(ChatFormatting.GOLD), true);
                }
            }
            return;
        }
        super.die(source);
    }

    /** 鋳型の間：打たれた回数を数え、決まった回数で砕く（その一撃で倒れる）。 */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (inMold() && !level().isClientSide()) {
            if (!(source.getEntity() instanceof ServerPlayer player)) {
                return false;
            }
            moldHits++;
            if (level() instanceof ServerLevel level) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACKSTONE.defaultBlockState()), getX(), getY() + 1.0,
                        getZ(), 14, 0.4, 0.5, 0.4, 0.1);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 1.0F, 0.7F + moldHits * 0.1F);
            }
            if (moldHits >= (int) Math.round(behavior("mold_hits", 3.0))) {
                moldTicks = 0;
                setEnemyHp(0.01);
                player.displayClientMessage(Component.translatable("message.amemaru.mold_knight.shattered").withStyle(ChatFormatting.GOLD), true);
                return super.hurt(source, Math.max(amount, getMaxHealth() * 2.0F));
            }
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || moldTicks <= 0) {
            return;
        }
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        if (--moldTicks == 0) {
            // 鋳直された
            setEnemyHp(getEnemyMaxHp() * behavior("recast_hp", 0.4));
            playAction("recast");
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.HOSTILE, 1.2F, 0.7F);
            level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.0, getZ(), 20, 0.4, 0.6, 0.4, 0.02);
        } else if (moldTicks % 10 == 0) {
            level.sendParticles(ParticleTypes.SMALL_FLAME, getX(), getY() + 0.6, getZ(), 3, 0.3, 0.4, 0.3, 0.01);
        }
    }

    @Override
    public boolean isBusy() {
        return inMold() || super.isBusy();
    }

    /** 自動テスト：鋳型に戻っている残りの tick。 */
    public int moldTicks() {
        return moldTicks;
    }

    // ---------------------------------------------------------------- 騎士長：騎士を呼ぶ

    /** 管理者・自動テスト：騎士を呼ぶ構えを始める。始めたら true。 */
    public boolean startSummon() {
        EnemyDef def = def();
        if (!captain() || def == null || summonTimer >= 0 || !(level() instanceof ServerLevel level)) {
            return false;
        }
        EnemyDef.Skill summon = def.skill("summon", 0.0, 1.5, 0.0, 22.0);
        summonTimer = Math.max(10, summon.windupTicks());
        setBusy(summonTimer + 10);
        getNavigation().stop();
        playAction("skill_summon");
        setTelegraph(TELEGRAPH_ALERT, summonTimer, getYRot(), 3.0F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.4F, 0.6F);
        return true;
    }

    /** 騎士を呼ぶ（自動テストからも）。呼んだ数。 */
    public int landSummon() {
        EnemyDef def = def();
        summonTimer = -1;
        clearTelegraph();
        if (def == null || !(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill summon = def.skill("summon", 0.0, 1.5, 0.0, 22.0);
        startCooldown("summon", summon.cooldownTicks());
        int count = (int) Math.round(summon.param("count", 2.0));
        int made = 0;
        for (int i = 0; i < count; i++) {
            MoldKnight knight = ModEntities.MOLD_KNIGHT.get().create(level);
            if (knight == null) {
                continue;
            }
            double a = Math.PI * 2.0 * i / Math.max(1, count) + getYRot() * Math.PI / 180.0;
            knight.moveTo(getX() + Math.cos(a) * 3.0, getY(), getZ() + Math.sin(a) * 3.0, getYRot(), 0.0F);
            if (!level.noCollision(knight)) {
                knight.moveTo(getX(), getY(), getZ(), getYRot(), 0.0F);
            }
            knight.setVariant(CAST);
            knight.setHome(BlockPos.containing(position()));
            knight.setTransient(true);
            level.addFreshEntity(knight);
            if (getTarget() instanceof ServerPlayer target) {
                knight.addThreat(target, 1.0);
            }
            level.sendParticles(ParticleTypes.LAVA, knight.getX(), knight.getY() + 0.5, knight.getZ(), 8, 0.3, 0.4, 0.3, 0.0);
            made++;
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_USE, SoundSource.HOSTILE, 1.4F, 0.6F);
        return made;
    }

    private final class SummonGoal extends Goal {
        SummonGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return captain() && !inMold() && summonTimer < 0 && ready("summon") && getTarget() instanceof ServerPlayer
                    && !MoldKnight.super.isBusy();
        }

        @Override
        public boolean canContinueToUse() {
            return summonTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            startSummon();
        }

        @Override
        public void tick() {
            getNavigation().stop();
            if (summonTimer >= 0 && --summonTimer <= 0) {
                landSummon();
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ARMOR_EQUIP_IRON;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return (captain() ? 0.6F : 0.9F) + (random.nextFloat() - 0.5F) * 0.1F;
    }
}
