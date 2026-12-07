package jp.amemaru.lostconnection.enemy.sanctum;

import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import jp.amemaru.lostconnection.entity.GroundMarker;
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
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

/**
 * 沈黙の司祭（18階の雑魚。Phase 0-A 9章の18階「沈黙の司祭（範囲の音を消す）」）【補完】：灰白の長衣に、口をふさぐ白い面。香炉を
 * 下げている。仲間の後ろに下がって祈る（近づかれると離れる）。名のある魔物「沈黙の大司祭」（{@code behavior.high}）も同じ体を借りる。
 *
 * <ul>
 *   <li>香炉打ち（{@code skills.censer}。前の扇。近づかれたとき）</li>
 *   <li>沈黙の祈り（{@code skills.hush}）：ひとりの足もとに円の印。予兆のあとで、円の中の人をロスト状態「静寂」（強さ1：効果音・
 *       予兆の音・予兆の印・仲間の欄が消える。{@code seconds} 秒）。清め・静寂払い・結び直し・時間でほどける</li>
 *   <li>白い祈祷（{@code skills.mend}）：まわりの魔物を癒やす（崩せる構え：高い鈴。決まった量を削るか、よろめかせると止まる）</li>
 *   <li>静寂の鐘（大司祭だけ。{@code skills.bell}）：まわりの大きな円。円の中の人みなを「静寂」（強さ1）。沈黙の祈りも2人へ</li>
 * </ul>
 */
public class SilentPriest extends AmemaruMob {
    private static final DustParticleOptions HUSH = new DustParticleOptions(new Vector3f(0.78F, 0.8F, 0.86F), 1.2F);
    private int hushTimer = -1;
    private final List<Vec3> hushAt = new ArrayList<>();
    private int mendTimer = -1;
    private int bellTimer = -1;

    public SilentPriest(EntityType<? extends SilentPriest> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "silent_priest";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_censer", "skill_hush", "skill_mend", "skill_bell"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new BellGoal());
        goalSelector.addGoal(1, new MendGoal());
        goalSelector.addGoal(1, new HushGoal());
        goalSelector.addGoal(2, new KeepAwayGoal());
        goalSelector.addGoal(3, new EnemyMeleeGoal(this, "censer", "skill_censer", TELEGRAPH_CONE, 0.85, SoundEvents.CHAIN_HIT));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.35));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 名のある魔物「沈黙の大司祭」か。 */
    public boolean high() {
        return behavior("high", 0.0) > 0.0;
    }

    @Override
    public Map<String, Boolean> boneToggles() {
        return Map.of("mitre", high());
    }

    private EnemyDef.Skill hushSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(0.6, 1.6, 12.0, 16.0, Map.of()) : def.skill("hush", 0.6, 1.6, 12.0, 16.0);
    }

    private EnemyDef.Skill mendSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(0.0, 2.4, 16.0, 10.0, Map.of()) : def.skill("mend", 0.0, 2.4, 16.0, 10.0);
    }

    private EnemyDef.Skill bellSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(0.8, 2.0, 22.0, 9.0, Map.of()) : def.skill("bell", 0.8, 2.0, 22.0, 9.0);
    }

    private boolean idle() {
        return hushTimer < 0 && mendTimer < 0 && bellTimer < 0;
    }

    // ---------------------------------------------------------------- 沈黙の祈り

    /** 沈黙の祈りを始める（{@code targets} のうち、はじめの1人〈大司祭なら2人〉の足もと。自動テストからも）。 */
    public boolean startHush(List<ServerPlayer> targets) {
        if (!(level() instanceof ServerLevel level) || !idle() || targets.isEmpty()) {
            return false;
        }
        EnemyDef.Skill s = hushSkill();
        hushTimer = Math.max(16, s.windupTicks());
        setBusy(hushTimer + 6);
        getNavigation().stop();
        playAction("skill_hush");
        hushAt.clear();
        int n = high() ? 2 : 1;
        float r = (float) s.param("radius", 3.0);
        for (ServerPlayer p : targets) {
            if (hushAt.size() >= n) {
                break;
            }
            hushAt.add(p.position());
            GroundMarker.place(level, p.position(), r, hushTimer, GroundMarker.KIND_SEVER);
            p.displayClientMessage(Component.translatable("message.amemaru.silent_priest.hush").withStyle(ChatFormatting.GRAY), true);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 0.8F, 0.5F);
        return true;
    }

    /** 沈黙の祈りが決まる（円の中の人を「静寂」）。静寂にした人の数（自動テストからも）。 */
    public int landHush(List<ServerPlayer> players) {
        hushTimer = -1;
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = hushSkill();
        startCooldown("hush", s.cooldownTicks());
        double r = s.param("radius", 3.0) + 0.3;
        int ticks = (int) Math.round(s.param("seconds", 8.0) * 20.0);
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
                continue;
            }
            for (Vec3 at : hushAt) {
                double dx = p.getX() - at.x;
                double dz = p.getZ() - at.z;
                if (dx * dx + dz * dz <= r * r && Math.abs(p.getY() - at.y) < 3.0) {
                    EnemyCombat.strike(this, p, s.power(), null);
                    LostService.inflict(p, ModEffects.LOST_SILENCE.get(), ticks, 1);
                    hit++;
                    break;
                }
            }
        }
        for (Vec3 at : hushAt) {
            level.sendParticles(HUSH, at.x, at.y + 0.8, at.z, 40, r * 0.4, 0.6, r * 0.4, 0.01);
        }
        hushAt.clear();
        return hit;
    }

    // ---------------------------------------------------------------- 白い祈祷

    /** 白い祈祷を始める（崩せる構え。自動テストからも）。 */
    public boolean startMend() {
        if (!(level() instanceof ServerLevel level) || !idle()) {
            return false;
        }
        EnemyDef.Skill s = mendSkill();
        mendTimer = Math.max(20, s.windupTicks());
        setBusy(mendTimer + 6);
        getNavigation().stop();
        playAction("skill_mend");
        setTelegraph(TELEGRAPH_WINDUP, mendTimer, getYRot(), 0.0F);
        beginStance(level, mendTimer, getEnemyMaxHp() * s.param("break", 0.1));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 1.2F, 1.4F);
        return true;
    }

    /** 白い祈祷が決まる（まわりの魔物を癒やす）。癒やした数。 */
    public int landMend() {
        mendTimer = -1;
        clearTelegraph();
        endStance();
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = mendSkill();
        startCooldown("mend", s.cooldownTicks());
        int n = 0;
        for (AmemaruMob mob : level.getEntitiesOfClass(AmemaruMob.class, getBoundingBox().inflate(s.range()))) {
            if (mob == this || !mob.isAlive() || mob.getEnemyHp() >= mob.getEnemyMaxHp()) {
                continue;
            }
            mob.setEnemyHp(Math.min(mob.getEnemyMaxHp(), mob.getEnemyHp() + mob.getEnemyMaxHp() * s.param("heal", 0.08)));
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, mob.getX(), mob.getY() + 1.2, mob.getZ(), 6, 0.3, 0.4, 0.3, 0.0);
            n++;
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.2F, 0.8F);
        return n;
    }

    private void breakMend(ServerLevel level) {
        mendTimer = -1;
        clearTelegraph();
        startCooldown("mend", mendSkill().cooldownTicks());
        setBusy(30);
        level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1.0, getZ(), 16, 0.4, 0.4, 0.4, 0.1);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.0F, 1.6F);
    }

    // ---------------------------------------------------------------- 静寂の鐘（大司祭）

    public boolean startBell() {
        if (!(level() instanceof ServerLevel level) || !idle()) {
            return false;
        }
        EnemyDef.Skill s = bellSkill();
        bellTimer = Math.max(20, s.windupTicks());
        setBusy(bellTimer + 8);
        getNavigation().stop();
        playAction("skill_bell");
        setTelegraph(TELEGRAPH_CIRCLE, bellTimer, getYRot(), (float) (s.range() + getBbWidth() / 2.0));
        cue(level, Cue.AREA);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.6F, 0.5F);
        return true;
    }

    public int landBell(List<ServerPlayer> players) {
        bellTimer = -1;
        clearTelegraph();
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = bellSkill();
        startCooldown("bell", s.cooldownTicks());
        double r = s.range() + getBbWidth() / 2.0 + 0.4;
        int ticks = (int) Math.round(s.param("seconds", 10.0) * 20.0);
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
                continue;
            }
            Vec3 rel = p.position().subtract(position());
            if (rel.x * rel.x + rel.z * rel.z <= r * r && Math.abs(rel.y) < 4.0) {
                EnemyCombat.strike(this, p, s.power(), null);
                LostService.inflict(p, ModEffects.LOST_SILENCE.get(), ticks, 1);
                hit++;
            }
        }
        for (int k = 0; k < 40; k++) {
            double a = Math.PI * 2.0 * k / 40.0;
            level.sendParticles(HUSH, getX() + Math.cos(a) * r * 0.8, getY() + 0.6, getZ() + Math.sin(a) * r * 0.8, 2, 0.3, 0.3, 0.3, 0.0);
        }
        return hit;
    }

    // ---------------------------------------------------------------- 毎 tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || !(level() instanceof ServerLevel level) || !isAlive()) {
            if (level().isClientSide() && isAlive() && random.nextInt(6) == 0) {
                level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.9, getZ(), 0.0, 0.02, 0.0);
            }
            return;
        }
        if (mendTimer >= 0) {
            if (tickStance() == STANCE_BROKEN) {
                breakMend(level);
            } else if (--mendTimer <= 0) {
                landMend();
            }
        }
        if (hushTimer >= 0 && --hushTimer <= 0) {
            landHush(level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(hushSkill().range() + 6.0)));
        }
        if (bellTimer >= 0 && --bellTimer <= 0) {
            landBell(level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(bellSkill().range() + 4.0)));
        }
    }

    private boolean woundedFriends(ServerLevel level) {
        for (AmemaruMob mob : level.getEntitiesOfClass(AmemaruMob.class, getBoundingBox().inflate(mendSkill().range()))) {
            if (mob != this && mob.isAlive() && mob.getEnemyHp() < mob.getEnemyMaxHp() * 0.7) {
                return true;
            }
        }
        return false;
    }

    private final class HushGoal extends Goal {
        HushGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return idle() && ready("hush") && !isBusy() && getTarget() instanceof ServerPlayer target
                    && target.distanceTo(SilentPriest.this) <= hushSkill().range() && hasLineOfSight(target);
        }

        @Override
        public void start() {
            if (!(level() instanceof ServerLevel level) || !(getTarget() instanceof ServerPlayer target)) {
                return;
            }
            List<ServerPlayer> order = new ArrayList<>();
            order.add(target);
            for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(hushSkill().range()))) {
                if (p != target && !p.isSpectator() && !p.isCreative()) {
                    order.add(p);
                }
            }
            startHush(order);
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }
    }

    private final class MendGoal extends Goal {
        MendGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return idle() && ready("mend") && !isBusy() && level() instanceof ServerLevel level && woundedFriends(level);
        }

        @Override
        public void start() {
            startMend();
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }
    }

    private final class BellGoal extends Goal {
        BellGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return high() && idle() && ready("bell") && !isBusy() && getTarget() instanceof ServerPlayer target
                    && target.distanceTo(SilentPriest.this) <= bellSkill().range() + getBbWidth() / 2.0;
        }

        @Override
        public void start() {
            startBell();
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }
    }

    /** 近づかれたら、少し離れる（後ろで祈る。壁際なら香炉で打つ）。 */
    private final class KeepAwayGoal extends Goal {
        private int repath;

        KeepAwayGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return idle() && !isBusy() && getTarget() instanceof ServerPlayer target && target.distanceTo(SilentPriest.this) < behavior("keep", 5.0);
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void tick() {
            if (!(getTarget() instanceof ServerPlayer target) || --repath > 0) {
                return;
            }
            repath = 10;
            Vec3 away = position().subtract(target.position());
            Vec3 flat = new Vec3(away.x, 0.0, away.z);
            if (flat.lengthSqr() < 1.0E-4) {
                return;
            }
            Vec3 to = position().add(flat.normalize().scale(6.0));
            getNavigation().moveTo(to.x, to.y, to.z, 1.1);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOOL_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BELL_RESONATE;
    }
}
