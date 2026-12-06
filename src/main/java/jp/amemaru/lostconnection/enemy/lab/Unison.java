package jp.amemaru.lostconnection.enemy.lab;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 同期体ユニゾン（14階の雑魚。Phase 0-A 9章の14階「同期体ユニゾン（3体がまったく同じ動きをし、ダメージも共有する）」）：実験で同期された
 * 被験者の残響。白い同期服に、頭の上の青い輪【補完】。
 *
 * <ul>
 *   <li>3体で1つの隊（湧く所の群れ。{@code behavior.squad} 体）。頭の体（いちばん小さな番号）が動き、ほかの体は隊の並びのまま、同じ向き・
 *       同じ技・同じ時に打つ（掌打 {@code skills.palm}。前の扇）</li>
 *   <li>ダメージの共有：どれかの体が受けたダメージは、ほかの体も同じだけ受ける（隊のHPは、いつも同じ）。まとめて打つ技（範囲の魔法）は、
 *       当たった体の数だけ効く</li>
 *   <li>同期体の二重唱デュエット（名のある魔物。{@code behavior.pair_spawn}）：相方の体を自分で出す（2体の隊）。均等に削らないと
 *       回復する（{@code behavior.even_window} 秒ごとに、体ごとの受けた量をくらべ、少ない体が {@code even_ratio} に届かなければ、その体が
 *       歌いはじめる（光の輪）。{@code sing_seconds} 秒のうちに {@code sing_break} だけ削れば止まる。止めなければ、隊のHPが
 *       {@code even_heal} 回復する）。ボスの「分裂」の答えを先に学ぶ中ボス</li>
 * </ul>
 */
public class Unison extends AmemaruMob {
    /** 隊の並び（頭の体からのずれ。右へ・前へ。頭の体の向きで回す）。 */
    private static final double[][] FORMATION = {{0.0, 0.0}, {-2.2, -1.4}, {2.2, -1.4}, {0.0, -2.8}};
    private static final DustParticleOptions SYNC = new DustParticleOptions(new Vector3f(0.45F, 0.8F, 1.0F), 1.0F);
    private static final DustParticleOptions SONG = new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.4F), 1.4F);

    @Nullable
    private List<UUID> squad;
    private int slot = -1;
    private boolean sharing;
    private boolean partnerSpawned;
    private int mirrorTimer = -1;
    private float mirrorYaw;
    // 均等に削る（二重唱。頭の体が数える）
    private final Map<UUID, Double> windowDamage = new HashMap<>();
    private int evenTimer;
    private int singTimer = -1;
    private double singTaken;
    private int sings;

    public Unison(EntityType<? extends Unison> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "unison";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_palm", "skill_sing"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "palm", "skill_palm", TELEGRAPH_CONE, 1.0, SoundEvents.PLAYER_ATTACK_STRONG) {
            @Override
            public boolean canUse() {
                return isHead() && super.canUse();
            }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.5) {
            @Override
            public boolean canUse() {
                return isHead() && super.canUse();
            }
        });
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    // ---------------------------------------------------------------- 隊

    /** 隊の体（生きているもの。自分も入る。番号の順）。 */
    public List<Unison> members() {
        List<Unison> out = new ArrayList<>();
        if (squad == null || !(level() instanceof ServerLevel level)) {
            out.add(this);
            return out;
        }
        for (UUID id : squad) {
            if (level.getEntity(id) instanceof Unison u && u.isAlive()) {
                out.add(u);
            }
        }
        if (!out.contains(this) && isAlive()) {
            out.add(this);
        }
        return out;
    }

    /** 頭の体か（生きている体のうち、いちばん小さな番号）。隊がまだなければ自分。 */
    public boolean isHead() {
        return head() == this;
    }

    @Nullable
    public Unison head() {
        if (squad == null || !(level() instanceof ServerLevel level)) {
            return this;
        }
        for (UUID id : squad) {
            if (level.getEntity(id) instanceof Unison u && u.isAlive()) {
                return u;
            }
        }
        return this;
    }

    /** 隊の数（自動テスト）。 */
    public int squadSize() {
        return squad == null ? 0 : squad.size();
    }

    public int slot() {
        return slot;
    }

    /** そばの、まだ隊のない同じ種類の体と、隊を組む（自動テストからも）。組んだ数。 */
    public int formSquad() {
        if (!(level() instanceof ServerLevel level) || squad != null) {
            return squad == null ? 0 : squad.size();
        }
        int pair = (int) Math.round(behavior("pair_spawn", 0.0));
        if (pair > 0 && !partnerSpawned) {
            partnerSpawned = true;
            for (int i = 0; i < pair; i++) {
                Unison partner = (Unison) getType().create(level);
                if (partner == null) {
                    continue;
                }
                double[] off = FORMATION[(i + 1) % FORMATION.length];
                Vec3 at = position().add(rotate(off[0], off[1], yBodyRot));
                partner.moveTo(at.x, getY(), at.z, getYRot(), 0.0F);
                if (!level.noCollision(partner)) {
                    partner.moveTo(getX(), getY(), getZ(), getYRot(), 0.0F);
                }
                partner.setVariant(variantId());
                partner.partnerSpawned = true;
                partner.setHome(BlockPos.containing(position()));
                partner.setTransient(true);
                level.addFreshEntity(partner);
            }
        }
        int size = (int) Math.max(1, Math.round(behavior("squad", 3.0)));
        List<Unison> near = new ArrayList<>(level.getEntitiesOfClass(Unison.class, getBoundingBox().inflate(8.0),
                u -> u.isAlive() && u.squad == null && java.util.Objects.equals(u.variantId(), variantId())));
        near.sort(Comparator.comparingDouble(u -> u.distanceToSqr(this)));
        List<Unison> chosen = new ArrayList<>(near.subList(0, Math.min(size, near.size())));
        if (!chosen.contains(this)) {
            chosen.add(0, this);
        }
        List<UUID> ids = new ArrayList<>();
        for (Unison u : chosen) {
            ids.add(u.getUUID());
        }
        ids.sort(Comparator.naturalOrder());
        List<UUID> fixed = List.copyOf(ids);
        for (Unison u : chosen) {
            u.squad = fixed;
            u.slot = fixed.indexOf(u.getUUID());
        }
        return fixed.size();
    }

    private static Vec3 rotate(double right, double forward, float yawDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        // 前は (-sin, cos)、右は (-cos, -sin)（マインクラフトの向き）
        double fx = -Math.sin(yaw);
        double fz = Math.cos(yaw);
        double rx = -Math.cos(yaw);
        double rz = -Math.sin(yaw);
        return new Vec3(rx * right + fx * forward, 0.0, rz * right + fz * forward);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        if (squad == null && tickCount > 3) {
            formSquad();
        }
        Unison head = head();
        if (head != null && head != this) {
            follow(level, head);
        } else if (behavior("even_window", 0.0) > 0.0) {
            tickEven(level);
        }
        if (mirrorTimer >= 0 && mirrorTimer-- == 0) {
            mirrorStrike(level);
        }
        if (singTimer >= 0) {
            tickSing(level);
        }
        if (tickCount % 8 == 0 && squad != null && squad.size() > 1) {
            level.sendParticles(SYNC, getX(), getY() + getBbHeight() + 0.3, getZ(), 2, 0.25, 0.05, 0.25, 0.0);
        }
    }

    /** ほかの体：頭の体の並びのまま、同じ向きで動く（まったく同じ動き）。 */
    private void follow(ServerLevel level, Unison head) {
        double[] off = FORMATION[Math.max(0, slot) % FORMATION.length];
        Vec3 want = head.position().add(rotate(off[0], off[1], head.yBodyRot));
        Vec3 d = want.subtract(position());
        double flat = Math.sqrt(d.x * d.x + d.z * d.z);
        getNavigation().stop();
        if (flat > 10.0) {
            Vec3 back = getPosition(0.0F);
            moveTo(want.x, head.getY(), want.z, head.getYRot(), 0.0F);
            if (!level.noCollision(this)) {
                moveTo(back.x, back.y, back.z, head.getYRot(), 0.0F);
            }
        } else if (flat > 0.15) {
            double speed = Math.min(0.32, flat * 0.4);
            setDeltaMovement(d.x / flat * speed, getDeltaMovement().y, d.z / flat * speed);
        } else {
            setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        }
        setYRot(head.getYRot());
        setYBodyRot(head.yBodyRot);
        setYHeadRot(head.getYHeadRot());
        if (head.getTarget() instanceof ServerPlayer target && getTarget() != target) {
            setTarget(target);
        }
    }

    // ---------------------------------------------------------------- 同じ技（頭の体の技を、ほかの体もくり返す）

    @Override
    public void setTelegraph(int kind, int ticks, float yaw, float size) {
        super.setTelegraph(kind, ticks, yaw, size);
        if (isHead() && kind == TELEGRAPH_CONE && level() instanceof ServerLevel) {
            for (Unison other : members()) {
                if (other != this) {
                    other.mirror(kind, ticks, yaw, size);
                }
            }
        }
    }

    private void mirror(int kind, int ticks, float yaw, float size) {
        super.setTelegraph(kind, ticks, yaw, size);
        mirrorTimer = Math.max(1, ticks);
        mirrorYaw = yaw;
        setBusy(ticks + 8);
        playAction("skill_palm");
    }

    /** 頭の体と同じ時に、自分の前を打つ。 */
    private void mirrorStrike(ServerLevel level) {
        clearTelegraph();
        EnemyDef def = def();
        if (def == null) {
            return;
        }
        setYRot(mirrorYaw);
        setYBodyRot(mirrorYaw);
        EnemyDef.Skill skill = def.skill("palm", 1.0, 0.8, 2.2, 2.6);
        double range = skill.range() + 0.6;
        double halfAngle = skill.param("angle", 100.0) / 2.0;
        AABB box = getBoundingBox().inflate(range, 1.5, range);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, box)) {
            Vec3 center = player.position();
            double dx = center.x - getX();
            double dz = center.z - getZ();
            double reach = Math.sqrt(dx * dx + dz * dz) - player.getBbWidth() / 2.0;
            if (reach > range || (halfAngle < 180.0 && !inFront(center, halfAngle))) {
                continue;
            }
            if (EnemyCombat.strike(this, player, skill.power(), null)) {
                onSkillHit("palm", player);
            }
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.HOSTILE, 1.0F, 1.1F);
    }

    // ---------------------------------------------------------------- ダメージの共有

    @Override
    public void onDamagedBy(@Nullable Entity attacker, double amount) {
        super.onDamagedBy(attacker, amount);
        if (sharing || amount <= 0.0 || !(level() instanceof ServerLevel)) {
            return;
        }
        Unison head = head();
        if (head != null) {
            head.windowDamage.merge(getUUID(), amount, Double::sum);
        }
        if (singTimer >= 0) {
            singTaken += amount;
        }
        for (Unison other : members()) {
            if (other != this) {
                other.takeShared(attacker, amount);
            }
        }
    }

    /**
     * ほかの体が受けたダメージを、同じだけ受ける（倒れれば、いっしょに倒れる。貢献と敵視も数える）。出たばかりで、まだ1度も動いていない
     * 体（二重唱の相方。定義の数値がまだ当たっていない）は受けない。
     */
    private void takeShared(@Nullable Entity attacker, double amount) {
        if (!isAlive() || tickCount < 1) {
            return;
        }
        sharing = true;
        try {
            setEnemyHp(Math.max(0.0, getEnemyHp() - amount));
            super.onDamagedBy(attacker, amount);
            if (singTimer >= 0) {
                singTaken += amount;
            }
            if (getEnemyHp() <= 0.0) {
                invulnerableTime = 0;
                hurt(damageSources().generic(), Float.MAX_VALUE);
            }
        } finally {
            sharing = false;
        }
    }

    // ---------------------------------------------------------------- 均等に削る（二重唱）

    private void tickEven(ServerLevel level) {
        int window = (int) Math.round(behavior("even_window", 6.0) * 20.0);
        if (window <= 0 || getTarget() == null || ++evenTimer < window) {
            return;
        }
        evenTimer = 0;
        List<Unison> list = members();
        if (list.size() < 2) {
            windowDamage.clear();
            return;
        }
        double total = 0.0;
        Unison least = null;
        double leastValue = Double.MAX_VALUE;
        for (Unison u : list) {
            double v = windowDamage.getOrDefault(u.getUUID(), 0.0);
            total += v;
            if (v < leastValue && u.singTimer < 0) {
                leastValue = v;
                least = u;
            }
        }
        windowDamage.clear();
        double avg = total / list.size();
        if (least == null || total < getEnemyMaxHp() * behavior("even_min", 0.015) || leastValue >= avg * behavior("even_ratio", 0.35)) {
            return;
        }
        least.startSing(level);
    }

    /** 歌いはじめる（光の輪。sing_seconds のうちに sing_break だけ削れば止まる）。自動テストからも。 */
    public void startSing(ServerLevel level) {
        singTimer = (int) Math.round(behavior("sing_seconds", 3.0) * 20.0);
        singTaken = 0.0;
        playAction("skill_sing");
        setTelegraph(TELEGRAPH_CIRCLE, singTimer, getYRot(), 3.0F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 1.6F, 1.2F);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(24.0))) {
            p.displayClientMessage(Component.translatable("message.amemaru.unison.sing").withStyle(ChatFormatting.GOLD), true);
        }
    }

    private void tickSing(ServerLevel level) {
        if (singTimer % 4 == 0) {
            level.sendParticles(SONG, getX(), getY() + getBbHeight() * 0.7, getZ(), 6, 0.6, 0.5, 0.6, 0.0);
        }
        if (singTaken >= getEnemyMaxHp() * behavior("sing_break", 0.02)) {
            singTimer = -1;
            clearTelegraph();
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.2F, 0.8F);
            level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1.0, getZ(), 20, 0.5, 0.6, 0.5, 0.1);
            return;
        }
        if (singTimer-- > 0) {
            return;
        }
        finishSing(level);
    }

    /** 歌い終えた：隊のHPが回復する（自動テストからも）。回復した量。 */
    public double finishSing(ServerLevel level) {
        singTimer = -1;
        clearTelegraph();
        sings++;
        double heal = getEnemyMaxHp() * behavior("even_heal", 0.06);
        for (Unison u : members()) {
            u.setEnemyHp(Math.min(u.getEnemyMaxHp(), u.getEnemyHp() + heal));
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, u.getX(), u.getY() + 1.2, u.getZ(), 10, 0.4, 0.6, 0.4, 0.0);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.4F, 1.5F);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(24.0))) {
            p.displayClientMessage(Component.translatable("message.amemaru.unison.healed").withStyle(ChatFormatting.RED), true);
        }
        return heal;
    }

    /** 歌っているか（自動テスト）。 */
    public boolean singing() {
        return singTimer >= 0;
    }

    /** 歌い終えた回数（自動テスト）。 */
    public int sings() {
        return sings;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(SYNC, getX(), getY() + 1.0, getZ(), 24, 0.4, 0.8, 0.4, 0.0);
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
        return 0.6F;
    }
}
