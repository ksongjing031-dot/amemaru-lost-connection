package jp.amemaru.lostconnection.enemy.boss;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * 同期体の集合コーラスの、分かれた体（12月1日。14階のボスの第2段階「分裂」）【補完】。HPはボスとひとつ：受けたダメージはボスのHPから引き、
 * 体ごとの量をボスが数える（{@link Chorus#partDamaged}）。自分は倒れない（ボスが倒れるか、合わさると消える）。その場から動かず、
 * まわりの円（嘆きの輪 {@code skills.wail}）と前の扇（手の群れ {@code skills.hands}）を打つ。落とし物・図鑑はない。
 */
public class ChorusPart extends AmemaruMob {
    private static final DustParticleOptions SONG = new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.4F), 1.6F);
    @Nullable
    private UUID boss;
    private int index;
    private int wailTimer = -1;
    private int handsTimer = -1;
    private float lockedYaw;
    private int singTicks;

    public ChorusPart(EntityType<? extends ChorusPart> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "chorus";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_hands", "skill_wail", "skill_sing"};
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

    /** ボスと同じ形を使う：儀の輪は隠し、分かれた体の金の輪を見せる。 */
    @Override
    public java.util.Map<String, Boolean> boneToggles() {
        return java.util.Map.of("halo_rite", false, "halo_split", true);
    }

    /** ボスと結ぶ（{@code index}：体の番号。1〜）。 */
    public void bind(Chorus chorus, int index) {
        this.boss = chorus.getUUID();
        this.index = index;
    }

    public int index() {
        return index;
    }

    @Nullable
    public Chorus boss() {
        if (boss == null || !(level() instanceof ServerLevel level)) {
            return null;
        }
        return level.getEntity(boss) instanceof Chorus chorus && chorus.isAlive() ? chorus : null;
    }

    /** 歌の光（ボスが、この体が歌うと決めたとき）。 */
    void singFx(int ticks) {
        singTicks = ticks;
        playAction("skill_sing");
        setTelegraph(TELEGRAPH_CIRCLE, ticks, getYRot(), 4.0F);
    }

    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        Chorus chorus = boss();
        return chorus == null ? 1.0 : chorus.damageTakenMultiplier(attacker);
    }

    @Override
    public void onDamagedBy(@Nullable Entity attacker, double amount) {
        super.onDamagedBy(attacker, amount);
        Chorus chorus = boss();
        if (chorus != null) {
            chorus.partDamaged(this, attacker, amount);
        }
        // HPはボスとひとつ：自分は倒れない
        setEnemyHp(getEnemyMaxHp());
    }

    private EnemyDef.Skill skill(String name, double power, double windup, double cooldown, double range) {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(power, windup, cooldown, range, java.util.Map.of()) : def.skill(name, power, windup, cooldown, range);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        Chorus chorus = boss();
        if (chorus == null || !chorus.splitting()) {
            discard();
            return;
        }
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        if (singTicks > 0) {
            singTicks--;
            if (singTicks % 4 == 0) {
                level.sendParticles(SONG, getX(), getY() + getBbHeight() * 0.6, getZ(), 6, 0.6, 0.6, 0.6, 0.0);
            }
        }
        if (wailTimer >= 0) {
            if (--wailTimer <= 0) {
                landWail(level);
            }
            return;
        }
        if (handsTimer >= 0) {
            setYRot(lockedYaw);
            setYBodyRot(lockedYaw);
            if (--handsTimer <= 0) {
                landHands(level);
            }
            return;
        }
        if (isBusy() || tickCount % 5 != 0) {
            return;
        }
        ServerPlayer near = null;
        double best = Double.MAX_VALUE;
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(14.0))) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
                continue;
            }
            double d = p.distanceToSqr(this);
            if (d < best) {
                best = d;
                near = p;
            }
        }
        if (near == null) {
            return;
        }
        faceTowards(near.position());
        double distance = Math.sqrt(best) - getBbWidth() / 2.0;
        EnemyDef.Skill wail = skill("wail", 1.0, 1.4, 11.0, 7.0);
        EnemyDef.Skill hands = skill("hands", 1.0, 1.0, 4.2, 5.5);
        if (ready("wail") && distance <= wail.range() + 1.0) {
            wailTimer = Math.max(1, wail.windupTicks());
            setBusy(wailTimer + 8);
            playAction("skill_wail");
            setTelegraph(TELEGRAPH_CIRCLE, wailTimer, getYRot(), (float) (wail.range() + getBbWidth() / 2.0));
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ALLAY_HURT, SoundSource.HOSTILE, 1.6F, 0.5F);
        } else if (ready("hands") && distance <= hands.range()) {
            lockedYaw = getYRot();
            handsTimer = Math.max(1, hands.windupTicks());
            setBusy(handsTimer + 8);
            playAction("skill_hands");
            setTelegraph(TELEGRAPH_CONE, handsTimer, lockedYaw, (float) (hands.range() + getBbWidth() / 2.0), (float) hands.param("angle", 110.0));
        }
    }

    private void landWail(ServerLevel level) {
        wailTimer = -1;
        clearTelegraph();
        EnemyDef.Skill wail = skill("wail", 1.0, 1.4, 11.0, 7.0);
        startCooldown("wail", wail.cooldownTicks());
        double radius = wail.range() + getBbWidth() / 2.0 + 0.4;
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(radius))) {
            double dx = player.getX() - getX();
            double dz = player.getZ() - getZ();
            if (dx * dx + dz * dz <= radius * radius && Math.abs(player.getY() - getY()) < 3.0) {
                EnemyCombat.strike(this, player, wail.power(), null);
            }
        }
        level.sendParticles(SONG, getX(), getY() + 0.4, getZ(), 60, radius * 0.5, 0.2, radius * 0.5, 0.0);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.6F, 0.6F);
    }

    private void landHands(ServerLevel level) {
        handsTimer = -1;
        clearTelegraph();
        EnemyDef.Skill hands = skill("hands", 1.0, 1.0, 4.2, 5.5);
        startCooldown("hands", hands.cooldownTicks());
        double half = hands.param("angle", 110.0) / 2.0;
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(hands.range() + 1.0))) {
            if (player.distanceTo(this) - getBbWidth() / 2.0 <= hands.range() + 0.6 && inFront(player.position(), half)
                    && Math.abs(player.getY() - getY()) < 4.0) {
                EnemyCombat.strike(this, player, hands.power(), null);
            }
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 1.6F, 0.6F);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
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
        return 0.5F;
    }
}
