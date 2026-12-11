package jp.amemaru.lostconnection.enemy;

import jp.amemaru.lostconnection.enemy.ai.ChargeGoal;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.UUID;

/**
 * ツノモフ（1階「始まりの草原」の雑魚。Phase 0-A 9章）：角のある毛玉。ふだんはおとなしく草原を歩き回るが、
 * 叩かれると、近くのツノモフが群れで反撃してくる（{@code behavior.herd_radius}）。攻撃は、身を縮めてからの頭突き。
 *
 * <p>11月30日（追加指示書「中ボスに、ボスの核の答えを先に学ばせる技を1つ」【提案】）：定義に技があるものだけが使う（ふつうの
 * ツノモフは今のまま）。</p>
 * <ul>
 *   <li>{@code horn_stance}（群れの長）：角を低く構える「崩せる構え」（高い鈴の音・光る角・前に帯）。よろめき（盾撃・掌打など）か、
 *       最大HPの {@code break}%（そばにひとりなら {@code break_alone}%）を削ると崩れ、{@code stagger} 秒よろめく（受けるダメージ
 *       {@code weak} 倍）。崩さないと、前の帯へ突き上げ。1階のボスの「角の構え」を、ここで先に覚える</li>
 *   <li>{@code charge}（群れの長）：突進。壁や丘の立石にぶつかると {@code behavior.stagger_seconds} 秒よろめく。ボスの「立石」を
 *       ここで先に覚える</li>
 *   <li>救助のできごとの子（{@code behavior.rescue}）：叩かれず、だれも狙わない。右クリックした人についていく
 *       （{@link jp.amemaru.lostconnection.tower.RouteService}）</li>
 * </ul>
 */
public class Tsunomofu extends AmemaruMob implements RescueKid {
    /** よろめいている残り（tick。群れの長が立石にぶつかった・角の構えを崩された）。 */
    private int staggerTicks;
    /** 角の構えの向き。 */
    private float hornYaw;
    /** 角の構えの途中か。 */
    private boolean horning;
    /** 救助のできごとの子が、ついていく人。 */
    @Nullable
    private UUID leader;

    public Tsunomofu(EntityType<? extends Tsunomofu> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "tsunomofu";
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        // 11月30日：よろめき・角の構えの間は、その場で止まる（ほかの動きをしない）
        goalSelector.addGoal(1, new HoldGoal());
        goalSelector.addGoal(1, new FollowLeaderGoal());
        goalSelector.addGoal(2, new ChargeGoal(this, SoundEvents.GOAT_LONG_JUMP) {
            @Override
            public boolean canUse() {
                return hasSkill("charge") && staggerTicks <= 0 && !horning && super.canUse();
            }

            @Override
            public void tick() {
                // 丘の台地の縁：走っている先に地面がなければ、縁で止まる（崖から落ちない）
                if (dropAhead()) {
                    setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
                    stop();
                    return;
                }
                super.tick();
            }
        });
        goalSelector.addGoal(3, new EnemyMeleeGoal(this, "headbutt", "attack", TELEGRAPH_WINDUP, 1.25,
                SoundEvents.GOAT_RAM_IMPACT) {
            @Override
            public boolean canUse() {
                return staggerTicks <= 0 && !horning && !isKid() && super.canUse();
            }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6) {
            @Override
            public boolean canUse() {
                return leader == null && super.canUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    /** 叩かれたら、まわりのツノモフも同じ相手に向かう（群れで反撃）。 */
    @Override
    protected void onAggro(ServerPlayer player, boolean hurt) {
        if (!hurt) {
            return;
        }
        EnemyDef def = def();
        double radius = def == null ? 12.0 : def.behavior("herd_radius", 12.0);
        for (Tsunomofu other : level().getEntitiesOfClass(Tsunomofu.class, getBoundingBox().inflate(radius))) {
            if (other != this && other.isAlive() && other.getTarget() == null && !other.isKid()) {
                other.addThreat(player, 1.0);
                other.playAction("skill_alert");
            }
        }
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_alert", "skill_horn_stance", "skill_charge", "skill_stagger"};
    }

    // ---------------------------------------------------------------- 11月30日：群れの長の技

    private boolean hasSkill(String name) {
        EnemyDef def = def();
        return def != null && def.skills().containsKey(name);
    }

    @Nullable
    private EnemyDef.Skill hornSkill() {
        EnemyDef def = def();
        return def == null ? null : def.skills().get("horn_stance");
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        if (staggerTicks > 0) {
            staggerTicks--;
            getNavigation().stop();
            setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
            if (staggerTicks % 8 == 0) {
                level.sendParticles(ParticleTypes.CRIT, getX(), getY() + getBbHeight() + 0.3, getZ(), 4, 0.3, 0.1, 0.3, 0.02);
            }
        }
        if (horning) {
            tickHornStance(level);
        } else if (staggerTicks <= 0 && tickCount % 5 == 0) {
            tryHornStance(level);
        }
    }

    /** 角の構えを始められるか（相手が近く、技が使える）。 */
    private void tryHornStance(ServerLevel level) {
        EnemyDef.Skill skill = hornSkill();
        LivingEntity target = getTarget();
        if (skill == null || target == null || !target.isAlive() || isBusy() || isReturning() || !ready("horn_stance") || !onGround()) {
            return;
        }
        if (distanceTo(target) > skill.param("trigger_range", 5.0)) {
            return;
        }
        startHornStance(level, target.position());
    }

    /** 角の構えを始める（自動テスト・CIの写真からも呼ぶ）。 */
    public boolean startHornStance(ServerLevel level, Vec3 toward) {
        EnemyDef.Skill skill = hornSkill();
        if (skill == null || horning || staggerTicks > 0) {
            return false;
        }
        getNavigation().stop();
        faceTowards(toward);
        hornYaw = getYRot();
        int ticks = Math.max(1, skill.windupTicks());
        double percent = alone(level) ? skill.param("break_alone", 2.0) : skill.param("break", 4.0);
        beginStance(level, ticks, getEnemyMaxHp() * percent / 100.0);
        horning = true;
        setBusy(ticks + 10);
        playAction("skill_horn_stance");
        setTelegraph(TELEGRAPH_LINE, ticks, hornYaw, (float) skill.range());
        for (ServerPlayer player : nearby(level, 20.0)) {
            player.displayClientMessage(Component.translatable("message.amemaru.alpha.horn_stance").withStyle(ChatFormatting.GOLD), true);
        }
        return true;
    }

    private void tickHornStance(ServerLevel level) {
        EnemyDef.Skill skill = hornSkill();
        if (skill == null) {
            horning = false;
            endStance();
            return;
        }
        setYRot(hornYaw);
        setYBodyRot(hornYaw);
        setYHeadRot(hornYaw);
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        if (tickCount % 4 == 0) {
            // 光る角（構えの間）
            Vec3 forward = Vec3.directionFromRotation(0.0F, hornYaw).scale(getBbWidth() * 0.45);
            level.sendParticles(ParticleTypes.END_ROD, getX() + forward.x, getY() + getBbHeight() * 0.8, getZ() + forward.z, 2,
                    0.25, 0.1, 0.25, 0.01);
        }
        int result = tickStance();
        if (result == STANCE_HOLD) {
            return;
        }
        horning = false;
        clearTelegraph();
        startCooldown("horn_stance", skill.cooldownTicks());
        if (result == STANCE_BROKEN) {
            stagger(level, skill.param("stagger", 2.5));
            for (ServerPlayer player : nearby(level, 20.0)) {
                player.displayClientMessage(Component.translatable("message.amemaru.alpha.stance_broken")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            }
            return;
        }
        releaseHornStance(level, skill);
    }

    /** 崩されなかった：前の帯へ突き上げ。 */
    private void releaseHornStance(ServerLevel level, EnemyDef.Skill skill) {
        Vec3 dir = Vec3.directionFromRotation(0.0F, hornYaw).normalize();
        double half = skill.param("width", 2.5) / 2.0;
        for (ServerPlayer player : nearby(level, skill.range() + 3.0)) {
            Vec3 rel = player.position().subtract(position());
            double along = rel.x * dir.x + rel.z * dir.z;
            double side = Math.abs(rel.x * dir.z - rel.z * dir.x);
            if (along >= -0.5 && along <= skill.range() + 0.5 && side <= half + 0.4 && Math.abs(rel.y) < 3.0
                    && EnemyCombat.strike(this, player, skill.power(), null)) {
                player.push(dir.x * 0.4, skill.param("lift", 0.8), dir.z * 0.4);
                player.hurtMarked = true;
                onSkillHit("horn_stance", player);
            }
        }
        playAction("attack");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GOAT_RAM_IMPACT, SoundSource.HOSTILE, 1.6F, 0.6F);
        for (double d = 1.0; d <= skill.range(); d += 1.0) {
            level.sendParticles(ParticleTypes.CLOUD, getX() + dir.x * d, getY() + 0.2, getZ() + dir.z * d, 2, 0.4, 0.05, 0.4, 0.01);
        }
    }

    /** よろめく（{@code seconds} 秒。受けるダメージが増える）。 */
    private void stagger(ServerLevel level, double seconds) {
        staggerTicks = (int) Math.round(seconds * 20.0);
        setBusy(staggerTicks);
        clearTelegraph();
        playAction("skill_stagger");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GOAT_SCREAMING_HURT, SoundSource.HOSTILE, 1.2F, 0.7F);
        level.sendParticles(ParticleTypes.CRIT, getX(), getY() + getBbHeight(), getZ(), 12, 0.5, 0.3, 0.5, 0.05);
    }

    /** 突進が終わった：壁や丘の立石にぶつかったら、よろめく。 */
    @Override
    public int onChargeEnded(boolean hitWall) {
        EnemyDef def = def();
        if (!hitWall || def == null || !(level() instanceof ServerLevel level)) {
            return 0;
        }
        stagger(level, def.behavior("stagger_seconds", 3.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 1.4F, 0.6F);
        level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK,
                net.minecraft.world.level.block.Blocks.MOSSY_STONE_BRICKS.defaultBlockState()), getX(), getY() + 1.0, getZ(), 20,
                0.6, 0.4, 0.6, 0.05);
        for (ServerPlayer player : nearby(level, 20.0)) {
            player.displayClientMessage(Component.translatable("message.amemaru.alpha.stone_hit").withStyle(ChatFormatting.GOLD), true);
        }
        return staggerTicks;
    }

    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        EnemyDef.Skill skill = hornSkill();
        return super.damageTakenMultiplier(attacker) * (staggerTicks > 0 && skill != null ? skill.param("weak", 1.25) : 1.0);
    }

    /** そばに戦える人がひとりだけか（ひとりなら、角の構えは少ない量で崩れる）。 */
    private boolean alone(ServerLevel level) {
        return nearby(level, 16.0).size() <= 1;
    }

    /** 走っている先（1.5ブロック前）の足もとから3つ下まで、地面がないか（突進で崖から落ちないように）。 */
    private boolean dropAhead() {
        Vec3 motion = getDeltaMovement().multiply(1.0, 0.0, 1.0);
        if (motion.lengthSqr() < 0.3 * 0.3) {
            return false;
        }
        Vec3 ahead = position().add(motion.normalize().scale(getBbWidth() * 0.5 + 1.5));
        BlockPos feet = BlockPos.containing(ahead.x, getY() - 0.5, ahead.z);
        for (int dy = 0; dy < 3; dy++) {
            if (!level().getBlockState(feet.below(dy)).getCollisionShape(level(), feet.below(dy)).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private java.util.List<ServerPlayer> nearby(ServerLevel level, double range) {
        java.util.List<ServerPlayer> list = new java.util.ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && !player.isCreative() && player.distanceToSqr(this) <= range * range) {
                list.add(player);
            }
        }
        return list;
    }

    /** 自動テスト：よろめいているか・角の構えの途中か。 */
    public boolean staggered() {
        return staggerTicks > 0;
    }

    public boolean hornStancing() {
        return horning;
    }

    // ---------------------------------------------------------------- 11月30日：救助のできごとの子

    /** 救助のできごとの子か（定義の {@code behavior.rescue}）。 */
    @Override
    public boolean isKid() {
        EnemyDef def = def();
        return def != null && def.behavior("rescue", 0.0) > 0.0;
    }

    @Override
    @Nullable
    public UUID leader() {
        return leader;
    }

    @Override
    public void setLeader(@Nullable UUID player) {
        leader = player;
        if (player != null) {
            getNavigation().stop();
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isKid() && hand == InteractionHand.MAIN_HAND) {
            if (player instanceof ServerPlayer serverPlayer) {
                jp.amemaru.lostconnection.tower.RouteService.onKidInteract(serverPlayer, this);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        // 子は、だれも狙わない
        if (target != null && isKid()) {
            return;
        }
        super.setTarget(target);
    }

    @Override
    public boolean isInvulnerable() {
        // 子は、技の的にもならない（CombatTargets）
        return isKid() || super.isInvulnerable();
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return isKid() || super.isInvulnerableTo(source);
    }

    @Override
    public boolean isAttackable() {
        return !isKid() && super.isAttackable();
    }

    @Override
    protected boolean usesLeash() {
        return !isKid() && super.usesLeash();
    }

    /** 子：ついていく人のそば（2.5ブロック）まで歩く。 */
    private final class FollowLeaderGoal extends Goal {
        private int repath;

        FollowLeaderGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Nullable
        private Player leaderEntity() {
            return leader == null ? null : level().getPlayerByUUID(leader);
        }

        @Override
        public boolean canUse() {
            Player player = leaderEntity();
            return player != null && player.isAlive() && distanceToSqr(player) > 2.5 * 2.5;
        }

        @Override
        public boolean canContinueToUse() {
            Player player = leaderEntity();
            return player != null && player.isAlive() && distanceToSqr(player) > 2.0 * 2.0;
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            Player player = leaderEntity();
            if (player == null) {
                return;
            }
            getLookControl().setLookAt(player, 30.0F, 30.0F);
            if (--repath <= 0) {
                repath = 8;
                getNavigation().moveTo(player, distanceToSqr(player) > 10.0 * 10.0 ? 1.5 : 1.2);
            }
        }
    }

    /** よろめき・角の構えの間は、ほかの動きをしない。 */
    private final class HoldGoal extends Goal {
        HoldGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return staggerTicks > 0 || horning;
        }

        @Override
        public void tick() {
            getNavigation().stop();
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
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOOL_STEP, 0.3F, 1.2F);
    }

    @Override
    public float getVoicePitch() {
        // 大きな個体（群れの長）は低い声（11月22日）。小さな子は高い声（11月30日）
        float pitch = 1.4F + (random.nextFloat() - 0.5F) * 0.2F;
        return modelScale() < 1.0F ? pitch * 1.25F : pitch / Math.max(1.0F, modelScale() * 0.75F);
    }
}
