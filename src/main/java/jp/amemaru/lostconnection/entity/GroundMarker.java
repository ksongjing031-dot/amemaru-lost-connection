package jp.amemaru.lostconnection.entity;

import jp.amemaru.lostconnection.core.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * 地面の印（11月22日）：ボスの技の当たる所を、敵の体から離れた所（跳んで降りる所・人の足もと）に赤い円で出す。
 * 見えない小さなもので、決まった時間がたつと消える。保存しない（区画が閉じたら消える）。当たり判定はサーバーの技が持つ（印は見せるだけ）。
 */
public class GroundMarker extends Entity {
    private static final EntityDataAccessor<Float> DATA_RADIUS = SynchedEntityData.defineId(GroundMarker.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_TICKS = SynchedEntityData.defineId(GroundMarker.class, EntityDataSerializers.INT);
    /** 印の種類（色）。11月24日 */
    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(GroundMarker.class, EntityDataSerializers.INT);
    /** 11月30日：帯の印（{@link #KIND_LANE}）の長さと向き。円の印では 0。 */
    private static final EntityDataAccessor<Float> DATA_LENGTH = SynchedEntityData.defineId(GroundMarker.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_YAW = SynchedEntityData.defineId(GroundMarker.class, EntityDataSerializers.FLOAT);
    /**
     * 12月9日のご要望「NULLの攻撃が少し見ずらい」：白い床の上の印か（20階の白い虚空）。クライアントは、暗い影を敷いてから、
     * ふちを太く濃く描く（{@code TelegraphDraw#inked}）。
     */
    private static final EntityDataAccessor<Boolean> DATA_INK = SynchedEntityData.defineId(GroundMarker.class, EntityDataSerializers.BOOLEAN);
    /** 赤：よける所。 */
    public static final int KIND_DANGER = 0;
    /** 青：みんなで集まって受ける所（ボスの「みんなで受ける一撃」）。 */
    public static final int KIND_SHARE = 1;
    /** 緑：芽吹く所（2階のボスの「芽吹きの種」。11月25日）。 */
    public static final int KIND_SEED = 2;
    /** 白：ほかの人から離れる所（5階のボスの「切断判定」。11月25日）。 */
    public static final int KIND_SEVER = 3;
    /** 金：逃げこむ所（安全な所。11月25日：4階のボスの「残響の色」の床のまわり）。 */
    public static final int KIND_SAFE = 4;
    /** 11月25日（8階）：氷の下から何かが来る所（無音の大魚・湖主の突き上げ。氷のひびの色）。 */
    public static final int KIND_CRACK = 5;
    /**
     * 11月28日：部屋のほぼ全体が打たれる所（ボスの大技）。うすい赤で広く塗り、内へ寄ってくる輪で「どこにいても当たる」を見せる。
     * 逃げこむ所は、上に重ねる金の印（{@link #KIND_SAFE}）。
     */
    public static final int KIND_FIELD = 6;
    /**
     * 11月30日：まっすぐな帯（1階のボスの「群れ走り」：広間を横切って群れが走る道）。置いた所から {@code yaw} の向きへ
     * 長さ {@link #length()}、幅は半径の2倍（{@link #placeLane}）。
     */
    public static final int KIND_LANE = 7;
    /** 音の色（白・青・金・紅）の、逃げこむ所（4階のボスの「残響の色」。KIND_NOTE + 音の番号）。 */
    public static final int KIND_NOTE = 10;
    /** 打ったあと、明るく見せておく長さ（tick） */
    private static final int AFTER_TICKS = 4;

    private int life;

    public GroundMarker(EntityType<? extends GroundMarker> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    /** 印を置く（{@code ticks} のあと技が当たる。その少しあとで消える）。 */
    @Nullable
    public static GroundMarker place(ServerLevel level, Vec3 at, float radius, int ticks) {
        return place(level, at, radius, ticks, KIND_DANGER);
    }

    /** 種類（{@link #KIND_DANGER}・{@link #KIND_SHARE}）を決めて印を置く。 */
    @Nullable
    public static GroundMarker place(ServerLevel level, Vec3 at, float radius, int ticks, int kind) {
        return place(level, at, radius, ticks, kind, false);
    }

    /**
     * 種類を決めて印を置く。{@code ink} なら白い床の上の印（12月9日：20階の白い虚空。暗い影の上に濃く描く）。
     */
    @Nullable
    public static GroundMarker place(ServerLevel level, Vec3 at, float radius, int ticks, int kind, boolean ink) {
        GroundMarker marker = create(level, at, radius, ticks, kind, ink);
        if (marker != null) {
            level.addFreshEntity(marker);
        }
        return marker;
    }

    /** 印を作る（まだ世界に置かない。見た目の数を、置く前にそろえる：置いた時に、すべての数がクライアントへ届く）。 */
    @Nullable
    private static GroundMarker create(ServerLevel level, Vec3 at, float radius, int ticks, int kind, boolean ink) {
        GroundMarker marker = ModEntities.GROUND_MARKER.get().create(level);
        if (marker == null) {
            return null;
        }
        marker.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        marker.entityData.set(DATA_RADIUS, radius);
        marker.entityData.set(DATA_TICKS, Math.max(1, ticks));
        marker.entityData.set(DATA_KIND, kind);
        marker.entityData.set(DATA_INK, ink);
        marker.life = Math.max(1, ticks) + AFTER_TICKS;
        return marker;
    }

    /**
     * 帯の印を置く（11月30日：1階のボスの群れ走り）。{@code start} から {@code yaw} の向き（ボスの向きと同じ決まり）へ長さ
     * {@code length}、幅 {@code width}。{@code ticks} のあと技が当たる。
     */
    @Nullable
    public static GroundMarker placeLane(ServerLevel level, Vec3 start, float yaw, float length, float width, int ticks) {
        return placeLane(level, start, yaw, length, width, ticks, false);
    }

    /** 帯の印を置く。{@code ink} なら白い床の上の印（12月9日：20階の NULL の「断ちの十字」など）。 */
    @Nullable
    public static GroundMarker placeLane(ServerLevel level, Vec3 start, float yaw, float length, float width, int ticks, boolean ink) {
        GroundMarker marker = create(level, start, width / 2.0F, ticks, KIND_LANE, ink);
        if (marker != null) {
            marker.entityData.set(DATA_LENGTH, Math.max(0.5F, length));
            marker.entityData.set(DATA_YAW, yaw);
            level.addFreshEntity(marker);
        }
        return marker;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DATA_RADIUS, 1.0F);
        entityData.define(DATA_TICKS, 20);
        entityData.define(DATA_KIND, KIND_DANGER);
        entityData.define(DATA_LENGTH, 0.0F);
        entityData.define(DATA_YAW, 0.0F);
        entityData.define(DATA_INK, false);
    }

    /** 白い床の上の印か（12月9日）。 */
    public boolean ink() {
        return entityData.get(DATA_INK);
    }

    /** 帯の印の長さ（円の印では 0）。 */
    public float length() {
        return entityData.get(DATA_LENGTH);
    }

    /** 帯の印の向き。 */
    public float laneYaw() {
        return entityData.get(DATA_YAW);
    }

    public int kind() {
        return entityData.get(DATA_KIND);
    }

    public float radius() {
        return entityData.get(DATA_RADIUS);
    }

    public int ticks() {
        return entityData.get(DATA_TICKS);
    }

    /** クライアント：置いてから技が当たるまでの割合（0〜1）。 */
    public float progress(float partialTick) {
        return Mth.clamp((tickCount + partialTick) / Math.max(1, ticks()), 0.0F, 1.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && --life <= 0) {
            discard();
        }
        // 11月25日（8階）：静寂の間も、湖主の髭弓を持つ人には、印の所から予兆の音が聞こえる
        if (level().isClientSide() && tickCount == 1) {
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> jp.amemaru.lostconnection.client.LakeSoundFilter.onTelegraph(this));
        }
    }

    /** 円は体より大きいので、画面の外かどうかは円の大きさで決める。 */
    @Override
    public AABB getBoundingBoxForCulling() {
        double r = radius() + 0.5 + length();
        return getBoundingBox().inflate(r, 0.5, r);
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
