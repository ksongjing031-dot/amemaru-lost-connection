package jp.amemaru.lostconnection.enemy.garden;

import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.enemy.CrystalBee;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.HoverShootGoal;
import jp.amemaru.lostconnection.entity.CrystalNeedle;
import jp.amemaru.lostconnection.entity.GroundMarker;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * 記憶喰いの蝶（17階の雑魚。Phase 0-A 9章の17階「記憶喰いの蝶」）【補完】：花の記憶を吸って生きる、大きな白紫の蝶。翅の模様が、
 * だれかの顔のように見える。離れた所から鱗粉の粒を飛ばす（{@code skills.needle}。{@link HoverShootGoal}）。
 *
 * <ul>
 *   <li>記憶喰い（{@code skills.devour}）：ひとりへ細い光の糸を伸ばし、予兆のあいだ記憶を吸う（崩せる構え：高い鈴。決まった量を削るか、
 *       よろめかせると止まる）。止められないと、その人はロスト状態「忘却」（スキル枠ひとつ。{@code oblivion_seconds} 秒。仲間と結び直すと
 *       ほどける）</li>
 *   <li>鱗粉の嵐（名のある魔物「大翅の記憶喰い」だけ。{@code skills.storm}）：みなの足もとに円の印。円の中の人を打つ</li>
 * </ul>
 *
 * <p>追跡のできごと「記憶の花びらを運ぶ蝶」（{@code petal_bearer}）の蝶は、巣へ逃げる {@link jp.amemaru.lostconnection.enemy.DenRunner}。
 * だれも狙わず、人に気づくか傷つくと、温室の巣へ飛んで逃げ、ときどき抱えた花びらの重さで止まる（追いつける）。</p>
 */
public class MemoryMoth extends CrystalBee implements jp.amemaru.lostconnection.enemy.DenRunner {
    private static final int RUN_TICKS = 60;
    private static final int REST_TICKS = 25;
    private static final DustParticleOptions LILAC = new DustParticleOptions(new Vector3f(0.86F, 0.72F, 1.0F), 0.9F);
    private int devourTimer = -1;
    private final List<UUID> devouring = new ArrayList<>();
    private int stormTimer = -1;
    private final List<Vec3> stormAt = new ArrayList<>();
    @Nullable
    private BlockPos den;
    private double notice = 12.0;
    private int fleeClock;

    public MemoryMoth(EntityType<? extends MemoryMoth> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "memory_moth";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_needle", "skill_devour", "skill_storm"};
    }

    @Override
    public int projectileStyle() {
        return CrystalNeedle.STYLE_MIST;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new FleeToDenGoal());
        goalSelector.addGoal(1, new StormGoal());
        goalSelector.addGoal(1, new DevourGoal());
        goalSelector.addGoal(2, new HoverShootGoal(this));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 名のある魔物「大翅の記憶喰い」か。 */
    public boolean great() {
        return behavior("great", 0.0) > 0.0;
    }

    private EnemyDef.Skill devourSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(0.6, 2.0, 12.0, 10.0, java.util.Map.of()) : def.skill("devour", 0.6, 2.0, 12.0, 10.0);
    }

    private EnemyDef.Skill stormSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(1.1, 1.4, 14.0, 20.0, java.util.Map.of()) : def.skill("storm", 1.1, 1.4, 14.0, 20.0);
    }

    // ---------------------------------------------------------------- 記憶喰い

    /** 記憶喰いを始める（{@code targets} のうち、はじめの1人〈大翅なら2人〉。自動テストからも）。始めたら true。 */
    public boolean startDevour(List<ServerPlayer> targets) {
        if (!(level() instanceof ServerLevel level) || devourTimer >= 0 || targets.isEmpty() || den != null) {
            return false;
        }
        EnemyDef.Skill s = devourSkill();
        devouring.clear();
        int n = great() ? 2 : 1;
        for (ServerPlayer p : targets) {
            if (devouring.size() >= n) {
                break;
            }
            devouring.add(p.getUUID());
        }
        devourTimer = Math.max(20, s.windupTicks());
        setBusy(devourTimer + 6);
        getNavigation().stop();
        playAction("skill_devour");
        setTelegraph(TELEGRAPH_WINDUP, devourTimer, getYRot(), 0.0F);
        // 崩せる構え（高い鈴）：最大HPの割合だけ削るか、よろめかせると止まる
        beginStance(level, devourTimer, getEnemyMaxHp() * s.param("break", 0.12));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, SoundSource.HOSTILE, 1.2F, 0.6F);
        for (ServerPlayer p : targets) {
            if (devouring.contains(p.getUUID())) {
                p.displayClientMessage(Component.translatable("message.amemaru.memory_moth.devour").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
        }
        return true;
    }

    /** 記憶喰いが決まる（{@code players} のうち、吸っていた人に「忘却」）。忘れさせた人の数（自動テストからも）。 */
    public int landDevour(List<ServerPlayer> players) {
        devourTimer = -1;
        clearTelegraph();
        endStance();
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = devourSkill();
        startCooldown("devour", s.cooldownTicks());
        int ticks = (int) Math.round(behavior("oblivion_seconds", 8.0) * 20.0);
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!devouring.contains(p.getUUID()) || !p.isAlive() || p.isSpectator() || p.isCreative()
                    || p.distanceTo(this) > s.range() + 4.0) {
                continue;
            }
            EnemyCombat.strike(this, p, s.power(), null);
            LostService.inflictOblivion(p, p.getRandom().nextInt(LostService.SKILL_SLOTS), ticks);
            level.sendParticles(LILAC, p.getX(), p.getY() + 1.2, p.getZ(), 20, 0.4, 0.5, 0.4, 0.02);
            hit++;
        }
        devouring.clear();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ALLAY_ITEM_TAKEN, SoundSource.HOSTILE, 1.4F, 0.6F);
        return hit;
    }

    /** 記憶喰いを止められた（崩された）。 */
    private void breakDevour(ServerLevel level) {
        devourTimer = -1;
        devouring.clear();
        clearTelegraph();
        startCooldown("devour", devourSkill().cooldownTicks());
        setBusy(30);
        level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.6, getZ(), 16, 0.4, 0.4, 0.4, 0.1);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 1.2F, 1.6F);
    }

    /** 吸っている人（自動テスト）。 */
    public List<UUID> devouring() {
        return List.copyOf(devouring);
    }

    // ---------------------------------------------------------------- 鱗粉の嵐（大翅）

    /** 鱗粉の嵐を始める（みなの足もとに円）。自動テストからも。 */
    public boolean startStorm(List<ServerPlayer> players) {
        if (!(level() instanceof ServerLevel level) || stormTimer >= 0 || players.isEmpty()) {
            return false;
        }
        EnemyDef.Skill s = stormSkill();
        stormTimer = Math.max(16, s.windupTicks());
        setBusy(stormTimer + 6);
        playAction("skill_storm");
        stormAt.clear();
        float r = (float) s.param("radius", 2.6);
        for (ServerPlayer p : players) {
            stormAt.add(p.position());
            GroundMarker.place(level, p.position(), r, stormTimer);
        }
        cue(level, Cue.AREA);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.HOSTILE, 1.6F, 0.7F);
        return true;
    }

    /** 鱗粉の嵐が打つ。当たった人の数（自動テストからも）。 */
    public int landStorm(List<ServerPlayer> players) {
        stormTimer = -1;
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = stormSkill();
        startCooldown("storm", s.cooldownTicks());
        double r = s.param("radius", 2.6) + 0.3;
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
                continue;
            }
            for (Vec3 at : stormAt) {
                double dx = p.getX() - at.x;
                double dz = p.getZ() - at.z;
                if (dx * dx + dz * dz <= r * r && Math.abs(p.getY() - at.y) < 3.0) {
                    EnemyCombat.strike(this, p, s.power(), null);
                    hit++;
                    break;
                }
            }
        }
        for (Vec3 at : stormAt) {
            level.sendParticles(LILAC, at.x, at.y + 0.6, at.z, 30, r * 0.4, 0.4, r * 0.4, 0.02);
        }
        stormAt.clear();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PHANTOM_SWOOP, SoundSource.HOSTILE, 1.6F, 1.2F);
        return hit;
    }

    // ---------------------------------------------------------------- 追跡のできごと（DenRunner）

    @Override
    public void setDen(@Nullable BlockPos den, double notice) {
        this.den = den;
        this.notice = notice;
        fleeClock = 0;
    }

    @Override
    @Nullable
    public BlockPos den() {
        return den;
    }

    @Override
    public boolean running() {
        return den != null && fleeClock > 0 && fleeClock <= RUN_TICKS;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && den != null) {
            return;
        }
        super.setTarget(target);
    }

    @Override
    protected boolean usesLeash() {
        return den == null && super.usesLeash();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (den != null && level() instanceof ServerLevel level) {
            jp.amemaru.lostconnection.tower.RouteService.onChaseKilled(level, this, source);
        }
    }

    @Nullable
    private ServerPlayer chaser() {
        if (!(level() instanceof ServerLevel level)) {
            return null;
        }
        ServerPlayer best = null;
        double bestDistance = notice * notice;
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator() || player.isCreative()) {
                continue;
            }
            double distance = player.distanceToSqr(this);
            if (distance < bestDistance) {
                best = player;
                bestDistance = distance;
            }
        }
        return best;
    }

    /** 巣（温室の奥の、花びらの寝床）へ飛んで逃げる（人が気づく距離にいる間・傷ついたあと。ときどき止まる）。 */
    private final class FleeToDenGoal extends Goal {
        private int repath;

        FleeToDenGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return den != null;
        }

        @Override
        public boolean canContinueToUse() {
            return den != null && isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (den == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            boolean chased = fleeClock > 0 || chaser() != null || getEnemyHp() < getEnemyMaxHp();
            if (!chased) {
                getNavigation().stop();
                return;
            }
            fleeClock++;
            if (fleeClock == 1) {
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.HOSTILE, 1.0F, 1.8F);
            }
            if (fleeClock > RUN_TICKS) {
                getNavigation().stop();
                setDeltaMovement(getDeltaMovement().scale(0.5));
                if (fleeClock % 10 == 0) {
                    level.sendParticles(ParticleTypes.CHERRY_LEAVES, getX(), getY() + 0.4, getZ(), 3, 0.2, 0.1, 0.2, 0.01);
                }
                if (fleeClock >= RUN_TICKS + REST_TICKS) {
                    fleeClock = chaser() != null ? 1 : 0;
                    repath = 0;
                }
                return;
            }
            if (--repath <= 0) {
                repath = 10;
                getNavigation().moveTo(den.getX() + 0.5, den.getY() + 1.5, den.getZ() + 0.5, 1.2);
            }
            if (fleeClock % 3 == 0) {
                level.sendParticles(LILAC, getX(), getY() + 0.3, getZ(), 2, 0.15, 0.1, 0.15, 0.0);
            }
        }
    }

    private final class DevourGoal extends Goal {
        DevourGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return den == null && devourTimer < 0 && stormTimer < 0 && ready("devour") && !isBusy() && getTarget() instanceof ServerPlayer target
                    && target.distanceTo(MemoryMoth.this) <= devourSkill().range() && hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            return devourTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            if (!(level() instanceof ServerLevel level) || !(getTarget() instanceof ServerPlayer target)) {
                return;
            }
            List<ServerPlayer> order = new ArrayList<>();
            order.add(target);
            for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(devourSkill().range()))) {
                if (p != target && !p.isSpectator() && !p.isCreative()) {
                    order.add(p);
                }
            }
            startDevour(order);
        }

        @Override
        public void tick() {
            getNavigation().stop();
            setDeltaMovement(getDeltaMovement().scale(0.6));
            if (!(level() instanceof ServerLevel level) || devourTimer < 0) {
                return;
            }
            // 吸っている人へ、細い光の糸
            if (devourTimer % 4 == 0) {
                for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(devourSkill().range() + 4.0))) {
                    if (!devouring.contains(p.getUUID())) {
                        continue;
                    }
                    Vec3 a = position().add(0.0, 0.4, 0.0);
                    Vec3 b = p.position().add(0.0, 1.2, 0.0);
                    for (int i = 1; i <= 6; i++) {
                        Vec3 at = a.lerp(b, i / 7.0);
                        level.sendParticles(LILAC, at.x, at.y, at.z, 1, 0.02, 0.02, 0.02, 0.0);
                    }
                }
            }
            int stance = tickStance();
            if (stance == STANCE_BROKEN) {
                breakDevour(level);
                return;
            }
            if (--devourTimer <= 0) {
                landDevour(level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(devourSkill().range() + 4.0)));
            }
        }
    }

    private final class StormGoal extends Goal {
        StormGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return great() && den == null && stormTimer < 0 && devourTimer < 0 && ready("storm") && !isBusy() && getTarget() != null
                    && getTarget().distanceTo(MemoryMoth.this) <= stormSkill().range();
        }

        @Override
        public boolean canContinueToUse() {
            return stormTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            if (level() instanceof ServerLevel level) {
                List<ServerPlayer> near = new ArrayList<>();
                for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(stormSkill().range()))) {
                    if (p.isAlive() && !p.isSpectator() && !p.isCreative()) {
                        near.add(p);
                    }
                }
                startStorm(near);
            }
        }

        @Override
        public void tick() {
            getNavigation().stop();
            setDeltaMovement(getDeltaMovement().scale(0.6));
            if (stormTimer >= 0 && --stormTimer <= 0 && level() instanceof ServerLevel level) {
                landStorm(level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(stormSkill().range() + 4.0)));
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && isAlive() && random.nextInt(3) == 0) {
            level().addParticle(LILAC, getRandomX(0.6), getY() + getBbHeight() * random.nextDouble(), getRandomZ(0.6), 0.0, -0.02, 0.0);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ALLAY_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ALLAY_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.7F;
    }
}
