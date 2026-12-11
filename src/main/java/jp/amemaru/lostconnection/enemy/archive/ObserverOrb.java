package jp.amemaru.lostconnection.enemy.archive;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.CrystalBee;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.entity.CrystalNeedle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * 浮遊観測球（13階の雑魚。Phase 0-A 9章の13階「浮遊観測球」）：研究院の空を見張っていた観測の球。白い外殻のまん中に、青く光る
 * 大きなレンズ。まわりを細い環が回る【補完】。
 *
 * <ul>
 *   <li>宙に浮いて、レンズから光の針を撃つ（技 {@code skills.needle}）</li>
 *   <li>観測（{@code skills.scan}）：狙った人を、レンズの光で照らす（{@code behavior.mark_seconds} 秒、光って見える）。まわり
 *       （{@code behavior.ally_range}）の敵は、照らされた人を狙い、速くなる（{@code behavior.haste_seconds} 秒）。観測球から先に落とせ</li>
 * </ul>
 */
public class ObserverOrb extends CrystalBee {
    private static final DustParticleOptions BEAM = new DustParticleOptions(new Vector3f(0.45F, 0.85F, 1.0F), 1.0F);

    public ObserverOrb(EntityType<? extends ObserverOrb> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "observer_orb";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_needle", "skill_scan"};
    }

    @Override
    public int projectileStyle() {
        return CrystalNeedle.STYLE_CRYSTAL;
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 観測する（光で照らし、まわりの敵を速くする）。照らせたら true（自動テストからも）。 */
    public boolean scan(ServerPlayer target) {
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return false;
        }
        EnemyDef def = def();
        EnemyDef.Skill scan = def == null ? null : def.skill("scan", 0.0, 0.6, 12.0, 14.0);
        startCooldown("scan", scan == null ? 240 : scan.cooldownTicks());
        playAction("skill_scan");
        int mark = (int) Math.round(behavior("mark_seconds", 6.0) * 20.0);
        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, mark, 0, false, false, true));
        target.displayClientMessage(Component.translatable("message.amemaru.observer_orb.scanned").withStyle(ChatFormatting.AQUA), true);
        Vec3 from = position().add(0.0, getBbHeight() * 0.5, 0.0);
        Vec3 to = target.position().add(0.0, 1.0, 0.0);
        Vec3 step = to.subtract(from);
        int n = (int) Math.max(4, step.length() * 3.0);
        for (int i = 0; i <= n; i++) {
            Vec3 p = from.add(step.scale(i / (double) n));
            level.sendParticles(BEAM, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.0F, 1.8F);
        double range = behavior("ally_range", 12.0);
        int haste = (int) Math.round(behavior("haste_seconds", 6.0) * 20.0);
        for (AmemaruMob ally : level.getEntitiesOfClass(AmemaruMob.class, getBoundingBox().inflate(range))) {
            if (ally == this || !ally.isAlive()) {
                continue;
            }
            ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, haste, 1, false, true, true));
            ally.addThreat(target, 2.0);
        }
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || !isAlive() || tickCount % 10 != 0) {
            return;
        }
        if (getTarget() instanceof ServerPlayer target && ready("scan") && hasLineOfSight(target)
                && target.distanceTo(this) <= behavior("scan_range", 14.0)) {
            scan(target);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BEACON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GLASS_BREAK;
    }

    @Override
    public float getVoicePitch() {
        return 1.4F + (random.nextFloat() - 0.5F) * 0.2F;
    }
}
