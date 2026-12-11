package jp.amemaru.lostconnection.enemy.lab;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import jp.amemaru.lostconnection.enemy.boss.TempBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * 隔離兵器（14階の雑魚。Phase 0-A 9章の14階「隔離兵器（壁を作ってパーティを分断する）」）：実験区画の隔離の機械。四つ脚の白い台の上に、
 * 壁を出す発生器の塔【補完】。
 *
 * <ul>
 *   <li>腕の薙ぎ（{@code skills.swipe}。前の扇）</li>
 *   <li>隔離の壁（{@code skills.wall}）：そばに人が2人以上いると、いちばん近い2人のまん中に、2人を分ける白い壁（長さ
 *       {@code wall_length}・高さ {@code wall_height}）を {@code wall_seconds} 秒だけ立てる。人のいる所と、空気でない所には立てない。
 *       兵器が倒れると、壁はすぐ消える（回りこむ・兵器を先に倒す・待つ）</li>
 *   <li>孤立：そば {@code ally_range} に仲間のいない人は、この兵器から {@code isolated_taken} 倍受ける（離れるな）</li>
 * </ul>
 */
public class Isolator extends AmemaruMob {
    private static final DustParticleOptions WALL = new DustParticleOptions(new Vector3f(0.85F, 0.95F, 1.0F), 1.2F);
    private final TempBlocks walls = new TempBlocks(this);
    private int wallTimer = -1;
    private int wallLeft = -1;
    @Nullable
    private Vec3 wallCenter;
    private Vec3 wallAlong = Vec3.ZERO;

    public Isolator(EntityType<? extends Isolator> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "isolator";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_swipe", "skill_wall"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new WallGoal());
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "swipe", "skill_swipe", TELEGRAPH_CONE, 0.9, SoundEvents.IRON_GOLEM_ATTACK));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.45));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    // ---------------------------------------------------------------- 孤立

    /** その人のそばに、ほかの人がいないか（孤立）。 */
    public boolean isolated(ServerPlayer player) {
        double range = behavior("ally_range", 5.0);
        for (ServerPlayer other : player.serverLevel().getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(range))) {
            if (other != player && other.isAlive() && !other.isSpectator() && other.distanceTo(player) <= range) {
                return false;
            }
        }
        return true;
    }

    /** 孤立した人には、強く当たる（EnemyCombat が技の威力に掛ける）。 */
    @Override
    public double attackPower() {
        double base = super.attackPower();
        if (getTarget() instanceof ServerPlayer target && isolated(target)) {
            return base * behavior("isolated_taken", 1.25);
        }
        return base;
    }

    // ---------------------------------------------------------------- 隔離の壁

    /** いちばん近い2人（そば wall_range の中。2人いなければ null）。 */
    @Nullable
    private ServerPlayer[] pair(ServerLevel level) {
        double range = behavior("wall_range", 14.0);
        List<ServerPlayer> near = new ArrayList<>();
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(range))) {
            if (p.isAlive() && !p.isSpectator() && !p.isCreative() && p.distanceTo(this) <= range) {
                near.add(p);
            }
        }
        if (near.size() < 2) {
            return null;
        }
        near.sort(Comparator.comparingDouble(p -> p.distanceToSqr(this)));
        ServerPlayer a = near.get(0);
        ServerPlayer b = near.get(1);
        double apart = a.distanceTo(b);
        if (apart < 2.0 || apart > behavior("wall_apart", 14.0)) {
            return null;
        }
        return new ServerPlayer[]{a, b};
    }

    /** 壁を立てはじめる（予兆）。始めたら true（自動テストからも）。 */
    public boolean startWall() {
        if (!(level() instanceof ServerLevel level) || wallTimer >= 0 || wallLeft >= 0) {
            return false;
        }
        ServerPlayer[] pair = pair(level);
        if (pair == null) {
            return false;
        }
        EnemyDef def = def();
        EnemyDef.Skill wall = def == null ? null : def.skill("wall", 0.0, 1.5, 14.0, 14.0);
        wallTimer = wall == null ? 30 : Math.max(10, wall.windupTicks());
        Vec3 a = pair[0].position();
        Vec3 b = pair[1].position();
        wallCenter = a.add(b).scale(0.5);
        Vec3 ab = b.subtract(a);
        wallAlong = new Vec3(-ab.z, 0.0, ab.x).normalize();
        setBusy(wallTimer + 10);
        getNavigation().stop();
        playAction("skill_wall");
        setTelegraph(TELEGRAPH_ALERT, wallTimer, getYRot(), 3.0F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.2F, 0.5F);
        // 予兆：壁の立つ線に、白い粒
        drawLine(level, 8);
        return true;
    }

    private void drawLine(ServerLevel level, int count) {
        if (wallCenter == null) {
            return;
        }
        int half = (int) Math.round(behavior("wall_length", 9.0) / 2.0);
        for (int i = -half; i <= half; i++) {
            Vec3 p = wallCenter.add(wallAlong.scale(i));
            level.sendParticles(WALL, p.x, p.y + 0.3, p.z, Math.max(1, count / 4), 0.1, 0.4, 0.1, 0.0);
        }
    }

    /** 壁を立てる（自動テストからも）。立てたブロックの数。 */
    public int raiseWall() {
        wallTimer = -1;
        clearTelegraph();
        EnemyDef def = def();
        if (!(level() instanceof ServerLevel level) || wallCenter == null) {
            return 0;
        }
        EnemyDef.Skill wall = def == null ? null : def.skill("wall", 0.0, 1.5, 14.0, 14.0);
        startCooldown("wall", wall == null ? 280 : wall.cooldownTicks());
        int half = (int) Math.round(behavior("wall_length", 9.0) / 2.0);
        int height = (int) Math.round(behavior("wall_height", 4.0));
        BlockState glass = Blocks.WHITE_STAINED_GLASS.defaultBlockState();
        BlockState bars = Blocks.LIGHT_GRAY_STAINED_GLASS.defaultBlockState();
        List<AABB> people = new ArrayList<>();
        for (Entity e : level.getEntities(this, getBoundingBox().inflate(24.0), e -> e instanceof Player || e instanceof AmemaruMob)) {
            people.add(e.getBoundingBox().inflate(0.2));
        }
        people.add(getBoundingBox().inflate(0.2));
        int placed = 0;
        java.util.Set<BlockPos> done = new java.util.HashSet<>();
        for (double i = -half; i <= half; i += 0.5) {
            Vec3 p = wallCenter.add(wallAlong.scale(i));
            BlockPos column = BlockPos.containing(p.x, p.y + 0.2, p.z);
            if (!done.add(column)) {
                continue;
            }
            // 床の上から（足もとが空気なら、少し下まで探す）
            BlockPos base = column;
            for (int k = 0; k < 3 && level.getBlockState(base.below()).isAir(); k++) {
                base = base.below();
            }
            for (int y = 0; y < height; y++) {
                BlockPos at = base.above(y);
                AABB cell = new AABB(at);
                boolean blocked = false;
                for (AABB box : people) {
                    if (box.intersects(cell)) {
                        blocked = true;
                        break;
                    }
                }
                if (!blocked && walls.place(level, at, y == height - 1 ? bars : glass)) {
                    placed++;
                }
            }
        }
        wallLeft = placed > 0 ? (int) Math.round(behavior("wall_seconds", 8.0) * 20.0) : -1;
        level.playSound(null, wallCenter.x, wallCenter.y, wallCenter.z, SoundEvents.IRON_DOOR_CLOSE, SoundSource.HOSTILE, 1.6F, 0.6F);
        level.playSound(null, wallCenter.x, wallCenter.y, wallCenter.z, SoundEvents.GLASS_PLACE, SoundSource.HOSTILE, 1.4F, 0.7F);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(24.0))) {
            p.displayClientMessage(Component.translatable("message.amemaru.isolator.wall").withStyle(ChatFormatting.WHITE), true);
        }
        return placed;
    }

    /** 壁を消す（時間・兵器が倒れた・消えた）。 */
    public void dropWall() {
        wallLeft = -1;
        if (level() instanceof ServerLevel level && !walls.isEmpty()) {
            walls.restore(level);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.0F, 0.8F);
        }
    }

    /** 立っている壁のブロックの数（自動テスト）。 */
    public int wallSize() {
        return walls.size();
    }

    /** 自動テスト：決めた2つの所のあいだ（2つを結ぶ線に直角）に、壁の線を決める。このあと {@link #raiseWall()} で立つ。 */
    public void testWallBetween(Vec3 a, Vec3 b) {
        wallCenter = a.add(b).scale(0.5);
        Vec3 ab = b.subtract(a);
        wallAlong = new Vec3(-ab.z, 0.0, ab.x).normalize();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        if (wallTimer > 0 && wallTimer % 5 == 0) {
            drawLine(level, 4);
        }
        if (wallLeft >= 0 && --wallLeft <= 0) {
            dropWall();
        }
    }

    @Override
    public void die(DamageSource source) {
        dropWall();
        super.die(source);
    }

    @Override
    public void remove(RemovalReason reason) {
        dropWall();
        super.remove(reason);
    }

    private final class WallGoal extends Goal {
        WallGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return wallTimer < 0 && wallLeft < 0 && ready("wall") && getTarget() instanceof ServerPlayer && !Isolator.super.isBusy()
                    && level() instanceof ServerLevel level && pair(level) != null;
        }

        @Override
        public boolean canContinueToUse() {
            return wallTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            startWall();
        }

        @Override
        public void tick() {
            getNavigation().stop();
            if (wallTimer >= 0 && --wallTimer <= 0) {
                raiseWall();
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.IRON_GOLEM_STEP;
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
        return 0.8F + (random.nextFloat() - 0.5F) * 0.1F;
    }
}
