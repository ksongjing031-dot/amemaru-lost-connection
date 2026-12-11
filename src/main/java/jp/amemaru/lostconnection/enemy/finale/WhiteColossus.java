package jp.amemaru.lostconnection.enemy.finale;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.ChargeGoal;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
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

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 白の巨眷属（12月7日。20階の雑魚の大きいもの）【補完】：白い殻をまとった大きな眷属（人の2倍ほど）。殻の下は、白い糸を束ねた体。
 *
 * <ul>
 *   <li>白の殻：受けるダメージ {@code behavior.shell_taken} 倍。{@code break_seconds} 秒のうちに、{@code break_hitters} 人の別々の人に
 *       打たれると、殻が割れる（{@code broken_seconds} 秒は、ふつうに通る）。ひとりでは割れない（ひとりで戦っているなら、
 *       {@code solo_hits} 回打てば割れる）</li>
 *   <li>白の突進（{@code skills.charge}。長い線）・地鳴らし（{@code skills.slam}。まわりの円）</li>
 * </ul>
 */
public class WhiteColossus extends AmemaruMob {
    private static final EntityDataAccessor<Boolean> DATA_BROKEN = SynchedEntityData.defineId(WhiteColossus.class, EntityDataSerializers.BOOLEAN);

    private final Map<UUID, Long> hitters = new HashMap<>();
    private int soloHits;
    private long brokenUntil;
    private long toldAt = -1000L;

    public WhiteColossus(EntityType<? extends WhiteColossus> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_BROKEN, false);
    }

    @Override
    public String assetName() {
        return "white_colossus";
    }

    /** 12月9日：20階の白い床の上で戦う（予兆を、暗い影の上に濃い赤で描く）。 */
    @Override
    public boolean whiteGround() {
        return true;
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_charge", "skill_slam", "shell_break"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ChargeGoal(this, SoundEvents.RAVAGER_ROAR));
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "slam", "skill_slam", TELEGRAPH_CIRCLE, 0.9, SoundEvents.GENERIC_EXPLODE));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.4));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 殻が割れているか（クライアントでも読める）。 */
    public boolean broken() {
        return entityData.get(DATA_BROKEN);
    }

    @Override
    public Map<String, Boolean> boneToggles() {
        return Map.of("shell", !broken(), "cracked", broken());
    }

    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        return broken() ? 1.0 : behavior("shell_taken", 0.3);
    }

    @Override
    public void onDamagedBy(@Nullable Entity attacker, double amount) {
        super.onDamagedBy(attacker, amount);
        if (!(attacker instanceof ServerPlayer player) || !(level() instanceof ServerLevel level) || broken()) {
            return;
        }
        long now = level.getGameTime();
        long window = Math.round(behavior("break_seconds", 5.0) * 20.0);
        hitters.put(player.getUUID(), now);
        hitters.values().removeIf(t -> now - t > window);
        int need = (int) Math.round(behavior("break_hitters", 3.0));
        boolean lone = WhiteKin.alone(player, 12.0);
        if (lone) {
            soloHits++;
        } else {
            soloHits = 0;
        }
        if (hitters.size() >= need || lone && soloHits >= (int) Math.round(behavior("solo_hits", 12.0))) {
            breakShell(level);
        } else if (now - toldAt > 100) {
            toldAt = now;
            player.displayClientMessage(Component.translatable("message.amemaru.white_colossus.shell", need)
                    .withStyle(ChatFormatting.YELLOW), true);
        }
    }

    /** 殻を割る（自動テストからも）。 */
    public void breakShell(ServerLevel level) {
        hitters.clear();
        soloHits = 0;
        brokenUntil = level.getGameTime() + Math.round(behavior("broken_seconds", 10.0) * 20.0);
        entityData.set(DATA_BROKEN, true);
        playAction("shell_break");
        level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + getBbHeight() * 0.6, getZ(), 60, 0.8, 1.0, 0.8, 0.05);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + getBbHeight() * 0.6, getZ(), 16, 0.6, 0.8, 0.6, 0.05);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2.0F, 0.6F);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(16.0))) {
            p.displayClientMessage(Component.translatable("message.amemaru.white_colossus.broken").withStyle(ChatFormatting.AQUA), true);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive() && random.nextInt(4) == 0) {
                level().addParticle(ParticleTypes.WHITE_ASH, getRandomX(0.9), getY() + random.nextDouble() * getBbHeight(), getRandomZ(0.9),
                        0.0, -0.01, 0.0);
            }
            return;
        }
        if (broken() && level().getGameTime() >= brokenUntil) {
            entityData.set(DATA_BROKEN, false);
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.HOSTILE, 1.6F, 0.6F);
        }
    }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + getBbHeight() * 0.5, getZ(), 80, 0.9, 1.2, 0.9, 0.03);
        }
        super.die(source);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_BLOCK_STEP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return broken() ? SoundEvents.GLASS_HIT : SoundEvents.SHIELD_BLOCK;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GLASS_BREAK;
    }

    @Override
    public float getVoicePitch() {
        return 0.6F;
    }
}
