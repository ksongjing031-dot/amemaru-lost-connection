package jp.amemaru.lostconnection.enemy.garden;

import jp.amemaru.lostconnection.combat.AfflictionService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.boss.AmemaruBoss;
import jp.amemaru.lostconnection.entity.GroundMarker;
import jp.amemaru.lostconnection.tower.garden.GardenService;
import net.minecraft.ChatFormatting;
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
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 棘の残響（17階の雑魚。Phase 0-A 9章の17階「棘の残響」）【補完】：踏みにじられた花壇の記憶が、棘の茂みになって動き出したもの。
 * ゆっくり這い寄り、棘の蔓をふるう。名のある魔物「古い棘の残響」（{@code behavior.old}）も同じ体を借りる。
 *
 * <ul>
 *   <li>棘の鞭（{@code skills.lash}。前の線。{@code width}）</li>
 *   <li>棘の檻（{@code skills.cage}）：ひとりの足もとに円の印。予兆のあとで円の中にいると、棘の檻に閉じこめられる（その場から動けない。
 *       {@code seconds} 秒）。仲間がそばでしゃがむと、ほどける（記憶の庭園では、ほどいた助け合いで記憶の花が咲く）。清めでも、
 *       時間でもほどける（行動を縛る攻撃の3つの答え）。古い棘の残響は、ふたりを同時に閉じこめる</li>
 *   <li>棘の茂み（古い棘の残響だけ。{@code skills.thicket}）：まわりのいくつかの所に円の印。予兆のあとで棘が突き出す</li>
 * </ul>
 */
public class ThornEcho extends AmemaruMob {
    private static final DustParticleOptions ROSE = new DustParticleOptions(new Vector3f(0.86F, 0.36F, 0.52F), 1.0F);
    private int lashTimer = -1;
    private float lashYaw;
    private int cageTimer = -1;
    private final List<Vec3> cageAt = new ArrayList<>();
    private int thicketTimer = -1;
    private final List<Vec3> thicketAt = new ArrayList<>();
    /** 檻に閉じこめた人 → 檻の終わりの tick。 */
    private final Map<UUID, Long> caged = new HashMap<>();

    public ThornEcho(EntityType<? extends ThornEcho> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "thorn_echo";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_lash", "skill_cage", "skill_thicket"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ThicketGoal());
        goalSelector.addGoal(1, new CageGoal());
        goalSelector.addGoal(2, new LashGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 名のある魔物「古い棘の残響」か。 */
    public boolean old() {
        return behavior("old", 0.0) > 0.0;
    }

    private EnemyDef.Skill lashSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(1.1, 0.9, 3.0, 6.0, Map.of()) : def.skill("lash", 1.1, 0.9, 3.0, 6.0);
    }

    private EnemyDef.Skill cageSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(0.6, 1.2, 14.0, 12.0, Map.of()) : def.skill("cage", 0.6, 1.2, 14.0, 12.0);
    }

    private EnemyDef.Skill thicketSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(1.3, 1.4, 12.0, 8.0, Map.of()) : def.skill("thicket", 1.3, 1.4, 12.0, 8.0);
    }

    // ---------------------------------------------------------------- 棘の鞭

    /** 棘の鞭を始める（{@code at} へ向けて。自動テストからも）。 */
    public boolean startLash(Vec3 at) {
        if (!(level() instanceof ServerLevel level) || busyWithSkill()) {
            return false;
        }
        EnemyDef.Skill s = lashSkill();
        faceTowards(at);
        lashYaw = getYRot();
        lashTimer = Math.max(8, s.windupTicks());
        setBusy(lashTimer + 8);
        getNavigation().stop();
        playAction("skill_lash");
        setTelegraph(TELEGRAPH_LINE, lashTimer, lashYaw, (float) (s.range() + getBbWidth() / 2.0), (float) s.param("width", 1.4));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.4F, 0.7F);
        return true;
    }

    /** 棘の鞭が打つ。当たった人の数（自動テストからも）。 */
    public int landLash(List<ServerPlayer> players) {
        lashTimer = -1;
        clearTelegraph();
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = lashSkill();
        startCooldown("lash", s.cooldownTicks());
        Vec3 dir = Vec3.directionFromRotation(0.0F, lashYaw);
        double length = s.range() + getBbWidth() / 2.0;
        double half = s.param("width", 1.4) / 2.0 + 0.4;
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
                continue;
            }
            Vec3 rel = p.position().subtract(position());
            double along = rel.x * dir.x + rel.z * dir.z;
            double side = Math.abs(rel.x * dir.z - rel.z * dir.x);
            if (along >= 0.0 && along <= length + 0.4 && side <= half && Math.abs(rel.y) < 3.0) {
                EnemyCombat.strike(this, p, s.power(), null);
                hit++;
            }
        }
        for (int k = 1; k < (int) length; k++) {
            Vec3 p = position().add(dir.scale(k));
            level.sendParticles(ROSE, p.x, p.y + 0.6, p.z, 3, 0.15, 0.2, 0.15, 0.0);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.4F, 0.6F);
        return hit;
    }

    // ---------------------------------------------------------------- 棘の檻

    /** 棘の檻を始める（{@code targets} のはじめの1人〈古い棘の残響なら2人〉の足もと）。自動テストからも。 */
    public boolean startCage(List<ServerPlayer> targets) {
        if (!(level() instanceof ServerLevel level) || busyWithSkill() || targets.isEmpty()) {
            return false;
        }
        EnemyDef.Skill s = cageSkill();
        cageTimer = Math.max(10, s.windupTicks());
        setBusy(cageTimer + 8);
        getNavigation().stop();
        playAction("skill_cage");
        cageAt.clear();
        int n = old() ? 2 : 1;
        for (ServerPlayer p : targets) {
            if (cageAt.size() >= n) {
                break;
            }
            cageAt.add(p.position());
            GroundMarker.place(level, p.position(), (float) s.param("radius", 1.6), cageTimer);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ROOTED_DIRT_PLACE, SoundSource.HOSTILE, 1.4F, 0.6F);
        return true;
    }

    /** 棘の檻が閉じる（円の中の人を閉じこめる）。閉じこめた人の数（自動テストからも）。 */
    public int landCage(List<ServerPlayer> players) {
        cageTimer = -1;
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = cageSkill();
        startCooldown("cage", s.cooldownTicks());
        double r = s.param("radius", 1.6) + 0.4;
        int ticks = (int) Math.round(s.param("seconds", 5.0) * 20.0);
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
                continue;
            }
            for (Vec3 at : cageAt) {
                double dx = p.getX() - at.x;
                double dz = p.getZ() - at.z;
                if (dx * dx + dz * dz <= r * r && Math.abs(p.getY() - at.y) < 3.0) {
                    EnemyCombat.strike(this, p, s.power(), null);
                    AfflictionService.root(p, ticks, this);
                    caged.put(p.getUUID(), level.getGameTime() + ticks);
                    p.displayClientMessage(Component.translatable("message.amemaru.thorn_echo.caged").withStyle(ChatFormatting.LIGHT_PURPLE), true);
                    level.sendParticles(ROSE, p.getX(), p.getY() + 1.0, p.getZ(), 30, 0.5, 0.8, 0.5, 0.02);
                    hit++;
                    break;
                }
            }
        }
        for (Vec3 at : cageAt) {
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y + 0.6, at.z, 12, 0.6, 0.4, 0.6, 0.05);
        }
        cageAt.clear();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.6F, 0.5F);
        return hit;
    }

    /**
     * 棘の檻：閉じこめた人のそばで、仲間がしゃがむと、ほどける（{@link AmemaruBoss#allyFrees}）。ほどいた助け合いは、記憶の庭園では
     * 記憶の花になる（{@link GardenService#onHelp}）。ほどいた人の数（自動テストからも）。
     */
    public int tickCages(ServerLevel level, List<ServerPlayer> around) {
        if (caged.isEmpty()) {
            return 0;
        }
        long now = level.getGameTime();
        int freed = 0;
        for (var it = caged.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            ServerPlayer bound = level.getServer().getPlayerList().getPlayer(e.getKey());
            if (bound == null) {
                for (ServerPlayer p : around) {
                    if (p.getUUID().equals(e.getKey())) {
                        bound = p;
                        break;
                    }
                }
            }
            if (bound == null || now >= e.getValue() || !bound.hasEffect(ModEffects.ROOTED.get())) {
                it.remove();
                continue;
            }
            for (ServerPlayer helper : around) {
                if (AmemaruBoss.allyFrees(bound, helper, 2.5)) {
                    bound.removeEffect(ModEffects.ROOTED.get());
                    level.sendParticles(ParticleTypes.CHERRY_LEAVES, bound.getX(), bound.getY() + 1.0, bound.getZ(), 20, 0.4, 0.5, 0.4, 0.04);
                    bound.displayClientMessage(Component.translatable("message.amemaru.thorn_echo.freed", helper.getDisplayName())
                            .withStyle(ChatFormatting.AQUA), true);
                    GardenService.onHelp(helper, bound, GardenService.FREE);
                    it.remove();
                    freed++;
                    break;
                }
            }
        }
        return freed;
    }

    /** 檻に閉じこめている人（自動テスト）。 */
    public java.util.Set<UUID> caged() {
        return java.util.Set.copyOf(caged.keySet());
    }

    // ---------------------------------------------------------------- 棘の茂み（古い棘の残響）

    /** 棘の茂みを始める（まわりのいくつかの所と、人の足もと）。自動テストからも。 */
    public boolean startThicket(List<ServerPlayer> players) {
        if (!(level() instanceof ServerLevel level) || busyWithSkill()) {
            return false;
        }
        EnemyDef.Skill s = thicketSkill();
        thicketTimer = Math.max(14, s.windupTicks());
        setBusy(thicketTimer + 8);
        getNavigation().stop();
        playAction("skill_thicket");
        thicketAt.clear();
        float r = (float) s.param("radius", 2.4);
        for (ServerPlayer p : players) {
            thicketAt.add(p.position());
        }
        int extra = (int) Math.round(s.param("count", 4.0));
        for (int i = 0; i < extra; i++) {
            double a = random.nextDouble() * Math.PI * 2.0;
            double d = 3.0 + random.nextDouble() * Math.max(1.0, s.range() - 3.0);
            thicketAt.add(position().add(Math.cos(a) * d, 0.0, Math.sin(a) * d));
        }
        for (Vec3 at : thicketAt) {
            GroundMarker.place(level, at, r, thicketTimer);
        }
        cue(level, Cue.AREA);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ROOTED_DIRT_PLACE, SoundSource.HOSTILE, 1.8F, 0.4F);
        return true;
    }

    /** 棘の茂みが突き出す。当たった人の数（自動テストからも）。 */
    public int landThicket(List<ServerPlayer> players) {
        thicketTimer = -1;
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = thicketSkill();
        startCooldown("thicket", s.cooldownTicks());
        double r = s.param("radius", 2.4) + 0.3;
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
                continue;
            }
            for (Vec3 at : thicketAt) {
                double dx = p.getX() - at.x;
                double dz = p.getZ() - at.z;
                if (dx * dx + dz * dz <= r * r && Math.abs(p.getY() - at.y) < 3.0) {
                    EnemyCombat.strike(this, p, s.power(), null);
                    hit++;
                    break;
                }
            }
        }
        for (Vec3 at : thicketAt) {
            level.sendParticles(ROSE, at.x, at.y + 0.8, at.z, 18, r * 0.4, 0.6, r * 0.4, 0.02);
        }
        thicketAt.clear();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
        return hit;
    }

    private boolean busyWithSkill() {
        return lashTimer >= 0 || cageTimer >= 0 || thicketTimer >= 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive() && random.nextInt(4) == 0) {
                level().addParticle(ROSE, getRandomX(0.8), getY() + getBbHeight() * random.nextDouble(), getRandomZ(0.8), 0.0, 0.01, 0.0);
            }
            return;
        }
        if (tickCount % 5 == 0 && level() instanceof ServerLevel level && !caged.isEmpty()) {
            tickCages(level, level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(32.0)));
        }
    }

    private List<ServerPlayer> near(ServerLevel level, double range) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(range))) {
            if (p.isAlive() && !p.isSpectator() && !p.isCreative()) {
                out.add(p);
            }
        }
        return out;
    }

    private final class LashGoal extends Goal {
        LashGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !busyWithSkill() && !isBusy() && getTarget() instanceof ServerPlayer;
        }

        @Override
        public boolean canContinueToUse() {
            return lashTimer >= 0 || canUse();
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
            if (!(level() instanceof ServerLevel level)) {
                return;
            }
            if (lashTimer >= 0) {
                getNavigation().stop();
                setYRot(lashYaw);
                setYBodyRot(lashYaw);
                if (--lashTimer <= 0) {
                    landLash(near(level, lashSkill().range() + 3.0));
                }
                return;
            }
            if (!(getTarget() instanceof ServerPlayer target) || isBusy()) {
                return;
            }
            double reach = lashSkill().range() + getBbWidth() / 2.0;
            double d = target.distanceTo(ThornEcho.this);
            if (d <= reach - 0.5 && ready("lash")) {
                startLash(target.position());
            } else if (d > reach - 1.0) {
                getNavigation().moveTo(target, 0.9);
            }
        }
    }

    private final class CageGoal extends Goal {
        CageGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !busyWithSkill() && ready("cage") && !isBusy() && getTarget() instanceof ServerPlayer target
                    && target.distanceTo(ThornEcho.this) <= cageSkill().range();
        }

        @Override
        public boolean canContinueToUse() {
            return cageTimer >= 0;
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
            for (ServerPlayer p : near(level, cageSkill().range())) {
                if (p != target) {
                    order.add(p);
                }
            }
            startCage(order);
        }

        @Override
        public void tick() {
            getNavigation().stop();
            if (cageTimer >= 0 && --cageTimer <= 0 && level() instanceof ServerLevel level) {
                landCage(near(level, cageSkill().range() + 4.0));
            }
        }
    }

    private final class ThicketGoal extends Goal {
        ThicketGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return old() && !busyWithSkill() && ready("thicket") && !isBusy() && getTarget() instanceof ServerPlayer target
                    && target.distanceTo(ThornEcho.this) <= thicketSkill().range() + 4.0;
        }

        @Override
        public boolean canContinueToUse() {
            return thicketTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            if (level() instanceof ServerLevel level) {
                startThicket(near(level, thicketSkill().range() + 4.0));
            }
        }

        @Override
        public void tick() {
            getNavigation().stop();
            if (thicketTimer >= 0 && --thicketTimer <= 0 && level() instanceof ServerLevel level) {
                landThicket(near(level, thicketSkill().range() + 6.0));
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ROOTED_DIRT_PLACE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOOD_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOOD_BREAK;
    }
}
