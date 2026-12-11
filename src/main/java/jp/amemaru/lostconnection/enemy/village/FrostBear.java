package jp.amemaru.lostconnection.enemy.village;

import jp.amemaru.lostconnection.combat.PlayerColdService;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.temple.BrokenBeast;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 霜の欠け熊（6階の大型の雑魚。Phase 0-A 9章の6階「霜の欠け熊（大型）」）：霜の毛並みの大きな熊。体のところどころが白く欠けて
 * いる（ロスト）。爪の薙ぎ払い（扇）と突進、仲間を奮い立たせる咆哮（4階の欠けた聖獣と同じ動き）。爪に当たると強く凍える
 * （behavior.chill_stacks 段）【補完】。名のある魔物「霜の欠け熊の主」（variant frost_bear_elder）は、もっと大きく、咆哮が2回。
 *
 * <p>11月30日（ゲーム体験改善の6階の中ボス【提案】）：技 {@code glare}（にらみ）があると、狙う相手の方へ扇の予兆を出し、
 * 終わりに扇の中で見られた人をすくませる（{@code freeze_seconds} 秒凍りつく）。手前で見られた人の陰にいる仲間は無事で、
 * いちばん手前の人を、しばらく狙う（{@link GazeRule}。ボスの疑いの眼差しの「あえて見られて引き付ける」を先に学ぶ）。</p>
 */
public class FrostBear extends BrokenBeast {
    public FrostBear(EntityType<? extends FrostBear> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "frost_bear";
    }

    @Override
    public void onStruck(ServerPlayer player, double coefficient) {
        EnemyDef def = def();
        int stacks = def == null ? 2 : (int) Math.round(def.behavior("chill_stacks", 2.0));
        double seconds = def == null ? 5.0 : def.behavior("chill_seconds", 5.0);
        PlayerColdService.chill(player, stacks, (int) Math.round(seconds * 20));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && isAlive() && random.nextInt(4) == 0) {
            level().addParticle(ParticleTypes.SNOWFLAKE, getRandomX(0.8), getY() + getBbHeight() * 0.8, getRandomZ(0.8), 0.0, -0.02, 0.0);
        }
        if (level() instanceof net.minecraft.server.level.ServerLevel server && isAlive()) {
            tickGlare(server);
        }
    }

    // ---------------------------------------------------------------- 11月30日：にらみ（6階の中ボス）

    private int glareLeft = -1;
    private int glareReady = 120;
    private float glareYaw;

    @javax.annotation.Nullable
    private EnemyDef.Skill glare() {
        EnemyDef def = def();
        return def == null ? null : def.skills().get("glare");
    }

    /** にらみの予兆の最中か。 */
    public boolean glaring() {
        return glareLeft >= 0;
    }

    private void tickGlare(net.minecraft.server.level.ServerLevel level) {
        EnemyDef.Skill skill = glare();
        if (skill == null) {
            return;
        }
        if (glareLeft >= 0) {
            getNavigation().stop();
            setYRot(glareYaw);
            setYBodyRot(glareYaw);
            setYHeadRot(glareYaw);
            if (--glareLeft <= 0) {
                glareLeft = -1;
                releaseGlare(level, skill);
            }
            return;
        }
        net.minecraft.world.entity.LivingEntity target = getTarget();
        if (target == null || isBusy() || isReturning() || tickCount < glareReady || distanceTo(target) > skill.range()) {
            return;
        }
        startGlare(level, skill, target.position());
    }

    private void startGlare(net.minecraft.server.level.ServerLevel level, EnemyDef.Skill skill, net.minecraft.world.phys.Vec3 at) {
        glareLeft = Math.max(10, skill.windupTicks());
        glareReady = tickCount + glareLeft + skill.cooldownTicks();
        glareYaw = (float) Math.toDegrees(Math.atan2(-(at.x - getX()), at.z - getZ()));
        setBusy(glareLeft + 10);
        setTelegraph(TELEGRAPH_CONE, glareLeft, glareYaw, (float) skill.range(), (float) skill.param("angle", 70.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.POLAR_BEAR_WARNING, net.minecraft.sounds.SoundSource.HOSTILE, 2.0F, 0.6F);
        for (ServerPlayer player : level.players()) {
            if (player.distanceTo(this) <= skill.range() + 12.0) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.amemaru.frost_bear.glare")
                        .withStyle(net.minecraft.ChatFormatting.GOLD), true);
            }
        }
    }

    private void releaseGlare(net.minecraft.server.level.ServerLevel level, EnemyDef.Skill skill) {
        double half = skill.param("angle", 70.0) / 2.0;
        int freeze = (int) Math.round(skill.param("freeze_seconds", 1.5) * 20);
        net.minecraft.world.phys.Vec3 eye = getEyePosition();
        java.util.List<ServerPlayer> seen = new java.util.ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator() || player.isCreative() || player.distanceTo(this) > skill.range() + 0.6
                    || !inFront(player.position(), half) || jp.amemaru.lostconnection.enemy.boss.Ordo.hidden(level, eye, player)) {
                continue;
            }
            seen.add(player);
        }
        java.util.List<ServerPlayer> exposed = GazeRule.exposed(eye, seen, p -> p.position().add(0.0, 0.9, 0.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.POLAR_BEAR_WARNING, net.minecraft.sounds.SoundSource.HOSTILE, 2.4F, 0.5F);
        for (ServerPlayer player : seen) {
            if (!exposed.contains(player)) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.amemaru.frost_bear.glare_shielded")
                        .withStyle(net.minecraft.ChatFormatting.GREEN), true);
                continue;
            }
            jp.amemaru.lostconnection.enemy.EnemyCombat.strike(this, player, skill.power(), null);
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(jp.amemaru.lostconnection.core.registry.ModEffects.FROZEN.get(),
                    freeze, 0, false, true, true));
            level.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.4, 0.8, 0.4, 0.05);
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.amemaru.frost_bear.glared")
                    .withStyle(net.minecraft.ChatFormatting.RED), true);
        }
        if (!exposed.isEmpty()) {
            // いちばん手前で見られた人を、しばらく狙う
            addThreat(exposed.get(0), skill.param("draw_threat", 300.0));
        }
    }

    /** 自動テスト用：すぐに、その場所の方へにらみを始める。 */
    public void testStartGlare(net.minecraft.world.phys.Vec3 at) {
        EnemyDef.Skill skill = glare();
        if (skill != null && level() instanceof net.minecraft.server.level.ServerLevel level) {
            startGlare(level, skill, at);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.POLAR_BEAR_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.POLAR_BEAR_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.POLAR_BEAR_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.POLAR_BEAR_STEP, 0.6F, 0.8F);
    }

    @Override
    public float getVoicePitch() {
        return 0.6F + (random.nextFloat() - 0.5F) * 0.1F;
    }
}
