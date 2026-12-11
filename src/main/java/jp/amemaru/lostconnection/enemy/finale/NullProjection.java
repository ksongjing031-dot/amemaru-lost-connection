package jp.amemaru.lostconnection.enemy.finale;

import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.boss.GateKeeper;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.StoryTextS2C;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.finale.FinaleService;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * NULL の投影体（12月7日。20階「世界の中枢」の最終決戦の段階1「四つの環」。Phase 0-A 17章「各環でNULLの投影体と戦い、共有HPを削る。
 * 各環でNULLの力（断絶・忘却・静寂・零化）が一つずつ強く出る」）【補完】。
 *
 * <p>姿は NULL（0-A 5章：白い長衣の人型・目鼻のない白い面に細い一本の線・背に壊れたリンク・コアの環の欠片の光輪・袖と裾の先は切れた糸）。
 * 環ごとに、その力の色がかすかに混じる。技と環のギミックは、19階の四門の番人（{@link GateKeeper}。番人は NULL が力を分けて作った）と
 * 同じ四つの力の形で、投影体ではそれが強く出る：</p>
 * <ul>
 *   <li>環のギミック（結び杭・鳴らない鐘）に要る数は、環にいる人が多いほど増える（{@link #gateNeed}。6人までは2・12人から3・18人で4）</li>
 *   <li>HPは、共有HP（{@link FinaleService}）のうち、その環が受けもつ分。削ったぶんは、そのまま共有HPから減る。HPが0になると膝を
 *       つかず、ほどけて消える（その環を越えた）。時間切れになった環の投影体は、削られなかったぶんを持ったまま、光へ退く</li>
 *   <li>NULL の声（です・ます。「！」は使わない）：現れたとき・HPが半分を切ったとき・ほどけたとき</li>
 * </ul>
 */
public class NullProjection extends GateKeeper {
    private final Set<String> spoken = new HashSet<>();
    private double reported = -1.0;
    private boolean unravelled;
    /** 決戦（{@link FinaleService}）が出した投影体か。決戦が止まった・サーバーが止まって環が閉じたあとに残っていれば、自分で消える。 */
    private boolean finale;

    public NullProjection(EntityType<? extends NullProjection> type, Level level) {
        super(type, level);
    }

    /** 環（{@code sever}・{@code oblivion}・{@code silence}・{@code null}）。 */
    public String ringId() {
        return gateId();
    }

    @Override
    public String assetName() {
        net.minecraft.resources.ResourceLocation id = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(getType());
        return id == null ? "sever_projection" : id.getPath();
    }

    /** 12月9日：20階の白い床の上で戦う（予兆を、暗い影の上に濃い赤で描く）。 */
    @Override
    public boolean whiteGround() {
        return true;
    }

    @Override
    protected double defaultScale(EnemyDef def) {
        // NULL は人の1.5倍ほど（0-A 5章）。環の足場（半径30）に合わせて、門の番人より少し大きく
        return BOSS_SCALE * 1.15;
    }

    @Override
    public Map<String, Boolean> boneToggles() {
        // 第2段階（HP 50%から）：その環の力が強く出る（手もとに、力の色の渦）
        return Map.of("power", shownPhase() >= 2);
    }

    @Override
    protected String keyBase() {
        return "boss.amemaru.null_projection.";
    }

    @Override
    protected boolean fallsOnDeath() {
        return false;
    }

    /** 環にいる人が多いほど、結び杭・鳴らない鐘に要る数が増える（ひとりなら1）。 */
    @Override
    protected int gateNeed() {
        if (alone()) {
            return 1;
        }
        int n = level() instanceof ServerLevel level ? targets(level).size() : 2;
        return Math.max(2, Math.min(4, 2 + (n - 6) / 6));
    }

    /** 結び杭・鳴らない鐘に要る数（自動テスト）。 */
    public int ringNeed() {
        return gateNeed();
    }

    /** 知らせの言語キーの頭（自動テスト）。 */
    public String messageKeyBase() {
        return keyBase();
    }

    /** 決戦が出した投影体にする（{@link FinaleService}）。 */
    public void markFinale() {
        finale = true;
    }

    /** 決戦が出した投影体か。 */
    public boolean finale() {
        return finale;
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("AmemaruFinale", finale);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        finale = tag.getBoolean("AmemaruFinale");
    }

    // ---------------------------------------------------------------- 環

    @Nullable
    private FloorFeatures.Ring ring() {
        return level() instanceof ServerLevel level ? FinaleService.ringDef(level, ringId()) : null;
    }

    @Override
    @Nullable
    protected Vec3 chamberCenterOverride() {
        return level() instanceof ServerLevel level ? FinaleService.ringCenter(level, ringId()) : null;
    }

    @Override
    protected double chamberRadiusOverride() {
        FloorFeatures.Ring ring = ring();
        return ring == null ? -1.0 : ring.radius();
    }

    /** 戦っているか：決戦の段階1で、この環が開いている（自動テストでは決めた人がいる）。 */
    @Override
    public boolean fighting() {
        return testing() || level() instanceof ServerLevel level && FinaleService.ringFighting(level, ringId());
    }

    /** 戦いの曲と演出：環が開いていて、足場に人がいる。 */
    @Override
    protected boolean fightOn() {
        return fighting() && level() instanceof ServerLevel level && !targets(level).isEmpty();
    }

    // ---------------------------------------------------------------- 共有HP

    /** 削られたぶん（最大のHP − 今のHP）。共有HPから減らす。 */
    public double dealt() {
        return Math.max(0.0, getEnemyMaxHp() - getEnemyHp());
    }

    private void report(ServerLevel level, boolean force) {
        double now = dealt();
        if (force || Math.abs(now - reported) >= 1.0) {
            reported = now;
            FinaleService.reportDealt(level, ringId(), now);
        }
    }

    // ---------------------------------------------------------------- 毎 tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive() && random.nextInt(3) == 0) {
                // 袖と裾の先の、切れた糸（ほどけて散る白い粒）
                level().addParticle(ParticleTypes.WHITE_ASH, getRandomX(1.4), getY() + random.nextDouble() * getBbHeight() * 0.6,
                        getRandomZ(1.4), 0.0, -0.02, 0.0);
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || !isAlive() || isRemoved()) {
            return;
        }
        // 決戦が出した投影体で、その環がもう開いていない（決戦が止まった・サーバーが止まって、区切りが進んだ）なら、光へ退く
        if (finale && tickCount % 20 == 7 && !FinaleService.ringActive(level.getServer(), ringId())) {
            clearParticipants();
            discard();
            return;
        }
        if (tickCount % 10 == 0) {
            report(level, false);
            // HPの帯は、環の足場にいる人へ（部屋のないボスなので、自分で決める）
            setParticipants(fighting() ? targets(level) : List.of());
        }
        if (fighting() && !testing() && tickCount % 20 == 0 && !targets(level).isEmpty()) {
            say(level, "start");
            if (phase() >= 2) {
                say(level, "phase");
            }
        }
    }

    /** NULL の声を、環にいる人へ（ひとつの言葉は一度だけ）。 */
    public void say(ServerLevel level, String key) {
        if (!spoken.add(key)) {
            return;
        }
        String text = Component.translatable("finale.amemaru.null." + ringId() + "." + key).getString();
        List<ServerPlayer> to = targets(level);
        for (ServerPlayer p : to) {
            ModNetwork.sendTo(p, new StoryTextS2C(StoryTextS2C.Kind.SUBTITLE, "NULL", text, 90));
        }
        // 無音に近い、高い耳鳴りのような音（0-A 5章）
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 0.7F, 1.9F);
    }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel level && !unravelled && !isRemoved()) {
            unravelled = true;
            say(level, "unravel");
            setEnemyHp(0.0);
            setHealth(0.0F);
            report(level, true);
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + getBbHeight() * 0.5, getZ(), 120, 1.4, 2.0, 1.4, 0.08);
            level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + getBbHeight() * 0.5, getZ(), 160, 2.0, 2.4, 2.0, 0.02);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 2.0F, 1.4F);
            FinaleService.onProjectionUnravelled(level, this);
        }
        super.die(source);
    }

    /** 時間切れ：削られなかったぶんを持ったまま、光へ退く（落とし物と経験値はない）。 */
    public void withdraw(ServerLevel level) {
        if (isRemoved()) {
            return;
        }
        say(level, "withdraw");
        report(level, true);
        clearParticipants();
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + getBbHeight() * 0.5, getZ(), 60, 1.0, 2.0, 1.0, 0.05);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.HOSTILE, 1.6F, 0.6F);
        discard();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    @Override
    public float getVoicePitch() {
        return 1.8F;
    }
}
