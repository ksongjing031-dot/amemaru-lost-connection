package jp.amemaru.lostconnection.enemy.throne;

import jp.amemaru.lostconnection.combat.PlayerColdService;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.entity.GroundMarker;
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
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import java.util.Map;

/**
 * 氷華のつぼみ（10階の雑魚。Phase 0-A 9章の10階「氷華のつぼみ（時間で爆発）」）：庭の土から生えた、氷の花のつぼみ。動かない【補完】。
 *
 * <ul>
 *   <li>人が近づくと（{@code behavior.wake_range}）、つぼみがひらきはじめる（{@code skills.bloom.windup} 秒。足もとに赤い円。
 *       花びらが少しずつひらき、光が速く脈打つ）。ひらききると<b>弾ける</b>（円の中に {@code bloom.power}・凍えが2つ）。弾けたつぼみは
 *       消える（落とし物はない）</li>
 *   <li>ひらききる前に倒せば、弾けない（遠くから倒すのが楽）。弾けると、まわり（{@code behavior.chain_range}）の眠っている
 *       つぼみが、短い時間（{@code behavior.chain_windup} 秒）でひらきはじめる（連なって弾ける。離れたところから一つをひらかせて、
 *       まとめて弾けさせることもできる）</li>
 *   <li>だれもいなくなると（{@code behavior.close_seconds} 秒）、ひらきかけのつぼみは閉じる</li>
 * </ul>
 */
public class IceBud extends AmemaruMob {
    /** ひらききるまでの残り（tick。眠っているときは -1）と、ひらく長さ（クライアントの見た目のため）。 */
    private static final EntityDataAccessor<Integer> DATA_BLOOM = SynchedEntityData.defineId(IceBud.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BLOOM_LENGTH = SynchedEntityData.defineId(IceBud.class, EntityDataSerializers.INT);
    private int lonely;
    private boolean exploded;

    public IceBud(EntityType<? extends IceBud> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_BLOOM, -1);
        entityData.define(DATA_BLOOM_LENGTH, 80);
    }

    @Override
    public String assetName() {
        return "ice_bud";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_bloom", "skill_close"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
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

    private EnemyDef.Skill bloomSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(1.6, 4.0, 0.0, 3.5, Map.of()) : def.skill("bloom", 1.6, 4.0, 0.0, 3.5);
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** ひらきかけか。 */
    public boolean blooming() {
        return entityData.get(DATA_BLOOM) >= 0;
    }

    /** ひらききるまでの残り（tick）。 */
    public int bloomLeft() {
        return entityData.get(DATA_BLOOM);
    }

    /** ひらき具合（0〜1。クライアントの見た目）。 */
    public float bloomProgress() {
        int left = entityData.get(DATA_BLOOM);
        int length = Math.max(1, entityData.get(DATA_BLOOM_LENGTH));
        return left < 0 ? 0.0F : 1.0F - Math.min(1.0F, left / (float) length);
    }

    /** ひらきはじめる（管理者・自動テストからも。{@code ticks} が 0 以下なら、定義の長さ）。始めたら true。 */
    public boolean startBloom(int ticks) {
        if (blooming() || exploded || !(level() instanceof ServerLevel level)) {
            return false;
        }
        int length = ticks > 0 ? ticks : Math.max(20, bloomSkill().windupTicks());
        entityData.set(DATA_BLOOM_LENGTH, length);
        entityData.set(DATA_BLOOM, length);
        lonely = 0;
        playAction("skill_bloom");
        GroundMarker.place(level, position(), (float) bloomSkill().range(), length, GroundMarker.KIND_DANGER);
        cue(level, Cue.AREA);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.HOSTILE, 1.4F, 0.6F);
        return true;
    }

    private void close(ServerLevel level) {
        entityData.set(DATA_BLOOM, -1);
        playAction("skill_close");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 0.8F, 1.4F);
    }

    /** 弾ける（自動テストからも）。 */
    public void explode() {
        if (exploded || !(level() instanceof ServerLevel level)) {
            return;
        }
        exploded = true;
        entityData.set(DATA_BLOOM, -1);
        EnemyDef.Skill bloom = bloomSkill();
        double radius = bloom.range() + 0.4;
        for (ServerPlayer player : level.players()) {
            double dx = player.getX() - getX();
            double dz = player.getZ() - getZ();
            if (dx * dx + dz * dz <= radius * radius && Math.abs(player.getY() - getY()) < 3.0
                    && EnemyCombat.strike(this, player, bloom.power(), null)) {
                PlayerColdService.chill(player, 2, 100);
            }
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState()), getX(), getY() + 0.6, getZ(),
                60, radius * 0.4, 0.5, radius * 0.4, 0.2);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.8, getZ(), 50, radius * 0.5, 0.6, radius * 0.5, 0.1);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.8, getZ(), 20, 0.5, 0.5, 0.5, 0.15);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2.0F, 0.6F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.8F, 1.6F);
        // まわりの眠っているつぼみが、連なってひらく
        double chain = behavior("chain_range", 5.0);
        int chainTicks = (int) Math.round(behavior("chain_windup", 1.5) * 20.0);
        for (IceBud other : level.getEntitiesOfClass(IceBud.class, getBoundingBox().inflate(chain))) {
            if (other != this && other.isAlive() && !other.blooming() && other.distanceTo(this) <= chain) {
                other.startBloom(chainTicks);
            }
        }
        discard();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive()) {
                float p = bloomProgress();
                int every = p > 0.0F ? Math.max(1, (int) (6 - p * 5)) : 12;
                if (random.nextInt(every) == 0) {
                    level().addParticle(p > 0.0F ? ParticleTypes.END_ROD : ParticleTypes.SNOWFLAKE, getRandomX(0.3),
                            getY() + getBbHeight() * (0.5 + random.nextFloat() * 0.5), getRandomZ(0.3), 0.0, 0.02 + p * 0.04, 0.0);
                }
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || !isAlive() || exploded) {
            return;
        }
        int left = entityData.get(DATA_BLOOM);
        if (left < 0) {
            if (tickCount % 5 == 0 && nearPlayer(level, behavior("wake_range", 5.5)) != null) {
                startBloom(0);
            }
            return;
        }
        left--;
        entityData.set(DATA_BLOOM, left);
        if (left % 10 == 0) {
            float pitch = 0.6F + 1.2F * bloomProgress();
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.0F, pitch);
        }
        if (left <= 0) {
            explode();
            return;
        }
        // だれもいなくなったら、閉じる
        if (nearPlayer(level, behavior("wake_range", 5.5) * 3.0) == null) {
            if (++lonely >= behavior("close_seconds", 6.0) * 20) {
                close(level);
            }
        } else {
            lonely = 0;
        }
    }

    private ServerPlayer nearPlayer(ServerLevel level, double range) {
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && !player.isCreative() && player.distanceTo(this) <= range) {
                return player;
            }
        }
        return null;
    }

    @Override
    public void die(DamageSource source) {
        // 倒された（ひらききる前）：弾けない
        entityData.set(DATA_BLOOM, -1);
        super.die(source);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_CLUSTER_BREAK;
    }
}
