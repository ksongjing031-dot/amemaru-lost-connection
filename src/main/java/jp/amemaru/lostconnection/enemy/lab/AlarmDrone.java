package jp.amemaru.lostconnection.enemy.lab;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.CrystalBee;
import jp.amemaru.lostconnection.entity.CrystalNeedle;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 警報ドローン（14階の雑魚。Phase 0-A 9章の14階「警報ドローン（鳴ると敵が増える）」）：実験区画を見回る、赤い警報灯の小さな機械。
 * 四つの回る羽根と、下を照らす探照灯【補完】。
 *
 * <ul>
 *   <li>宙に浮いて、光の針を撃つ（技 {@code skills.needle}）</li>
 *   <li>見張り：前（{@code behavior.watch_angle} 度）で {@code behavior.watch_range} の中の人を、{@code behavior.spot_seconds} 秒見続けると
 *       警報を鳴らす（{@code skills.alarm} の秒に1度）。警報の区画（階の定義の {@code route.alarms}）の中なら、区画の出る所から敵が駆けつけ、
 *       区画の外なら、ドローンのそばに応援の隔離兵器（定義 {@code isolator_cast}）が {@code behavior.call_count} 体。鳴る前に落とせ
 *       （遠くから射る・物陰に入る・潜伏で見えない）</li>
 * </ul>
 */
public class AlarmDrone extends CrystalBee {
    /** 区画の外で鳴ったときに駆けつける応援の定義。 */
    public static final ResourceLocation CAST = AmemaruMod.id("isolator_cast");
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0.12F, 0.1F), 1.5F);
    private static final DustParticleOptions BEAM = new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.6F), 0.9F);
    private final Map<UUID, Integer> watched = new HashMap<>();
    private int alarms;

    public AlarmDrone(EntityType<? extends AlarmDrone> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "alarm_drone";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_needle", "skill_alarm"};
    }

    @Override
    public int projectileStyle() {
        return CrystalNeedle.STYLE_CRYSTAL;
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 見張り：前の扇の中で見えている人か。 */
    public boolean watches(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.isCreative()
                || jp.amemaru.lostconnection.job.StealthService.hidden(player)) {
            return false;
        }
        double range = behavior("watch_range", 14.0);
        return player.distanceTo(this) <= range && inFront(player.position(), behavior("watch_angle", 70.0) / 2.0) && hasLineOfSight(player);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        if (tickCount % 4 == 0) {
            // 探照灯（前の下を照らす）
            Vec3 look = Vec3.directionFromRotation(20.0F, getYRot());
            for (int i = 2; i <= 8; i += 3) {
                Vec3 p = position().add(look.scale(i));
                level.sendParticles(BEAM, p.x, p.y + 0.2, p.z, 1, 0.2, 0.1, 0.2, 0.0);
            }
        }
        if (tickCount % 5 != 0) {
            return;
        }
        int need = (int) Math.round(behavior("spot_seconds", 1.5) * 20.0);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(behavior("watch_range", 14.0)))) {
            if (!watches(p)) {
                watched.remove(p.getUUID());
                continue;
            }
            int seen = watched.merge(p.getUUID(), 5, Integer::sum);
            if (seen == 5) {
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.HOSTILE, 0.8F, 1.8F);
            }
            if (seen >= need && ready("alarm")) {
                watched.clear();
                ring(level, p);
                break;
            }
        }
        watched.keySet().removeIf(id -> level.getPlayerByUUID(id) == null);
    }

    /** 警報を鳴らす（自動テストからも）。駆けつけた数。 */
    public int ring(ServerLevel level, ServerPlayer spotted) {
        EnemyDef def = def();
        EnemyDef.Skill alarm = def == null ? null : def.skill("alarm", 0.0, 0.0, 30.0, 14.0);
        startCooldown("alarm", alarm == null ? 600 : alarm.cooldownTicks());
        alarms++;
        playAction("skill_alarm");
        level.sendParticles(RED, getX(), getY() + 0.5, getZ(), 30, 0.6, 0.6, 0.6, 0.0);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 0.6F, 1.6F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.2F, 1.8F);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(32.0))) {
            p.displayClientMessage(Component.translatable("message.amemaru.alarm_drone.alarm").withStyle(ChatFormatting.RED), true);
        }
        addThreat(spotted, 2.0);
        setTarget(spotted);
        int came = jp.amemaru.lostconnection.tower.RouteService.onSpotted(level, spotted, this);
        if (came > 0) {
            return came;
        }
        int count = (int) Math.round(behavior("call_count", 2.0));
        int made = 0;
        for (int i = 0; i < count; i++) {
            Isolator cast = ModEntities.ISOLATOR.get().create(level);
            if (cast == null) {
                continue;
            }
            double a = Math.PI * 2.0 * i / Math.max(1, count) + level.random.nextDouble();
            Vec3 at = new Vec3(getX() + Math.cos(a) * 3.0, ground(level, getX() + Math.cos(a) * 3.0, getZ() + Math.sin(a) * 3.0),
                    getZ() + Math.sin(a) * 3.0);
            cast.moveTo(at.x, at.y, at.z, getYRot(), 0.0F);
            if (!level.noCollision(cast)) {
                cast.moveTo(spotted.getX(), spotted.getY(), spotted.getZ() + 2.0, getYRot(), 0.0F);
            }
            cast.setVariant(CAST);
            cast.setHome(BlockPos.containing(cast.position()));
            cast.setTransient(true);
            level.addFreshEntity(cast);
            cast.addThreat(spotted, 1.0);
            level.sendParticles(ParticleTypes.POOF, cast.getX(), cast.getY() + 1.0, cast.getZ(), 12, 0.4, 0.6, 0.4, 0.02);
            made++;
        }
        return made;
    }

    /** 下の地面の高さ（見つからなければ、ドローンの高さから3下）。 */
    private double ground(ServerLevel level, double x, double z) {
        BlockPos at = BlockPos.containing(x, getY(), z);
        for (int k = 0; k < 10; k++) {
            if (!level.getBlockState(at.below()).isAir()) {
                return at.getY();
            }
            at = at.below();
        }
        return getY() - 3.0;
    }

    /** 鳴らした回数（自動テスト）。 */
    public int alarms() {
        return alarms;
    }

    /** 見張りで見続けている tick（自動テスト）。 */
    @Nullable
    public Integer watchedTicks(UUID player) {
        return watched.get(player);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BEE_LOOP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GLASS_BREAK;
    }

    @Override
    public float getVoicePitch() {
        return 1.6F + (random.nextFloat() - 0.5F) * 0.2F;
    }
}
