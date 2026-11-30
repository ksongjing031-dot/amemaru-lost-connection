package jp.amemaru.lostconnection.tower.forge;

import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.core.registry.ModItems;
import jp.amemaru.lostconnection.enemy.boss.Forgeheart;
import jp.amemaru.lostconnection.enemy.forge.MoltenSlime;
import jp.amemaru.lostconnection.enemy.forge.SparkSprite;
import jp.amemaru.lostconnection.tower.mine.HeatService;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 投げた冷却材の瓶（12月1日。12階「溶岩の工房」）【補完】。当たると割れて、まわり {@link #RADIUS} に冷たい霧が広がる。
 *
 * <ul>
 *   <li>まわりの人の熱が {@link #COOL} 冷める（仲間に浴びせて冷やし合う）</li>
 *   <li>炉心の巨人の燃える鎧に当たると、いちばん近い鎧が冷える（{@link Forgeheart#onCoolant}）</li>
 *   <li>溶鉄スライムは固まり、火花の精は消える</li>
 * </ul>
 */
public class CoolantFlask extends ThrowableItemProjectile {
    public static final double RADIUS = 2.8;
    public static final double COOL = 35.0;

    public CoolantFlask(EntityType<? extends CoolantFlask> type, Level level) {
        super(type, level);
    }

    public CoolantFlask(Level level, LivingEntity owner) {
        super(ModEntities.COOLANT_FLASK.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.COOLANT_FLASK.get();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 at = result.getLocation();
        ServerPlayer thrower = getOwner() instanceof ServerPlayer p ? p : null;
        splash(level, at, thrower, result instanceof EntityHitResult hit ? hit.getEntity() : null);
        discard();
    }

    /** 割れて、まわりを冷やす（自動テストからも）。 */
    public static void splash(ServerLevel level, Vec3 at, ServerPlayer thrower, Entity direct) {
        level.playSound(null, at.x, at.y, at.z, SoundEvents.SPLASH_POTION_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.8F, 1.2F);
        level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.3, at.z, 24, RADIUS * 0.4, 0.4, RADIUS * 0.4, 0.02);
        level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + 0.5, at.z, 30, RADIUS * 0.5, 0.5, RADIUS * 0.5, 0.05);
        AABB box = new AABB(at, at).inflate(RADIUS + 3.0);
        for (Entity e : level.getEntities((Entity) null, box, Entity::isAlive)) {
            if (e instanceof Forgeheart boss) {
                boss.onCoolant(at, thrower, direct == boss);
                continue;
            }
            if (e.position().distanceTo(at) > RADIUS + e.getBbWidth() / 2.0) {
                continue;
            }
            if (e instanceof ServerPlayer player && !player.isSpectator()) {
                HeatService.addHeat(player, -COOL);
            } else if (e instanceof MoltenSlime slime) {
                slime.harden();
            } else if (e instanceof SparkSprite sprite && thrower != null) {
                sprite.quench(thrower);
            }
        }
    }
}
