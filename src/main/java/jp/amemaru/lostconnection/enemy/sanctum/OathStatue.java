package jp.amemaru.lostconnection.enemy.sanctum;

import jp.amemaru.lostconnection.combat.AfflictionService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import jp.amemaru.lostconnection.enemy.boss.AmemaruBoss;
import jp.amemaru.lostconnection.entity.GroundMarker;
import jp.amemaru.lostconnection.tower.SoloTest;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 誓約の石像（18階の雑魚。Phase 0-A 9章の18階「誓約の石像」）【補完】：誓いを守る者を見つめる、灰白の石の像。台の上で眠っていて、
 * だれかが近づくか打つと目覚める。創設者たちの誓い「誰かを置いていかないこと。置いていかれた者を、迎えに行くこと」を守らせる。
 *
 * <ul>
 *   <li>誓いの守り（{@code behavior.lone_range}・{@code behavior.lone_taken}）：まわりに仲間のいない人（ひとりで歩く人）が打っても、
 *       刃がほとんど通らない（受けるダメージが {@code lone_taken} 倍）。仲間のそばで打てば、ふつうに通る。階にひとりのときは守らない</li>
 *   <li>石の拳（{@code skills.fist}。まわりの円をたたく）</li>
 *   <li>誓約の鎖（{@code skills.chain}）：仲間から離れてひとりでいる人を、鎖で縛る（縫い止め。{@code seconds} 秒）。迎えに来た仲間が
 *       そばでしゃがむ・清め・時間でほどける</li>
 * </ul>
 */
public class OathStatue extends AmemaruMob {
    private static final EntityDataAccessor<Boolean> DATA_AWAKE = SynchedEntityData.defineId(OathStatue.class, EntityDataSerializers.BOOLEAN);
    private int fistTimer = -1;
    private int chainTimer = -1;
    @Nullable
    private UUID chainTarget;
    private Vec3 chainAt = Vec3.ZERO;
    private final List<UUID> chained = new ArrayList<>();
    private long toldAt = -1000L;
    private int wakeTimer = -1;

    public OathStatue(EntityType<? extends OathStatue> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_AWAKE, false);
    }

    @Override
    public String assetName() {
        return "oath_statue";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_punch", "skill_fist", "skill_chain", "wake"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FistGoal());
        goalSelector.addGoal(1, new ChainGoal());
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "punch", "skill_punch", TELEGRAPH_CONE, 0.7, SoundEvents.STONE_HIT));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, net.minecraft.world.entity.player.Player.class, 8.0F));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 目覚めているか。 */
    public boolean awake() {
        return entityData.get(DATA_AWAKE);
    }

    @Override
    public Map<String, Boolean> boneToggles() {
        return Map.of("eyes", awake(), "moss", !awake());
    }

    private EnemyDef.Skill fistSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(1.4, 1.4, 9.0, 3.5, Map.of()) : def.skill("fist", 1.4, 1.4, 9.0, 3.5);
    }

    private EnemyDef.Skill chainSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(0.5, 1.2, 14.0, 14.0, Map.of()) : def.skill("chain", 0.5, 1.2, 14.0, 14.0);
    }

    // ---------------------------------------------------------------- 眠り・目覚め

    /** 目覚める（自動テストからも）。 */
    public void wake() {
        if (awake() || wakeTimer >= 0 || !(level() instanceof ServerLevel level)) {
            return;
        }
        wakeTimer = 24;
        setBusy(wakeTimer + 4);
        playAction("wake");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 1.6F, 0.5F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE_BRICKS.defaultBlockState()), getX(), getY() + 1.4,
                getZ(), 30, 0.5, 0.8, 0.5, 0.05);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && !awake()) {
            wake();
        }
        super.setTarget(target);
    }

    @Override
    public void onDamagedBy(@Nullable Entity attacker, double amount) {
        super.onDamagedBy(attacker, amount);
        wake();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || !isAlive() || !(level() instanceof ServerLevel level)) {
            return;
        }
        if (wakeTimer >= 0 && --wakeTimer < 0) {
            entityData.set(DATA_AWAKE, true);
        }
        if (!awake()) {
            getNavigation().stop();
            setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
            if (tickCount % 10 == 0) {
                double r = behavior("wake_range", 5.0);
                for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(r))) {
                    if (!p.isSpectator() && !p.isCreative() && p.distanceTo(this) <= r) {
                        wake();
                        break;
                    }
                }
            }
            return;
        }
        if (tickCount % 10 == 0) {
            tickFree(level);
        }
    }

    // ---------------------------------------------------------------- 誓いの守り

    /** その人が、まわりに仲間のいない「ひとり」か（階にひとり・{@link SoloTest} なら、ひとりとはみなさない）。 */
    public boolean lone(ServerPlayer player) {
        if (SoloTest.on() || !(level() instanceof ServerLevel level)) {
            return false;
        }
        return lone(player, level.players());
    }

    /** その人が、{@code players} の中で、まわりに仲間のいない「ひとり」か（自動テストからも）。 */
    public boolean lone(ServerPlayer player, List<? extends ServerPlayer> players) {
        double r = behavior("lone_range", 8.0);
        int others = 0;
        boolean near = false;
        for (ServerPlayer p : players) {
            if (p == player || p.isSpectator() || !p.isAlive() || p.distanceTo(this) > 64.0) {
                continue;
            }
            others++;
            if (p.distanceTo(player) <= r) {
                near = true;
            }
        }
        return others > 0 && !near;
    }

    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        if (attacker instanceof ServerPlayer p && lone(p)) {
            if (level() instanceof ServerLevel level && level.getGameTime() - toldAt > 60) {
                toldAt = level.getGameTime();
                p.displayClientMessage(Component.translatable("message.amemaru.oath_statue.lone").withStyle(ChatFormatting.YELLOW), true);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.6F, 1.6F);
            }
            return behavior("lone_taken", 0.3);
        }
        return 1.0;
    }

    // ---------------------------------------------------------------- 石の拳

    /** 石の拳を始める（自動テストからも）。 */
    public boolean startFist() {
        if (!(level() instanceof ServerLevel level) || fistTimer >= 0 || chainTimer >= 0) {
            return false;
        }
        EnemyDef.Skill s = fistSkill();
        fistTimer = Math.max(12, s.windupTicks());
        setBusy(fistTimer + 10);
        getNavigation().stop();
        playAction("skill_fist");
        setTelegraph(TELEGRAPH_CIRCLE, fistTimer, getYRot(), (float) (s.range() + getBbWidth() / 2.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.STONE_PLACE, SoundSource.HOSTILE, 1.6F, 0.5F);
        return true;
    }

    public int landFist(List<ServerPlayer> players) {
        fistTimer = -1;
        clearTelegraph();
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = fistSkill();
        startCooldown("fist", s.cooldownTicks());
        double r = s.range() + getBbWidth() / 2.0 + 0.4;
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
                continue;
            }
            Vec3 rel = p.position().subtract(position());
            if (rel.x * rel.x + rel.z * rel.z <= r * r && Math.abs(rel.y) < 3.5) {
                EnemyCombat.strike(this, p, s.power(), null);
                hit++;
            }
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE_BRICKS.defaultBlockState()), getX(), getY() + 0.2,
                getZ(), 40, r * 0.4, 0.2, r * 0.4, 0.1);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.8F, 0.6F);
        return hit;
    }

    // ---------------------------------------------------------------- 誓約の鎖

    /** 誓約の鎖を始める（ひとりの人へ。自動テストからも）。始めたら true。 */
    public boolean startChain(ServerPlayer target) {
        if (!(level() instanceof ServerLevel level) || chainTimer >= 0 || fistTimer >= 0) {
            return false;
        }
        EnemyDef.Skill s = chainSkill();
        chainTarget = target.getUUID();
        chainAt = target.position();
        chainTimer = Math.max(16, s.windupTicks());
        setBusy(chainTimer + 6);
        getNavigation().stop();
        faceTowards(chainAt);
        playAction("skill_chain");
        GroundMarker.place(level, chainAt, (float) s.param("radius", 1.8), chainTimer);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 1.6F, 0.6F);
        target.displayClientMessage(Component.translatable("message.amemaru.oath_statue.chain").withStyle(ChatFormatting.YELLOW), true);
        return true;
    }

    public int landChain(List<ServerPlayer> players) {
        chainTimer = -1;
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = chainSkill();
        startCooldown("chain", s.cooldownTicks());
        double r = s.param("radius", 1.8) + 0.4;
        int ticks = (int) Math.round(s.param("seconds", 4.0) * 20.0);
        int hit = 0;
        for (ServerPlayer p : players) {
            double dx = p.getX() - chainAt.x;
            double dz = p.getZ() - chainAt.z;
            if (!p.isAlive() || p.isSpectator() || p.isCreative() || dx * dx + dz * dz > r * r || Math.abs(p.getY() - chainAt.y) > 3.0) {
                continue;
            }
            EnemyCombat.strike(this, p, s.power(), null);
            AfflictionService.root(p, ticks, this);
            chained.add(p.getUUID());
            hit++;
        }
        level.sendParticles(ParticleTypes.CRIT, chainAt.x, chainAt.y + 0.8, chainAt.z, 20, 0.4, 0.6, 0.4, 0.05);
        level.playSound(null, chainAt.x, chainAt.y, chainAt.z, SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.4F, 0.6F);
        chainTarget = null;
        return hit;
    }

    /** 誓約の鎖：縛られた人のそばで、迎えに来た仲間がしゃがむと、ほどける。 */
    private void tickFree(ServerLevel level) {
        if (chained.isEmpty()) {
            return;
        }
        List<ServerPlayer> around = level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(32.0));
        freeChained(level, id -> level.getServer().getPlayerList().getPlayer(id), around);
    }

    /** 自動テスト：決まった人の一覧で、誓約の鎖をほどく（自動テストの人は、サーバーの人の一覧にいないので）。ほどいた数。 */
    public int testFree(List<ServerPlayer> players) {
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        int before = chained.size();
        freeChained(level, id -> players.stream().filter(p -> p.getUUID().equals(id)).findFirst().orElse(null), players);
        return before - chained.size();
    }

    private void freeChained(ServerLevel level, java.util.function.Function<UUID, ServerPlayer> find, List<ServerPlayer> around) {
        chained.removeIf(id -> {
            ServerPlayer bound = find.apply(id);
            if (bound == null || !bound.hasEffect(ModEffects.ROOTED.get())) {
                return true;
            }
            for (ServerPlayer helper : around) {
                if (AmemaruBoss.allyFrees(bound, helper, 2.5)) {
                    bound.removeEffect(ModEffects.ROOTED.get());
                    bound.displayClientMessage(Component.translatable("message.amemaru.oath_statue.freed", helper.getDisplayName())
                            .withStyle(ChatFormatting.AQUA), true);
                    level.sendParticles(ParticleTypes.END_ROD, bound.getX(), bound.getY() + 1.0, bound.getZ(), 12, 0.3, 0.5, 0.3, 0.03);
                    return true;
                }
            }
            return false;
        });
    }

    /** 鎖で縛っている人（自動テスト）。 */
    public List<UUID> chained() {
        return List.copyOf(chained);
    }

    @Nullable
    private ServerPlayer loneTarget(ServerLevel level) {
        double range = chainSkill().range();
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(range))) {
            if (!p.isSpectator() && !p.isCreative() && p.isAlive() && p.distanceTo(this) <= range && lone(p)) {
                return p;
            }
        }
        return null;
    }

    private final class FistGoal extends Goal {
        FistGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return awake() && fistTimer < 0 && chainTimer < 0 && ready("fist") && !isBusy() && getTarget() instanceof ServerPlayer target
                    && target.distanceTo(OathStatue.this) <= fistSkill().range() + getBbWidth() / 2.0;
        }

        @Override
        public boolean canContinueToUse() {
            return fistTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            startFist();
        }

        @Override
        public void tick() {
            getNavigation().stop();
            if (fistTimer >= 0 && --fistTimer <= 0 && level() instanceof ServerLevel level) {
                landFist(level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(fistSkill().range() + 3.0)));
            }
        }
    }

    private final class ChainGoal extends Goal {
        @Nullable
        private ServerPlayer pick;

        ChainGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!awake() || chainTimer >= 0 || fistTimer >= 0 || !ready("chain") || isBusy() || !(level() instanceof ServerLevel level)) {
                return false;
            }
            pick = loneTarget(level);
            return pick != null;
        }

        @Override
        public boolean canContinueToUse() {
            return chainTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            if (pick != null) {
                startChain(pick);
            }
        }

        @Override
        public void tick() {
            getNavigation().stop();
            if (chainTimer >= 0 && --chainTimer <= 0 && level() instanceof ServerLevel level) {
                landChain(level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(chainSkill().range() + 3.0)));
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return awake() ? SoundEvents.STONE_STEP : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.STONE_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.STONE_BREAK;
    }

    @Override
    public float getVoicePitch() {
        return 0.6F;
    }
}
