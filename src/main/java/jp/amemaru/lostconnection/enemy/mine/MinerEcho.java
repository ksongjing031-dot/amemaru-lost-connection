package jp.amemaru.lostconnection.enemy.mine;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 坑夫の残響（11階の雑魚。Phase 0-A 9章の11階「坑夫の残響（手を止めずに掘る亡霊。近づくと『ここで、なにを掘ってたんだっけ』）」）：
 * 煤けた作業着の坑夫の残響。顔は白く抜け、胸の名札は読めない。腰に、消えかけた青白い灯をさげている【補完】。
 *
 * <ul>
 *   <li>だれも近づかない間は、白く抜けた壁に向かって、手を止めずにつるはしを振りつづける（襲ってこない）</li>
 *   <li>近づくと（{@code behavior.notice}）、手を止めて振り返り「ここで、なにを掘ってたんだっけ」とつぶやく。それから少しして
 *       （{@code behavior.turn_seconds}）、近くの人へつるはしを向ける（{@code skills.pick}。前の扇）</li>
 *   <li>打たれると、すぐに向き直る</li>
 * </ul>
 */
public class MinerEcho extends AmemaruMob {
    /** つぶやいた相手と、そのときのゲームの時（同じ人には、しばらくくり返さない）。 */
    private final Map<UUID, Long> asked = new HashMap<>();
    private int turnTimer = -1;
    @Nullable
    private UUID turnTo;

    public MinerEcho(EntityType<? extends MinerEcho> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "miner_echo";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_ask"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new EnemyMeleeGoal(this, "pick", "attack", TELEGRAPH_CONE, 0.9, SoundEvents.STONE_HIT));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    /** 掘っている（だれも狙っていない）か。 */
    public boolean digging() {
        return getTarget() == null && turnTimer < 0;
    }

    /** 近づいた人に、つぶやく（自動テストからも）。つぶやいたら true。 */
    public boolean ask(ServerPlayer player) {
        if (!(level() instanceof ServerLevel level)) {
            return false;
        }
        long now = level.getGameTime();
        Long last = asked.get(player.getUUID());
        if (last != null && now - last < behavior("repeat_seconds", 60.0) * 20) {
            return false;
        }
        asked.put(player.getUUID(), now);
        getNavigation().stop();
        faceTowards(player.position());
        playAction("skill_ask");
        for (ServerPlayer near : level.players()) {
            if (near.distanceTo(this) < 12.0) {
                near.displayClientMessage(Component.translatable("message.amemaru.miner_echo.ask")
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), false);
            }
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 1.2F, 0.7F);
        if (getTarget() == null && turnTimer < 0) {
            turnTimer = (int) Math.round(behavior("turn_seconds", 1.6) * 20.0);
            turnTo = player.getUUID();
        }
        return true;
    }

    /** 振り返るまでの残り（自動テスト）。 */
    public int turnTimer() {
        return turnTimer;
    }

    @Override
    protected ServerPlayer findAggroTarget(ServerLevel level) {
        // ふだんは襲ってこない（近づいた人につぶやいてから、向き直る）
        return null;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target);
        if (target != null) {
            turnTimer = -1;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            if (level().isClientSide() && isAlive() && random.nextInt(8) == 0) {
                level().addParticle(ParticleTypes.SOUL, getRandomX(0.4), getY() + getBbHeight() * 0.5, getRandomZ(0.4), 0.0, 0.02, 0.0);
            }
            return;
        }
        if (turnTimer >= 0) {
            getNavigation().stop();
            if (--turnTimer <= 0) {
                turnTimer = -1;
                ServerPlayer target = turnTo == null ? null : level.getServer().getPlayerList().getPlayer(turnTo);
                if (target == null) {
                    for (ServerPlayer p : level.players()) {
                        if (p.getUUID().equals(turnTo)) {
                            target = p;
                        }
                    }
                }
                turnTo = null;
                if (target != null && target.isAlive() && !target.isSpectator() && target.distanceTo(this) < behavior("notice", 5.0) * 2.5) {
                    // 狙いは敵視の表で決まるので、表にも入れる（入れないと、次の見直しで外れる）
                    addThreat(target, 1.0);
                    setTarget(target);
                }
            }
            return;
        }
        if (getTarget() == null) {
            // 手を止めずに掘る
            if (tickCount % 30 == 0) {
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.STONE_HIT, SoundSource.HOSTILE, 0.6F, 0.6F);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CALCITE.defaultBlockState()), getX(), getY() + 1.0,
                        getZ(), 4, 0.3, 0.3, 0.3, 0.05);
            }
            if (tickCount % 5 == 0) {
                double notice = behavior("notice", 5.0);
                for (ServerPlayer player : level.players()) {
                    if (player.isAlive() && !player.isSpectator() && !player.isCreative() && player.distanceTo(this) <= notice) {
                        ask(player);
                        break;
                    }
                }
            }
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1.0, getZ(), 12, 0.3, 0.6, 0.3, 0.02);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SOUL_ESCAPE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VEX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VEX_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.55F + (random.nextFloat() - 0.5F) * 0.1F;
    }
}
