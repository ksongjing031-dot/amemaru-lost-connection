package jp.amemaru.lostconnection.enemy.sky;

import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.enemy.CrystalBee;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.HoverShootGoal;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.StoryTextS2C;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.sky.SkyService;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.EnumSet;
import java.util.List;

/**
 * 白の伝令（16階の雑魚。Phase 0-A 9章の16階「白の伝令（倒すとNULLの短い言葉が聞こえる）」）【補完】：NULLの白の眷属（0-A 5章）。
 * 白い八面体の胴に、白い羽根の輪。宙に浮き、白い羽根を飛ばす（{@code skills.needle}。{@link HoverShootGoal}）。ロストの魔物。
 *
 * <ul>
 *   <li>白の告知（{@code skills.announce}）：まわりの円の人を少し打ち、ロスト状態「静寂」（{@code silence_seconds} 秒。予兆の音が
 *       聞こえない）</li>
 *   <li>倒れると、そば（{@code voice_range}）の人に、NULLの短い言葉が聞こえる（{@link #voiceKey}。天門が開くまでは、古い記録の
 *       かけらのような言葉〈NULLの優しかった頃〉。開いたあとは、NULLが繰り返し語る言葉〈0-A 5章の4行〉。目的は言わない）</li>
 * </ul>
 */
public class WhiteHerald extends CrystalBee {
    /** 言葉の数（天門の前・あと）。 */
    public static final int LINES = 4;
    private int announceTimer = -1;

    public WhiteHerald(EntityType<? extends WhiteHerald> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "white_herald";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_needle", "skill_announce"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new AnnounceGoal());
        goalSelector.addGoal(2, new HoverShootGoal(this));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    private double behavior(String key, double fallback) {
        EnemyDef def = def();
        return def == null ? fallback : def.behavior(key, fallback);
    }

    private EnemyDef.Skill announceSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(0.6, 1.2, 14.0, 6.0, java.util.Map.of()) : def.skill("announce", 0.6, 1.2, 14.0, 6.0);
    }

    /** 白の告知を始める（自動テストからも）。 */
    public boolean startAnnounce() {
        if (!(level() instanceof ServerLevel level) || announceTimer >= 0) {
            return false;
        }
        EnemyDef.Skill s = announceSkill();
        announceTimer = Math.max(1, s.windupTicks());
        setBusy(announceTimer + 8);
        getNavigation().stop();
        playAction("skill_announce");
        setTelegraph(TELEGRAPH_CIRCLE, announceTimer, getYRot(), (float) (s.range() + getBbWidth() / 2.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.2F, 1.8F);
        return true;
    }

    /** 白の告知が届く。当たった人の数（自動テストからも）。 */
    public int landAnnounce(List<ServerPlayer> players) {
        announceTimer = -1;
        clearTelegraph();
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        EnemyDef.Skill s = announceSkill();
        startCooldown("announce", s.cooldownTicks());
        double r = s.range() + getBbWidth() / 2.0 + 0.4;
        int ticks = (int) Math.round(behavior("silence_seconds", 5.0) * 20.0);
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative() || p.distanceTo(this) > r + 1.5) {
                continue;
            }
            EnemyCombat.strike(this, p, s.power(), null);
            LostService.inflict(p, ModEffects.LOST_SILENCE.get(), ticks);
            hit++;
        }
        level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 0.6, getZ(), 80, r * 0.5, 0.6, r * 0.5, 0.02);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.8, getZ(), 16, r * 0.4, 0.3, r * 0.4, 0.04);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 1.6F, 0.5F);
        return hit;
    }

    private final class AnnounceGoal extends Goal {
        AnnounceGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return announceTimer < 0 && ready("announce") && !isBusy() && getTarget() instanceof ServerPlayer target
                    && target.distanceTo(WhiteHerald.this) <= announceSkill().range() + getBbWidth() / 2.0 + 1.0;
        }

        @Override
        public boolean canContinueToUse() {
            return announceTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            startAnnounce();
        }

        @Override
        public void tick() {
            getNavigation().stop();
            setDeltaMovement(getDeltaMovement().scale(0.4));
            if (announceTimer >= 0 && --announceTimer <= 0 && level() instanceof ServerLevel level) {
                landAnnounce(level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(announceSkill().range() + 3.0)));
            }
        }
    }

    // ---------------------------------------------------------------- 倒れると聞こえる言葉

    /** 聞こえる言葉の言語キー（天門が開いたか {@code gate} と、何番め {@code index}。0 から）。 */
    public static String voiceKey(boolean gate, int index) {
        return "message.amemaru.white_herald." + (gate ? "after." : "before.") + (Math.floorMod(index, LINES) + 1);
    }

    @Override
    public void die(DamageSource source) {
        boolean wasAlive = !isRemoved() && !dead;
        super.die(source);
        if (wasAlive && level() instanceof ServerLevel level) {
            boolean gate = StoryState.get(level.getServer()).has(SkyService.HEAVEN_GATE);
            String key = voiceKey(gate, random.nextInt(LINES));
            String speaker = Component.translatable(gate ? "message.amemaru.white_herald.null" : "message.amemaru.white_herald.unknown")
                    .getString();
            String text = Component.translatable(key).getString();
            double range = behavior("voice_range", 24.0);
            for (ServerPlayer p : level.players()) {
                if (p.distanceTo(this) <= range) {
                    ModNetwork.sendTo(p, new StoryTextS2C(StoryTextS2C.Kind.SUBTITLE, speaker, text, 90));
                }
            }
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.0F, 1.8F);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && isAlive() && random.nextInt(4) == 0) {
            level().addParticle(ParticleTypes.WHITE_ASH, getRandomX(0.7), getY() + getBbHeight() * random.nextDouble(), getRandomZ(0.7),
                    0.0, -0.01, 0.0);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_CLUSTER_BREAK;
    }

    @Override
    public float getVoicePitch() {
        return 1.4F;
    }
}
