package jp.amemaru.lostconnection.enemy.throne;

import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.combat.PlayerColdService;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import jp.amemaru.lostconnection.entity.GroundMarker;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.tower.throne.WarmthService;
import net.minecraft.ChatFormatting;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

/**
 * 忘却の侍従（10階の雑魚。Phase 0-A 9章の10階「忘却の侍従」）：女王に仕えつづける、白と銀のお仕着せの侍従の残響。手に、消えかけた銀の
 * 手燭。顔は白く抜けている【補完】。
 *
 * <ul>
 *   <li>手燭の一振り（{@code skills.lantern}。前の扇。凍える）</li>
 *   <li><b>忘却の礼</b>（{@code skills.bow}。うやうやしく礼をして「お忘れなさいませ」とささやく。前の扇）：当たった人はロスト状態
 *       「忘却」（{@code behavior.forget_seconds} 秒、スキル枠をひとつ忘れる）。仲間のそばでしゃがんで3秒の結び直しか、ヒーラーの
 *       ほどく技で思い出せる。女王の「忘却の刻印」の予習</li>
 *   <li>侍従長（名のある魔物。{@code skills.embrace} がある）：<b>凍てつく抱擁</b>。ひとりの足もとに印を出し、そこにいた人を氷像にする
 *       （{@code embrace.seconds} 秒で砕ける。温もりの灯で溶かす。女王の第2段階の予習）。ひとりで戦っているときは短く
 *       （{@code embrace.solo_seconds}）、砕けても受けるダメージが小さい</li>
 * </ul>
 */
public class ForgottenAttendant extends AmemaruMob {
    private int embraceTimer = -1;
    @Nullable
    private Vec3 embraceAt;

    public ForgottenAttendant(EntityType<? extends ForgottenAttendant> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "forgotten_attendant";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_bow", "skill_embrace"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new EmbraceGoal());
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "bow", "skill_bow", TELEGRAPH_CONE, 1.0, SoundEvents.ALLAY_ITEM_TAKEN) {
            @Override
            public boolean canUse() {
                return getTarget() != null && ready("bow") && distanceTo(getTarget()) < bowSkill().range() + 0.5 && super.canUse();
            }
        });
        goalSelector.addGoal(3, new EnemyMeleeGoal(this, "lantern", "attack", TELEGRAPH_CONE, 1.1, SoundEvents.CHAIN_HIT));
        goalSelector.addGoal(5, new net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal(this, 0.5));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private EnemyDef.Skill bowSkill() {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(0.8, 1.0, 9.0, 4.0, Map.of()) : def.skill("bow", 0.8, 1.0, 9.0, 4.0);
    }

    /** 侍従長か（凍てつく抱擁がある）。 */
    public boolean head() {
        EnemyDef def = def();
        return def != null && def.skills().containsKey("embrace");
    }

    @Nullable
    private EnemyDef.Skill embraceSkill() {
        EnemyDef def = def();
        return def == null ? null : def.skills().get("embrace");
    }

    @Override
    public void onSkillHit(String skill, ServerPlayer player) {
        super.onSkillHit(skill, player);
        EnemyDef def = def();
        if ("bow".equals(skill)) {
            int ticks = (int) Math.round((def == null ? 6.0 : def.behavior("forget_seconds", 6.0)) * 20.0);
            forget(player, ticks, getRandom().nextInt(LostService.SKILL_SLOTS));
        } else if ("lantern".equals(skill)) {
            PlayerColdService.chill(player, 1, 60);
        }
    }

    /**
     * 忘却：スキル枠をひとつ忘れさせる（{@code seed} から、スキルの入った枠を選ぶ。女王の忘却の刻印も使う）。
     */
    public static void forget(ServerPlayer player, int ticks, int seed) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        List<Integer> filled = new ArrayList<>();
        for (int slot = 0; slot < LostService.SKILL_SLOTS; slot++) {
            if (data != null && data.getLoadout(slot) != null) {
                filled.add(slot);
            }
        }
        int slot = filled.isEmpty() ? Math.floorMod(seed, LostService.SKILL_SLOTS) : filled.get(Math.floorMod(seed, filled.size()));
        LostService.inflictOblivion(player, slot, ticks);
    }

    // ---------------------------------------------------------------- 侍従長：凍てつく抱擁

    /** 管理者・自動テスト：凍てつく抱擁をすぐに始める（侍従長だけ）。始めたら true。 */
    public boolean startEmbrace(ServerPlayer target) {
        EnemyDef.Skill embrace = embraceSkill();
        if (embrace == null || !(level() instanceof ServerLevel level) || embraceTimer >= 0) {
            return false;
        }
        embraceAt = target.position();
        embraceTimer = Math.max(10, embrace.windupTicks());
        setBusy(embraceTimer + 10);
        getNavigation().stop();
        faceTowards(target.position());
        playAction("skill_embrace");
        GroundMarker.place(level, embraceAt, (float) embrace.param("radius", 1.8), embraceTimer, GroundMarker.KIND_DANGER);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.POWDER_SNOW_FALL, SoundSource.HOSTILE, 1.6F, 0.6F);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 1.2F, 0.5F);
        target.displayClientMessage(Component.translatable("message.amemaru.forgotten_attendant.embrace_warn").withStyle(ChatFormatting.AQUA),
                true);
        return true;
    }

    /** 凍てつく抱擁の印の時が来た：印の中の人（ひとり）を氷像にする。 */
    private void landEmbrace(ServerLevel level) {
        EnemyDef.Skill embrace = embraceSkill();
        Vec3 at = embraceAt;
        embraceAt = null;
        embraceTimer = -1;
        if (embrace == null || at == null) {
            return;
        }
        double radius = embrace.param("radius", 1.8) + 0.4;
        startCooldown("embrace", embrace.cooldownTicks());
        level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + 0.5, at.z, 50, radius * 0.5, 0.6, radius * 0.5, 0.05);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_PLACE, SoundSource.HOSTILE, 1.6F, 0.6F);
        for (ServerPlayer player : level.players()) {
            double dx = player.getX() - at.x;
            double dz = player.getZ() - at.z;
            if (dx * dx + dz * dz > radius * radius || Math.abs(player.getY() - at.y) > 3.0) {
                continue;
            }
            boolean alone = jp.amemaru.lostconnection.tower.SoloTest.on() || alone(level, player);
            double seconds = alone ? embrace.param("solo_seconds", 4.0) : embrace.param("seconds", 15.0);
            double shatter = alone ? embrace.param("solo_shatter", 0.15) : embrace.param("shatter", 0.45);
            if (WarmthService.encase(player, (int) Math.round(seconds * 20.0), false, shatter)) {
                level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.4, 0.8, 0.4, 0.02);
                if (!alone) {
                    player.displayClientMessage(Component.translatable("message.amemaru.forgotten_attendant.embrace_hint")
                            .withStyle(ChatFormatting.GOLD), false);
                }
                break;
            }
        }
    }

    /** ほかの人がそばにいない（32ブロック）。 */
    private static boolean alone(ServerLevel level, ServerPlayer player) {
        for (ServerPlayer other : level.players()) {
            if (other != player && other.isAlive() && !other.isSpectator() && other.distanceTo(player) < 32.0) {
                return false;
            }
        }
        return true;
    }

    /** 凍てつく抱擁の印が出ているか（自動テスト）。 */
    public boolean embracing() {
        return embraceTimer >= 0;
    }

    /** 自動テスト：印の時をすぐに来させる。 */
    public void testLandEmbrace() {
        if (level() instanceof ServerLevel level && embraceTimer >= 0) {
            landEmbrace(level);
        }
    }

    private final class EmbraceGoal extends Goal {
        EmbraceGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!head() || isBusy() || !ready("embrace") || isReturning() || !(getTarget() instanceof ServerPlayer target)) {
                return false;
            }
            EnemyDef.Skill embrace = embraceSkill();
            return embrace != null && distanceTo(target) <= embrace.range();
        }

        @Override
        public boolean canContinueToUse() {
            return embraceTimer >= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            if (getTarget() instanceof ServerPlayer target) {
                startEmbrace(target);
            }
        }

        @Override
        public void tick() {
            if (!(level() instanceof ServerLevel level) || embraceTimer < 0) {
                return;
            }
            getNavigation().stop();
            if (embraceAt != null) {
                faceTowards(embraceAt);
                if (embraceTimer % 4 == 0) {
                    level.sendParticles(ParticleTypes.SNOWFLAKE, embraceAt.x, embraceAt.y + 0.2, embraceAt.z, 4, 0.8, 0.05, 0.8, 0.01);
                }
            }
            if (--embraceTimer <= 0) {
                landEmbrace(level);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && isAlive() && random.nextInt(6) == 0) {
            // 消えかけた手燭の、白い炎
            level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getRandomX(0.4), getY() + getBbHeight() * 0.55, getRandomZ(0.4), 0.0, 0.01, 0.0);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level && head()) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.4F, 0.6F);
            for (ServerPlayer player : level.players()) {
                if (player.distanceTo(this) < 24.0) {
                    player.displayClientMessage(Component.translatable("message.amemaru.forgotten_attendant.head_last")
                            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), false);
                }
            }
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
        return 0.6F + (random.nextFloat() - 0.5F) * 0.1F;
    }
}
