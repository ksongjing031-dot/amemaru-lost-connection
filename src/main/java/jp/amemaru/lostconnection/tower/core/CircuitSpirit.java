package jp.amemaru.lostconnection.tower.core;

import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.UUID;

/**
 * 循環路の守り霊（12月7日。19階。Phase 0-A 9章の19階「循環路の守り霊（味方。光の糸を運ぶ人を守る）」）【補完】。
 *
 * <p>光の糸を受け取った人（{@link #owner}）について飛ぶ、淡い光の霊。打てない（味方）。保存しない。
 * <ul>
 *   <li>運ぶ人のまわり {@code spirit_range} ブロックの魔物（運ぶ人をねらうものを先に）を、2秒ごとに淡い光で打つ（運ぶ人の手柄）</li>
 *   <li>断ちの刃を一度だけ受け止める（{@link #ward}。{@code ward_seconds} 秒でまた受け止められる）</li>
 *   <li>運ぶ人が糸を手放す（つないだ・切れた・ほどけた）と、光になって消える（{@link CoreService} が消す）</li>
 * </ul>
 * 姿は粒だけ（描くものはない。クライアントが毎 tick 粒を出す）。
 */
public class CircuitSpirit extends Entity {
    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER = SynchedEntityData.defineId(CircuitSpirit.class,
            EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> DATA_WARD = SynchedEntityData.defineId(CircuitSpirit.class, EntityDataSerializers.BOOLEAN);
    /** 1回の淡い光の威力（運ぶ人の攻撃とは関係しない決まった値）。 */
    public static final double POWER = 900.0;
    private long wardReadyAt;
    private int strikeCooldown = 20;
    private double range = 8.0;
    private int wardTicks = 400;

    public CircuitSpirit(EntityType<? extends CircuitSpirit> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    /** 守り霊を出す（{@code owner} について飛ぶ）。 */
    @Nullable
    public static CircuitSpirit summon(ServerLevel level, ServerPlayer owner, Vec3 at, double range, int wardSeconds) {
        CircuitSpirit spirit = ModEntities.CIRCUIT_SPIRIT.get().create(level);
        if (spirit == null) {
            return null;
        }
        spirit.entityData.set(DATA_OWNER, Optional.of(owner.getUUID()));
        spirit.range = range;
        spirit.wardTicks = wardSeconds * 20;
        spirit.entityData.set(DATA_WARD, true);
        spirit.moveTo(at.x, at.y + 1.6, at.z, 0.0F, 0.0F);
        level.addFreshEntity(spirit);
        level.sendParticles(CoreBlocks.THREAD, at.x, at.y + 1.6, at.z, 30, 0.4, 0.4, 0.4, 0.02);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ALLAY_AMBIENT_WITH_ITEM, SoundSource.NEUTRAL, 1.0F, 1.2F);
        return spirit;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DATA_OWNER, Optional.empty());
        entityData.define(DATA_WARD, true);
    }

    @Nullable
    public UUID owner() {
        return entityData.get(DATA_OWNER).orElse(null);
    }

    /** 断ちの刃を受け止められるか（受け止めたあと、決まった秒はできない）。 */
    public boolean wardReady() {
        return entityData.get(DATA_WARD);
    }

    /** 断ちの刃を受け止める。受け止めたら true（運ぶ人の糸は切れない）。 */
    public boolean ward() {
        if (!(level() instanceof ServerLevel level) || !wardReady()) {
            return false;
        }
        entityData.set(DATA_WARD, false);
        wardReadyAt = level.getGameTime() + wardTicks;
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 30, 0.5, 0.5, 0.5, 0.06);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.NEUTRAL, 1.2F, 1.4F);
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (tickCount % 2 == 0) {
                level().addParticle(wardReady() ? ParticleTypes.END_ROD : ParticleTypes.WHITE_ASH, getX() + (random.nextDouble() - 0.5) * 0.4,
                        getY() + (random.nextDouble() - 0.5) * 0.4, getZ() + (random.nextDouble() - 0.5) * 0.4, 0.0, 0.01, 0.0);
            }
            return;
        }
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        UUID id = owner();
        ServerPlayer owner = id == null ? null : level.getServer().getPlayerList().getPlayer(id);
        if (owner == null || owner.level() != level || !owner.isAlive()) {
            discard();
            return;
        }
        if (!wardReady() && level.getGameTime() >= wardReadyAt) {
            entityData.set(DATA_WARD, true);
            level.sendParticles(CoreBlocks.THREAD, getX(), getY(), getZ(), 12, 0.3, 0.3, 0.3, 0.02);
        }
        // 運ぶ人の肩のあたりを、ゆっくりまわりながらついていく
        double a = tickCount * 0.12;
        Vec3 want = owner.position().add(Math.cos(a) * 1.2, 2.2 + Math.sin(tickCount * 0.2) * 0.2, Math.sin(a) * 1.2);
        Vec3 here = position();
        Vec3 next = here.add(want.subtract(here).scale(0.35));
        setPos(next.x, next.y, next.z);
        if (--strikeCooldown <= 0) {
            strikeCooldown = 40;
            strike(level, owner);
        }
    }

    /** 運ぶ人のまわりの魔物を、淡い光で打つ（運ぶ人をねらうものを先に）。打った数。 */
    public int strike(ServerLevel level, ServerPlayer owner) {
        AmemaruMob best = null;
        double bestScore = Double.MAX_VALUE;
        for (AmemaruMob mob : level.getEntitiesOfClass(AmemaruMob.class, owner.getBoundingBox().inflate(range))) {
            if (!mob.isAlive() || mob.distanceTo(owner) > range) {
                continue;
            }
            double score = mob.distanceTo(owner) - (mob.getTarget() == owner ? 100.0 : 0.0);
            if (score < bestScore) {
                bestScore = score;
                best = mob;
            }
        }
        if (best == null) {
            return 0;
        }
        jp.amemaru.lostconnection.combat.CombatService.dealStatusDamage(best, POWER, owner,
                jp.amemaru.lostconnection.network.s2c.CombatTextS2C.Kind.DAMAGE);
        Vec3 from = position();
        Vec3 to = best.position().add(0.0, best.getBbHeight() * 0.6, 0.0);
        for (int k = 0; k <= 8; k++) {
            Vec3 p = from.add(to.subtract(from).scale(k / 8.0));
            level.sendParticles(CoreBlocks.THREAD, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        level.playSound(null, best.getX(), best.getY(), best.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.8F, 1.6F);
        return 1;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
