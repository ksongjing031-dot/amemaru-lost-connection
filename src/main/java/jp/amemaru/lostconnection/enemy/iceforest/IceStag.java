package jp.amemaru.lostconnection.enemy.iceforest;

import jp.amemaru.lostconnection.combat.PlayerColdService;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.KakekibaWolf;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * 氷角鹿（7階の雑魚。Phase 0-A 9章の7階）：氷の角を持つ鹿。近いと角で突き（bite）、少し離れると頭を下げて突進する（charge。
 * 1階の欠け牙の狼と同じ動き）。角に当たると凍える。名のある魔物「白角」は大きく、突進が速い【補完】。
 *
 * <p>11月30日（ゲーム体験改善の7階の中ボス【提案】）：技 {@code phantoms}（幻の群れ）があると、戦いの間ときどき、自分と同じ姿の幻を
 * {@code count} 頭呼び、本物は幻のひとつと入れかわる。幻（個体 {@code white_horn_phantom}）は、名前も大きさも同じだが、
 * にせもの（{@link #fakeCopy}。影がない・足音が澄んでいる・標の矢で光る・叩くと一撃で砕ける）。{@code seconds} 秒で消える。
 * ボスの写し身の見分けを先に学ぶ。</p>
 */
public class IceStag extends KakekibaWolf {
    /** 白角の幻の個体。 */
    public static final net.minecraft.resources.ResourceLocation PHANTOM = jp.amemaru.lostconnection.AmemaruMod.id("white_horn_phantom");
    private final java.util.List<java.util.UUID> phantoms = new java.util.ArrayList<>();
    private int phantomReady;
    private int phantomAge;
    private boolean engaged;

    public IceStag(EntityType<? extends IceStag> type, Level level) {
        super(type, level);
    }

    /** 白角の幻は、にせもの。 */
    @Override
    public boolean fakeCopy() {
        return PHANTOM.equals(variantId());
    }

    /** 幻は、倒しても経験値・落とし物・倒した数にならない（呼ばれるたびに倒せるので）。 */
    @Override
    protected void dropFromLootTable(DamageSource source, boolean causedByPlayer) {
        if (!fakeCopy()) {
            super.dropFromLootTable(source, causedByPlayer);
        }
    }

    /** 今いる幻の数（自動テストからも）。 */
    public int phantomCount() {
        return phantoms.size();
    }

    private void tickPhantoms(net.minecraft.server.level.ServerLevel level) {
        if (fakeCopy()) {
            EnemyDef def = def();
            if (++phantomAge > (int) Math.round((def == null ? 15.0 : def.behavior("seconds", 15.0)) * 20)) {
                shatter(level);
                discard();
            }
            return;
        }
        EnemyDef def = def();
        EnemyDef.Skill skill = def == null ? null : def.skills().get("phantoms");
        if (skill == null) {
            return;
        }
        phantoms.removeIf(id -> {
            net.minecraft.world.entity.Entity e = level.getEntity(id);
            return e == null || !e.isAlive();
        });
        if (getTarget() == null) {
            engaged = false;
            return;
        }
        if (!engaged) {
            // 戦いが始まった：はじめの幻は first 秒あと
            engaged = true;
            phantomReady = Math.max(phantomReady, tickCount + (int) Math.round(skill.param("first", 8.0) * 20));
        }
        if (!phantoms.isEmpty() || isBusy() || tickCount < phantomReady) {
            return;
        }
        callPhantoms(level, skill);
    }

    private void callPhantoms(net.minecraft.server.level.ServerLevel level, EnemyDef.Skill skill) {
        phantomReady = tickCount + skill.cooldownTicks();
        int count = (int) Math.round(skill.param("count", 2.0));
        double radius = skill.param("radius", 4.0);
        java.util.List<net.minecraft.world.phys.Vec3> spots = new java.util.ArrayList<>();
        double start = random.nextDouble() * Math.PI * 2.0;
        for (int i = 0; i < count; i++) {
            double a = start + Math.PI * 2.0 * i / count;
            spots.add(new net.minecraft.world.phys.Vec3(getX() + Math.cos(a) * radius, getY(), getZ() + Math.sin(a) * radius));
        }
        net.minecraft.world.entity.LivingEntity target = getTarget();
        for (net.minecraft.world.phys.Vec3 at : spots) {
            IceStag phantom = jp.amemaru.lostconnection.core.registry.ModEntities.ICE_STAG.get().create(level);
            if (phantom == null) {
                continue;
            }
            phantom.moveTo(at.x, at.y, at.z, getYRot(), 0.0F);
            phantom.setVariant(PHANTOM);
            phantom.setHome(net.minecraft.core.BlockPos.containing(position()));
            phantom.setTransient(true);
            level.addFreshEntity(phantom);
            if (target instanceof ServerPlayer player) {
                phantom.addThreat(player, 1.0);
            }
            phantoms.add(phantom.getUUID());
            level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + 1.0, at.z, 30, 0.6, 0.8, 0.6, 0.05);
        }
        // 本物は、幻のひとつと入れかわる（どれが本物か分からなくなる）
        if (!phantoms.isEmpty()) {
            net.minecraft.world.entity.Entity swap = level.getEntity(phantoms.get(random.nextInt(phantoms.size())));
            if (swap != null) {
                net.minecraft.world.phys.Vec3 mine = position();
                moveTo(swap.getX(), swap.getY(), swap.getZ(), getYRot(), getXRot());
                swap.moveTo(mine.x, mine.y, mine.z, swap.getYRot(), swap.getXRot());
            }
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.0, getZ(), 40, 1.2, 0.8, 1.2, 0.05);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GOAT_SCREAMING_RAM_IMPACT, net.minecraft.sounds.SoundSource.HOSTILE, 1.6F, 0.7F);
        for (ServerPlayer player : level.players()) {
            if (player.distanceTo(this) <= 32.0) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.amemaru.ice_stag.phantoms")
                        .withStyle(net.minecraft.ChatFormatting.AQUA), true);
            }
        }
    }

    private void shatter(net.minecraft.server.level.ServerLevel level) {
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 1.4F);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.0, getZ(), 24, 0.5, 0.6, 0.5, 0.05);
    }

    /** 自動テスト用：すぐに幻を呼ぶ。 */
    public void testCallPhantoms() {
        EnemyDef def = def();
        EnemyDef.Skill skill = def == null ? null : def.skills().get("phantoms");
        if (skill != null && level() instanceof net.minecraft.server.level.ServerLevel level) {
            callPhantoms(level, skill);
        }
    }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof net.minecraft.server.level.ServerLevel level) {
            if (fakeCopy()) {
                shatter(level);
            }
            for (java.util.UUID id : phantoms) {
                net.minecraft.world.entity.Entity e = level.getEntity(id);
                if (e != null) {
                    e.discard();
                }
            }
            phantoms.clear();
        }
        super.die(source);
    }

    @Override
    public String assetName() {
        return "ice_stag";
    }

    @Override
    public void onStruck(ServerPlayer player, double coefficient) {
        EnemyDef def = def();
        int stacks = def == null ? 1 : (int) Math.round(def.behavior("chill_stacks", 1.0));
        double seconds = def == null ? 4.0 : def.behavior("chill_seconds", 4.0);
        PlayerColdService.chill(player, stacks, (int) Math.round(seconds * 20));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && isAlive() && random.nextInt(5) == 0) {
            level().addParticle(ParticleTypes.SNOWFLAKE, getRandomX(0.6), getY() + getBbHeight() * 0.95, getRandomZ(0.6), 0.0, -0.02, 0.0);
        }
        if (level() instanceof net.minecraft.server.level.ServerLevel server && isAlive()) {
            tickPhantoms(server);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.GOAT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.GOAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GOAT_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.7F + (random.nextFloat() - 0.5F) * 0.1F;
    }
}
