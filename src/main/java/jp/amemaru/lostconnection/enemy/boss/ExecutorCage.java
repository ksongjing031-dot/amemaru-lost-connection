package jp.amemaru.lostconnection.enemy.boss;

import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * 孤立の檻（12月1日。15階のボス、断絶の執行者の第2段階。Phase 0-A 10章「『孤立の檻』で1人を閉じ込め、外から3人以上で叩くと開く」）
 * 【補完】。白い糸を編んだ鳥かごのような檻。中の人は外へ出られない（ロスト状態「孤立」）。外から決まった人数（違う人）が叩くと開く。
 * ひとりのときは、中から決まった回数叩くと開く。時間が来ると、中の人へ大きな一撃を落として消える。自分は倒れない（HPは減らない）。
 */
public class ExecutorCage extends AmemaruMob {
    private static final DustParticleOptions BAR = new DustParticleOptions(new Vector3f(0.96F, 0.97F, 1.0F), 1.0F);
    /** 中の人を引き戻す距離。 */
    public static final double HOLD = 1.3;
    /** 外から叩いた、とする距離（檻のまん中から）。 */
    public static final double OUTSIDE = 1.6;
    @Nullable
    private UUID boss;
    @Nullable
    private ServerPlayer prisoner;
    private int need = 3;
    private int soloHits = 8;
    private int insideHits;
    private int left = 400;
    private final Set<UUID> hitters = new HashSet<>();
    private boolean opened;

    public ExecutorCage(EntityType<? extends ExecutorCage> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "executor_cage";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"open"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    /** 執行者と、中の人と結ぶ（{@code need}：外から叩く人数。0 ならひとり〈中から {@code soloHits} 回〉）。 */
    public void bind(Executor executor, ServerPlayer prisoner, int need, int soloHits, int ticks) {
        this.boss = executor.getUUID();
        this.prisoner = prisoner;
        this.need = need;
        this.soloHits = Math.max(1, soloHits);
        this.left = Math.max(20, ticks);
    }

    @Nullable
    public Executor boss() {
        if (boss == null || !(level() instanceof ServerLevel level)) {
            return null;
        }
        return level.getEntity(boss) instanceof Executor e && e.isAlive() ? e : null;
    }

    @Nullable
    public ServerPlayer prisoner() {
        return prisoner;
    }

    /** 外から叩いた人の数。 */
    public int hitters() {
        return hitters.size();
    }

    public int need() {
        return need;
    }

    public int insideHits() {
        return insideHits;
    }

    public boolean opened() {
        return opened;
    }

    @Override
    public void onDamagedBy(@Nullable Entity attacker, double amount) {
        super.onDamagedBy(attacker, amount);
        setEnemyHp(getEnemyMaxHp());
        if (opened || !(attacker instanceof ServerPlayer player) || !(level() instanceof ServerLevel level)) {
            return;
        }
        hitBy(level, player);
    }

    /** その人が檻を叩いた（自動テストからも）。開いたら true。 */
    public boolean hitBy(ServerLevel level, ServerPlayer player) {
        if (opened) {
            return false;
        }
        level.sendParticles(BAR, getX(), getY() + 1.2, getZ(), 8, 0.6, 0.8, 0.6, 0.0);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_HIT, SoundSource.HOSTILE, 1.2F, 1.2F);
        if (player == prisoner) {
            if (need > 0) {
                player.displayClientMessage(Component.translatable("boss.amemaru.executor.cage_inside").withStyle(ChatFormatting.GRAY), true);
                return false;
            }
            insideHits++;
            player.displayClientMessage(Component.translatable("boss.amemaru.executor.cage_hits", insideHits, soloHits)
                    .withStyle(ChatFormatting.AQUA), true);
            if (insideHits >= soloHits) {
                open(true);
                return true;
            }
            return false;
        }
        if (player.distanceTo(this) < OUTSIDE) {
            return false;
        }
        hitters.add(player.getUUID());
        int n = hitters.size();
        if (prisoner != null) {
            prisoner.displayClientMessage(Component.translatable("boss.amemaru.executor.cage_hitters", n, Math.max(1, need))
                    .withStyle(ChatFormatting.AQUA), true);
        }
        player.displayClientMessage(Component.translatable("boss.amemaru.executor.cage_hitters", n, Math.max(1, need))
                .withStyle(ChatFormatting.AQUA), true);
        if (n >= Math.max(1, need)) {
            open(true);
            return true;
        }
        return false;
    }

    /** 檻が開く（{@code broken}：叩いて開けた）。 */
    public void open(boolean broken) {
        if (opened) {
            return;
        }
        opened = true;
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.2, getZ(), 40, 0.8, 1.0, 0.8, 0.05);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.6F, 0.8F);
            Executor executor = boss();
            if (executor != null) {
                executor.onCageOpened(level, broken);
            } else if (prisoner != null) {
                prisoner.removeEffect(ModEffects.LOST_ISOLATION.get());
            }
        }
        discard();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive() || opened) {
            return;
        }
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        Executor executor = boss();
        if (executor == null || prisoner == null || !prisoner.isAlive() || prisoner.isRemoved()) {
            open(false);
            return;
        }
        // 中の人は外へ出られない（引き戻す）
        Vec3 center = position();
        Vec3 at = prisoner.position();
        double dx = at.x - center.x;
        double dz = at.z - center.z;
        if (dx * dx + dz * dz > HOLD * HOLD) {
            prisoner.teleportTo(center.x, Math.max(at.y, center.y), center.z);
        }
        if (tickCount % 20 == 0) {
            LostService.inflict(prisoner, ModEffects.LOST_ISOLATION.get(), 60);
            level.sendParticles(BAR, center.x, center.y + 1.2, center.z, 12, 0.9, 1.0, 0.9, 0.0);
        }
        if (--left <= 0) {
            opened = true;
            executor.onCageExpired(level, prisoner);
            discard();
        }
    }
}
