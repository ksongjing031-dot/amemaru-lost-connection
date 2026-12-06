package jp.amemaru.lostconnection.enemy.mine;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.entity.GroundMarker;
import jp.amemaru.lostconnection.tower.mine.HeatService;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

/**
 * 爆ぜ岩（11階の雑魚。Phase 0-A 9章の11階「爆ぜ岩（岩に化け、近づくと爆発）」）：坑道の岩に化けた、ひびの入った丸い岩。
 * ひびの奥で、黄色い火がかすかに光っている【補完】。動かない。
 *
 * <ul>
 *   <li>人が近づくか（{@code behavior.wake_range}）、打たれると、ひびが光って震えはじめる（{@code skills.burst.windup} 秒。足もとに
 *       赤い円）。震え終わると<b>爆ぜる</b>（円の中に {@code burst.power}・熱が {@code burst.heat}・吹き飛ばす）。爆ぜた岩は消える
 *       （落とし物はない）</li>
 *   <li>爆ぜる前に倒せば、爆ぜない（遠くから倒すのが楽）。爆ぜると、まわり（{@code behavior.chain_range}）の眠っている爆ぜ岩が
 *       短い時間（{@code behavior.chain_windup} 秒）で震えはじめる</li>
 * </ul>
 */
public class BurstRock extends AmemaruMob {
    private static final EntityDataAccessor<Integer> DATA_FUSE = SynchedEntityData.defineId(BurstRock.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FUSE_LENGTH = SynchedEntityData.defineId(BurstRock.class, EntityDataSerializers.INT);
    private boolean burst;

    public BurstRock(EntityType<? extends BurstRock> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_FUSE, -1);
        entityData.define(DATA_FUSE_LENGTH, 32);
    }

    @Override
    public String assetName() {
        return "burst_rock";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_fuse"};
    }

    @Override
    protected void registerGoals() {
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
    public boolean fireImmune() {
        return true;
    }

    private EnemyDef.Skill burstSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(2.0, 1.6, 0.0, 3.2, Map.of()) : def.skill("burst", 2.0, 1.6, 0.0, 3.2);
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 震えているか（火がついたか）。 */
    public boolean fused() {
        return entityData.get(DATA_FUSE) >= 0;
    }

    /** 震え具合（0〜1。クライアントの見た目）。 */
    public float fuseProgress() {
        int left = entityData.get(DATA_FUSE);
        int length = Math.max(1, entityData.get(DATA_FUSE_LENGTH));
        return left < 0 ? 0.0F : 1.0F - Math.min(1.0F, left / (float) length);
    }

    /** 火をつける（管理者・自動テストからも。{@code ticks} が 0 以下なら定義の長さ）。つけたら true。 */
    public boolean ignite(int ticks) {
        if (fused() || burst || !(level() instanceof ServerLevel level)) {
            return false;
        }
        int length = ticks > 0 ? ticks : Math.max(10, burstSkill().windupTicks());
        entityData.set(DATA_FUSE_LENGTH, length);
        entityData.set(DATA_FUSE, length);
        playAction("skill_fuse");
        GroundMarker.place(level, position(), (float) burstSkill().range(), length, GroundMarker.KIND_DANGER);
        cue(level, Cue.AREA);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.TNT_PRIMED, SoundSource.HOSTILE, 1.2F, 0.6F);
        return true;
    }

    /** 爆ぜる（自動テストからも）。 */
    public void explode() {
        if (burst || !(level() instanceof ServerLevel level)) {
            return;
        }
        burst = true;
        entityData.set(DATA_FUSE, -1);
        EnemyDef.Skill skill = burstSkill();
        double radius = skill.range() + 0.4;
        for (ServerPlayer player : level.players()) {
            double dx = player.getX() - getX();
            double dz = player.getZ() - getZ();
            if (dx * dx + dz * dz <= radius * radius && Math.abs(player.getY() - getY()) < 3.0
                    && EnemyCombat.strike(this, player, skill.power(), null)) {
                HeatService.addHeat(player, skill.param("heat", 10.0));
                Vec3 away = new Vec3(dx, 0.0, dz);
                if (away.lengthSqr() > 1.0E-4) {
                    away = away.normalize().scale(skill.param("push", 1.0));
                    player.push(away.x, 0.45, away.z);
                    player.hurtMarked = true;
                }
            }
        }
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.6, getZ(), 2, 0.4, 0.3, 0.4, 0.0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BASALT.defaultBlockState()), getX(), getY() + 0.6, getZ(), 50,
                radius * 0.4, 0.5, radius * 0.4, 0.2);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.6, getZ(), 30, radius * 0.4, 0.4, radius * 0.4, 0.05);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.6F, 0.8F);
        double chain = behavior("chain_range", 4.5);
        int chainTicks = (int) Math.round(behavior("chain_windup", 0.8) * 20.0);
        for (BurstRock other : level.getEntitiesOfClass(BurstRock.class, getBoundingBox().inflate(chain))) {
            if (other != this && other.isAlive() && !other.fused() && other.distanceTo(this) <= chain) {
                other.ignite(chainTicks);
            }
        }
        discard();
    }

    @Override
    public void onDamagedBy(@javax.annotation.Nullable Entity attacker, double amount) {
        super.onDamagedBy(attacker, amount);
        if (isAlive() && getEnemyHp() > 0) {
            ignite(0);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive()) {
                float p = fuseProgress();
                if (p > 0.0F && random.nextInt(Math.max(1, (int) (4 - p * 3))) == 0) {
                    level().addParticle(ParticleTypes.FLAME, getRandomX(0.5), getY() + getBbHeight() * random.nextFloat(), getRandomZ(0.5), 0.0,
                            0.03, 0.0);
                }
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || !isAlive() || burst) {
            return;
        }
        int left = entityData.get(DATA_FUSE);
        if (left < 0) {
            if (tickCount % 5 == 0) {
                double wake = behavior("wake_range", 3.0);
                for (ServerPlayer player : level.players()) {
                    if (player.isAlive() && !player.isSpectator() && !player.isCreative() && player.distanceTo(this) <= wake) {
                        ignite(0);
                        break;
                    }
                }
            }
            return;
        }
        left--;
        entityData.set(DATA_FUSE, left);
        if (left % 6 == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.STONE_HIT, SoundSource.HOSTILE, 1.0F, 0.6F + 1.0F * fuseProgress());
        }
        if (left <= 0) {
            explode();
        }
    }

    @Override
    public void die(DamageSource source) {
        // 爆ぜる前に倒された：爆ぜない
        entityData.set(DATA_FUSE, -1);
        super.die(source);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.STONE_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.STONE_BREAK;
    }
}
