package jp.amemaru.lostconnection.enemy.forest;

import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.Patroller;
import jp.amemaru.lostconnection.enemy.ai.EnemyMeleeGoal;
import jp.amemaru.lostconnection.enemy.ai.PatrolGoal;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 樹皮兵（2階の雑魚。Phase 0-A 9章「古代の植樹管理人形」）。苔むした樹皮の体の古い人形。決まった道を巡回する。
 *
 * <ul>
 *   <li>硬い（守りが高い）。腕の打ち下ろし（前）</li>
 *   <li>地面の叩きつけ：周りに円の予兆を出してから、まわりを打つ。当たると、根が足に絡んで2秒ほど遅くなる【補完】</li>
 * </ul>
 * <p>11月30日（ゲーム体験改善の2階。改善計画 Stage B-7「苔衣の樹皮兵長に光る節を1つ」【提案】）：定義に技 {@code knot} が
 * あるもの（苔衣の樹皮兵長）は、背中に光る節（{@link OldWardKnot}）を1つ持つ。節が残っている間は硬く（{@code knot.armor}）、
 * 節を砕くと {@code knot.stagger} 秒よろめいて受けるダメージが {@code knot.weak} 倍になる。節は {@code knot.regrow} 秒で
 * また生える。ボス（森番の古樹）の光る節を、ここで先に学ぶ。</p>
 */
public class Juhihei extends AmemaruMob implements Patroller, jp.amemaru.lostconnection.enemy.boss.KnotBearer {
    private final List<BlockPos> patrol = new ArrayList<>();
    /** 11月30日：背中の光る節（苔衣の樹皮兵長だけ）・生え直すまで（tick）・よろめいている残り（tick） */
    @Nullable
    private java.util.UUID knot;
    private int knotRegrow;
    private int staggerTicks;
    private boolean knotStarted;

    public Juhihei(EntityType<? extends Juhihei> type, Level level) {
        super(type, level);
    }

    @Override
    public String assetName() {
        return "juhihei";
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new EnemyMeleeGoal(this, "slam", "skill_slam", TELEGRAPH_CIRCLE, 0.9, SoundEvents.ROOTED_DIRT_BREAK));
        goalSelector.addGoal(2, new EnemyMeleeGoal(this, "strike", "attack", TELEGRAPH_CONE, 0.9, SoundEvents.WOOD_BREAK));
        goalSelector.addGoal(4, new PatrolGoal(this, this::route, 0.6));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.5));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_slam"};
    }

    // ---------------------------------------------------------------- 11月30日：背中の光る節（苔衣の樹皮兵長）

    @Nullable
    private EnemyDef.Skill knotSkill() {
        EnemyDef def = def();
        return def == null ? null : def.skills().get("knot");
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        EnemyDef.Skill skill = knotSkill();
        if (skill == null) {
            return;
        }
        jp.amemaru.lostconnection.enemy.boss.OldWardKnot current = knotEntity(level);
        if (current == null && !knotStarted) {
            knotStarted = true;
            growKnot(level, skill);
        } else if (current == null && knotRegrow > 0 && --knotRegrow == 0) {
            growKnot(level, skill);
        } else if (current != null) {
            Vec3 at = knotPosition(0);
            current.setPos(at.x, at.y, at.z);
        }
        if (staggerTicks > 0) {
            staggerTicks--;
            getNavigation().stop();
            setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
            if (staggerTicks % 8 == 0) {
                level.sendParticles(ParticleTypes.CRIT, getX(), getY() + getBbHeight() + 0.2, getZ(), 4, 0.3, 0.1, 0.3, 0.02);
            }
        }
    }

    @Nullable
    private jp.amemaru.lostconnection.enemy.boss.OldWardKnot knotEntity(ServerLevel level) {
        return knot != null && level.getEntity(knot) instanceof jp.amemaru.lostconnection.enemy.boss.OldWardKnot k && k.isAlive() ? k : null;
    }

    private void growKnot(ServerLevel level, EnemyDef.Skill skill) {
        jp.amemaru.lostconnection.enemy.boss.OldWardKnot k = jp.amemaru.lostconnection.core.registry.ModEntities.OLD_WARD_KNOT.get()
                .create(level);
        if (k == null) {
            return;
        }
        k.setOwner(this, 0);
        Vec3 at = knotPosition(0);
        k.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        k.setTransient(true);
        k.setHpMultiplier(hpMultiplier() * skill.param("hp_scale", 0.5));
        level.addFreshEntity(k);
        k.setEnemyHp(k.getEnemyMaxHp());
        knot = k.getUUID();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.0F, 0.8F);
    }

    /** 光る節は背中（肩の下あたり）。 */
    @Override
    public Vec3 knotPosition(int index) {
        Vec3 back = new Vec3(0.0, 0.0, -(getBbWidth() * 0.5 + 0.3)).yRot((float) Math.toRadians(-yBodyRot));
        return new Vec3(getX() + back.x, getY() + getBbHeight() * 0.5, getZ() + back.z);
    }

    @Override
    public void onKnotBroken(jp.amemaru.lostconnection.enemy.boss.OldWardKnot broken) {
        EnemyDef.Skill skill = knotSkill();
        if (skill == null || !(level() instanceof ServerLevel level)) {
            return;
        }
        knot = null;
        staggerTicks = (int) Math.round(skill.param("stagger", 4.0) * 20);
        knotRegrow = (int) Math.round(skill.param("regrow", 25.0) * 20);
        setBusy(staggerTicks);
        clearTelegraph();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WOOD_BREAK, SoundSource.HOSTILE, 1.6F, 0.5F);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + getBbHeight() * 0.6, getZ(), 20, 0.4, 0.4, 0.4, 0.06);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(20.0))) {
            player.displayClientMessage(Component.translatable("message.amemaru.captain.knot_broken", skill.param("weak", 1.3))
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
        }
    }

    /** 節が残っている間は硬い。 */
    @Override
    public double defense() {
        EnemyDef.Skill skill = knotSkill();
        if (skill != null && level() instanceof ServerLevel level && knotEntity(level) != null) {
            return super.defense() + skill.param("armor", 40.0);
        }
        return super.defense();
    }

    /** 節を砕かれてよろめいている間は、受けるダメージが増える。 */
    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        EnemyDef.Skill skill = knotSkill();
        return super.damageTakenMultiplier(attacker) * (staggerTicks > 0 && skill != null ? skill.param("weak", 1.3) : 1.0);
    }

    /** 自動テスト：よろめいているか・節があるか。 */
    public boolean staggered() {
        return staggerTicks > 0;
    }

    public boolean hasKnot() {
        return level() instanceof ServerLevel level && knotEntity(level) != null;
    }

    /** 巡回の道（なければ、生まれた場所のまわりの四角）。 */
    public List<BlockPos> route() {
        if (patrol.isEmpty()) {
            EnemyDef def = def();
            int half = (int) Math.round((def == null ? 8.0 : def.behavior("patrol_size", 8.0)) / 2.0);
            BlockPos home = home();
            patrol.add(home.offset(-half, 0, -half));
            patrol.add(home.offset(half, 0, -half));
            patrol.add(home.offset(half, 0, half));
            patrol.add(home.offset(-half, 0, half));
        }
        return patrol;
    }

    @Override
    public void setPatrol(List<BlockPos> points) {
        patrol.clear();
        patrol.addAll(points);
    }

    @Override
    public void onSkillHit(String skill, ServerPlayer player) {
        if ("slam".equals(skill)) {
            EnemyDef def = def();
            int ticks = (int) Math.round((def == null ? 2.0 : def.behavior("root_seconds", 2.0)) * 20);
            // 縫い止め（Phase 6 その2 の、動けなくなる状態。足もとに根の演出が出る）
            jp.amemaru.lostconnection.combat.AfflictionService.root(player, ticks, this);
            player.displayClientMessage(Component.translatable("message.amemaru.enemy.rooted").withStyle(ChatFormatting.DARK_GREEN), true);
            if (level() instanceof ServerLevel level) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()),
                        player.getX(), player.getY() + 0.2, player.getZ(), 16, 0.3, 0.1, 0.3, 0.1);
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WOOD_STEP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOOD_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOOD_BREAK;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOOD_STEP, 0.6F, 0.7F);
    }

    @Override
    public float getVoicePitch() {
        return 0.6F;
    }
}
