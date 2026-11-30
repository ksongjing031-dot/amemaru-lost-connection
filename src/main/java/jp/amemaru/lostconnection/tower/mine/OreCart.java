package jp.amemaru.lostconnection.tower.mine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 11階の線路を走る荷車（11月30日）【補完】。動きは {@link TrackService} が決める（バニラのトロッコの動きは使わない）。
 * 乗れない・壊せない・保存しない（階を離れたり、読み込みが切れると消え、線路の決まりの方が覚えている）。
 * {@code load}：積んでいる物（0：灼鋼の原石の荷。1：ボスにぶつける重い黒曜石の荷）。
 */
public class OreCart extends Entity {
    public static final int LOAD_ORE = 0;
    public static final int LOAD_HEAVY = 1;
    private static final EntityDataAccessor<Integer> LOAD = SynchedEntityData.defineId(OreCart.class, EntityDataSerializers.INT);

    public OreCart(EntityType<? extends OreCart> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(LOAD, LOAD_ORE);
    }

    public int load() {
        return this.entityData.get(LOAD);
    }

    public void setLoad(int load) {
        this.entityData.set(LOAD, load);
    }

    /** 積んでいる物の見た目。 */
    public BlockState loadState() {
        return load() == LOAD_HEAVY ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.RAW_COPPER_BLOCK.defaultBlockState();
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount > 20 * 600) {
            // 線路の決まりから外れて残った荷車（ありえないが、念のため）
            discard();
        }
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

    @Override
    public boolean shouldBeSaved() {
        return false;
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
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }
}
