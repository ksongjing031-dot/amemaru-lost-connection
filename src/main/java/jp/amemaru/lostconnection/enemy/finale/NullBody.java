package jp.amemaru.lostconnection.enemy.finale;

import jp.amemaru.lostconnection.combat.CutService;
import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.boss.AmemaruBoss;
import jp.amemaru.lostconnection.enemy.throne.BuffEater;
import jp.amemaru.lostconnection.entity.GroundMarker;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.StoryTextS2C;
import jp.amemaru.lostconnection.tower.finale.FinaleService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * NULL（12月7日。20階「世界の中枢」の最終決戦の段階2「白の侵攻」から。Phase 0-A 17章・5章の NULL の姿）【補完】。
 *
 * <p>姿（0-A 5章）：白い長衣の人型。目鼻のない白い面に、細い一本の線。背に、壊れたリンク・コアの環の欠片の光輪。袖と裾の先は、切れた糸。
 * 声は、です・ます（「！」を使わない）。コアの間の∅の紋の上に浮かび、歩かない。</p>
 *
 * <ul>
 *   <li>HPは、決戦の共有HP（{@link FinaleService}。四つの環で削った残り）そのもの。削ったぶんは共有HPから減る。段階2「白の侵攻」では、
 *       共有HPの {@code invasion_floor}（20%）より下には削れない（それより先は、段階4・5）</li>
 *   <li>白い指（{@code finger}。前の扇）・断ちの白線（{@code line}。いちばん遠い人へ長い線）・零の輪（{@code rings}：何人かの足もとに
 *       灰の輪。ふたり以上で受ければ分けて受け、強化をひとつ失うだけ。ひとりなら強化をすべて失い「届かぬ手」）</li>
 *   <li>全断絶（{@code all_sever}。0-A 17章「本隊は『全断絶』〈15階と同じく、近くの誰とでも結び直す〉を耐える」）：コアの間にいる人みなの
 *       つながりが切れる（{@link CutService#cutAny}）。近くのだれとでも結び直すと、2人組の絆（{@link FinaleService} が渡す）</li>
 *   <li>零化の波（{@code zero_wave}。0-A 17章「NULLが『零化の波』で大結晶とサーバーのコネクション量を削りにくる」）：白い波がコアの間に
 *       広がり、強化をひとつ消して打つ（だれかとつながっている人〈絆か、まわり4ブロックに切られていない仲間〉は半分）。波は大結晶へ
 *       届き、大結晶と決戦のコネクション量を削る（教会の祈りが防ぐ。{@link FinaleService#zeroWave}）</li>
 *   <li>零化の障壁（{@code barrier}。0-A 13章「決戦の加護で、NULLの『零化の障壁』が短くなる」）：しばらく何も通らない白い膜。
 *       長さは決戦の加護で短くなる（{@link FinaleService#barrierShorten}）</li>
 * </ul>
 */
public class NullBody extends AmemaruBoss {
    public static final List<String> SKILLS = List.of("finger", "line", "rings", "all_sever", "zero_wave", "barrier");
    private static final EntityDataAccessor<Byte> DATA_FLAGS = SynchedEntityData.defineId(NullBody.class, EntityDataSerializers.BYTE);
    /** 零化の障壁を張っている。 */
    public static final int FLAG_BARRIER = 1;
    /** 戦いが止まっている（問いかけの間。段階3から）。 */
    public static final int FLAG_QUIET = 2;
    /** 核が見えている（段階4の終わりから。その19の2の2）。 */
    public static final int FLAG_CORE = 4;
    /** 浮かぶ高さ（∅の紋の上）。 */
    public static final double HOVER = 3.0;

    private enum Action { NONE, FINGER, LINE, RINGS, ALL_SEVER, ZERO_WAVE, RECOVER }

    private Action action = Action.NONE;
    private int timer;
    private float lockedYaw;
    @Nullable
    private Vec3 lineDir;
    private final List<Vec3> marks = new ArrayList<>();
    private int barrierLeft;
    private final Set<String> spoken = new HashSet<>();
    @Nullable
    private List<ServerPlayer> testTargets;
    private double lastPool = -1.0;
    /** 決戦（{@link FinaleService}）が出した NULL か。決戦が止まったあとに残っていれば、自分で消える。 */
    private boolean finale;

    public NullBody(EntityType<? extends NullBody> type, Level level) {
        super(type, level, BossEvent.BossBarColor.WHITE);
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_FLAGS, (byte) 0);
    }

    @Override
    public String assetName() {
        return "null_body";
    }

    @Override
    protected double defaultScale(EnemyDef def) {
        // NULL は人の1.5倍ほど（0-A 5章）。最後のボスなので、レイドのボスと同じくらい大きく（コアの間の半径38に合わせる）
        return BOSS_SCALE * 1.5;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    @Override
    protected int phaseFor(double ratio) {
        return ratio > 0.3 ? 1 : 2;
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_finger", "skill_line", "skill_rings", "skill_all_sever", "skill_zero_wave", "skill_barrier", "skill_offer"};
    }

    @Override
    public Map<String, Boolean> boneToggles() {
        return Map.of("core", flag(FLAG_CORE), "barrier", flag(FLAG_BARRIER), "power", shownPhase() >= 2);
    }

    private boolean flag(int f) {
        return (entityData.get(DATA_FLAGS) & f) != 0;
    }

    private void setFlag(int f, boolean on) {
        byte now = entityData.get(DATA_FLAGS);
        byte next = (byte) (on ? now | f : now & ~f);
        if (next != now) {
            entityData.set(DATA_FLAGS, next);
        }
    }

    /** 零化の障壁を張っているか（クライアントでも読める）。 */
    public boolean barrier() {
        return flag(FLAG_BARRIER);
    }

    /** 戦いが止まっているか（問いかけの間）。 */
    public boolean quiet() {
        return flag(FLAG_QUIET);
    }

    /** 戦いを止める・戻す（{@link FinaleService}。問いかけの間）。 */
    public void setQuiet(boolean quiet) {
        setFlag(FLAG_QUIET, quiet);
        if (quiet) {
            clearTelegraph();
            action = Action.NONE;
            marks.clear();
            setStatus("", 0);
        }
    }

    /** 核を見せる（段階5「結び」。胸の核を差し出すようにも見える姿）。 */
    public void setCoreShown(boolean shown) {
        setFlag(FLAG_CORE, shown);
    }

    /**
     * 全員の光に核を貫かれて、光の中へほどける（段階5の終わり）。白い長衣から光の粒がリンク・コア（{@code core}）へ流れこみ、
     * NULL は消える（完全に消えたかは描かない。0-A 17章の伏線2）。
     */
    public void unravel(Vec3 core) {
        if (!(level() instanceof ServerLevel level)) {
            discard();
            return;
        }
        Vec3 from = position().add(0.0, getBbHeight() * 0.55, 0.0);
        Vec3 path = core.subtract(from);
        int steps = 48;
        for (int i = 0; i <= steps; i++) {
            Vec3 at = from.add(path.scale(i / (double) steps));
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 3, 0.3, 0.3, 0.3, 0.01);
        }
        level.sendParticles(ParticleTypes.WHITE_ASH, from.x, from.y, from.z, 400, 1.6, 2.2, 1.6, 0.04);
        level.sendParticles(ParticleTypes.FLASH, from.x, from.y, from.z, 2, 0.0, 0.0, 0.0, 0.0);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 3.0F, 0.5F);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 3.0F, 1.4F);
        clearParticipants();
        discard();
    }

    public boolean coreShown() {
        return flag(FLAG_CORE);
    }

    /** 決戦が出した NULL にする。 */
    public void markFinale() {
        finale = true;
    }

    public boolean finale() {
        return finale;
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("AmemaruFinale", finale);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        finale = tag.getBoolean("AmemaruFinale");
    }

    // ---------------------------------------------------------------- 人

    /** 自動テスト：戦っているとみなす人（null で戻す）。 */
    public void testTargets(@Nullable List<ServerPlayer> players) {
        testTargets = players == null ? null : List.copyOf(players);
    }

    public boolean testing() {
        return testTargets != null;
    }

    /** 戦っている人（コアの間の上の本隊。自動テストでは決めた人）。 */
    public List<ServerPlayer> targets(ServerLevel level) {
        if (testTargets != null) {
            List<ServerPlayer> list = new ArrayList<>();
            for (ServerPlayer p : testTargets) {
                if (p.isAlive() && !p.isRemoved() && !p.isSpectator()) {
                    list.add(p);
                }
            }
            return list;
        }
        return FinaleService.hallPlayers(level);
    }

    /** 戦っているか：決戦の段階2で、止まっていない（自動テストでは決めた人がいる）。 */
    public boolean fighting() {
        if (quiet()) {
            return false;
        }
        return testing() || level() instanceof ServerLevel level && FinaleService.bodyFighting(level);
    }

    @Override
    protected boolean fightOn() {
        return fighting() && level() instanceof ServerLevel level && !targets(level).isEmpty();
    }

    @Override
    protected boolean acting() {
        return action != Action.NONE && action != Action.RECOVER;
    }

    // ---------------------------------------------------------------- HP（共有HP）

    /** 共有HPに合わせる（最大のHP＝共有HPの全体・今のHP＝残り）。 */
    private void syncPool(ServerLevel level) {
        double total = FinaleService.poolTotal(level.getServer());
        if (total <= 0.0 || testing()) {
            return;
        }
        EnemyDef def = def();
        if (def != null && Math.abs(total - lastPool) > 0.5) {
            lastPool = total;
            setHpMultiplier(total / Math.max(1.0, def.hp()));
        }
        setEnemyHp(getEnemyMaxHp() * FinaleService.poolRatio(level.getServer()));
    }

    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        return barrier() || quiet() ? 0.0 : 1.0;
    }

    /** 削られる：段階の下限（{@link FinaleService#bodyFloor}）より下には削れない。削れたぶんは共有HPへ。 */
    @Override
    public void applyCustomDamage(double amount) {
        if (amount <= 0.0 || barrier() || quiet()) {
            return;
        }
        double floor = getEnemyMaxHp() * (level() instanceof ServerLevel level ? FinaleService.bodyFloor(level.getServer()) : 0.2);
        double now = getEnemyHp();
        double next = Math.max(floor, now - amount);
        double dealt = Math.max(0.0, now - next);
        setEnemyHp(next);
        if (dealt > 0.0 && level() instanceof ServerLevel level && !testing()) {
            FinaleService.reportBodyDamage(level, dealt);
        }
        if (next <= floor + 0.5 && level() instanceof ServerLevel level) {
            say(level, "floor");
        }
    }

    /** NULL は、この段階では倒れない（倒れたように見えたら、決戦が出し直す）。 */
    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel level && !testing() && FinaleService.bodyFighting(level)) {
            setEnemyHp(Math.max(1.0, getEnemyMaxHp() * FinaleService.bodyFloor(level.getServer())));
            setHealth(getMaxHealth());
            return;
        }
        super.die(source);
    }

    // ---------------------------------------------------------------- 毎 tick

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (level().isClientSide()) {
            if (isAlive() && random.nextInt(2) == 0) {
                // 袖と裾の先の、切れた糸（ほどけて散る白い粒）
                level().addParticle(ParticleTypes.WHITE_ASH, getRandomX(1.6), getY() + random.nextDouble() * getBbHeight() * 0.7,
                        getRandomZ(1.6), 0.0, -0.03, 0.0);
            }
            if (barrier() && random.nextInt(2) == 0) {
                double a = random.nextDouble() * Math.PI * 2.0;
                double r = getBbWidth() * 1.4 + 1.0;
                level().addParticle(ParticleTypes.END_ROD, getX() + Math.cos(a) * r, getY() + random.nextDouble() * getBbHeight(),
                        getZ() + Math.sin(a) * r, 0.0, 0.0, 0.0);
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || !isAlive() || isRemoved()) {
            return;
        }
        // 決戦が出した NULL で、決戦がもうその段階にない（止まった・はじめからになった）なら、光へ退く
        if (finale && tickCount % 20 == 9 && !FinaleService.bodyPresent(level.getServer())) {
            clearParticipants();
            discard();
            return;
        }
        if (tickCount % 10 == 0) {
            syncPool(level);
            setParticipants(fighting() || quiet() ? targets(level) : List.of());
        }
        if (barrierLeft > 0 && --barrierLeft == 0) {
            setFlag(FLAG_BARRIER, false);
            setStatus("", 0);
        } else if (barrierLeft > 0 && barrierLeft % 20 == 0) {
            setStatus("barrier", barrierLeft / 20);
        }
        if (!fighting()) {
            return;
        }
        List<ServerPlayer> players = targets(level);
        if (players.isEmpty()) {
            return;
        }
        if (!testing() && tickCount % 20 == 0) {
            say(level, "start");
            if (phase() >= 2) {
                say(level, "phase");
            }
        }
        ServerPlayer top = nearest(players);
        if (top != null && action == Action.NONE) {
            double dx = top.getX() - getX();
            double dz = top.getZ() - getZ();
            float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
            setYRot(yaw);
            setYHeadRot(yaw);
            yBodyRot = yaw;
        }
        switch (action) {
            case FINGER -> tickFinger(level);
            case LINE -> tickLine(level);
            case RINGS -> tickRings(level);
            case ALL_SEVER -> tickAllSever(level);
            case ZERO_WAVE -> tickZeroWave(level);
            case RECOVER -> {
                if (--timer <= 0) {
                    action = Action.NONE;
                }
            }
            default -> choose(level, players);
        }
    }

    @Nullable
    private ServerPlayer nearest(List<ServerPlayer> players) {
        return players.stream().min(Comparator.comparingDouble(p -> p.distanceToSqr(this))).orElse(null);
    }

    private void choose(ServerLevel level, List<ServerPlayer> players) {
        if (isBusy()) {
            return;
        }
        // 段階4「最終断絶」では、全断絶は最終断絶の波がする（FinaleSeverance）
        if (!FinaleService.severance(level.getServer()) && ready("all_sever") && startAllSever(level)) {
            return;
        }
        if (ready("zero_wave") && startZeroWave(level)) {
            return;
        }
        if (ready("barrier") && !barrier() && startBarrier(level)) {
            return;
        }
        if (ready("line") && startLine(level, players)) {
            return;
        }
        if (ready("rings") && startRings(level, players)) {
            return;
        }
        ServerPlayer top = nearest(players);
        if (top != null && ready("finger") && top.distanceTo(this) <= skill("finger", 1.3, 1.0, 3.0, 7.0).range() + getBbWidth()) {
            startFinger(level, top);
        }
    }

    /** 管理者・CIの写真：すぐ技を出させる（{@link #SKILLS}）。出せたら true。 */
    @Override
    public boolean forceSkill(String name) {
        if (!(level() instanceof ServerLevel level) || !fighting()) {
            return false;
        }
        List<ServerPlayer> players = targets(level);
        if (players.isEmpty()) {
            return false;
        }
        clearTelegraph();
        marks.clear();
        action = Action.NONE;
        ServerPlayer top = nearest(players);
        return switch (name) {
            case "finger" -> top != null && startFinger(level, top);
            case "line" -> startLine(level, players);
            case "rings" -> startRings(level, players);
            case "all_sever" -> startAllSever(level);
            case "zero_wave" -> startZeroWave(level);
            case "barrier" -> startBarrier(level);
            default -> false;
        };
    }

    /** 技のはじめの間（出たばかりで、大きな技を出さない）。 */
    public void armCooldowns() {
        startCooldown("all_sever", ticks(skill("all_sever", 0.0, 3.0, 55.0, 0.0).param("first", 25.0)));
        startCooldown("zero_wave", ticks(skill("zero_wave", 1.2, 4.0, 45.0, 0.0).param("first", 15.0)));
        startCooldown("barrier", ticks(skill("barrier", 0.0, 0.0, 50.0, 0.0).param("first", 35.0)));
        startCooldown("line", ticks(skill("line", 1.8, 1.6, 11.0, 26.0).param("first", 6.0)));
        startCooldown("rings", ticks(skill("rings", 1.4, 2.0, 14.0, 2.8).param("first", 10.0)));
    }

    // ---------------------------------------------------------------- 技

    private boolean startFinger(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill s = skill("finger", 1.3, 1.0, 3.0, 7.0);
        lockedYaw = (float) (Math.toDegrees(Math.atan2(target.getZ() - getZ(), target.getX() - getX())) - 90.0);
        action = Action.FINGER;
        timer = Math.max(10, s.windupTicks());
        setTelegraph(TELEGRAPH_CONE, timer, lockedYaw, (float) (s.range() + getBbWidth()), (float) s.param("angle", 70.0));
        playAction("skill_finger");
        return true;
    }

    private void tickFinger(ServerLevel level) {
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = skill("finger", 1.3, 1.0, 3.0, 7.0);
        double reach = s.range() + getBbWidth();
        double half = Math.toRadians(s.param("angle", 70.0) / 2.0);
        double fx = -Math.sin(Math.toRadians(lockedYaw));
        double fz = Math.cos(Math.toRadians(lockedYaw));
        for (ServerPlayer p : targets(level)) {
            double dx = p.getX() - getX();
            double dz = p.getZ() - getZ();
            double d = Math.hypot(dx, dz);
            if (d <= reach && (d < 1.0 || Math.acos(Math.max(-1.0, Math.min(1.0, (dx * fx + dz * fz) / d))) <= half)) {
                EnemyCombat.strike(this, p, s.power(), null);
            }
        }
        impactFx("finger");
        clearTelegraph();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.4F, 0.6F);
        startCooldown("finger", cooldown(s));
        recover(8);
    }

    private boolean startLine(ServerLevel level, List<ServerPlayer> players) {
        ServerPlayer far = players.stream().max(Comparator.comparingDouble(p -> p.distanceToSqr(this))).orElse(null);
        if (far == null) {
            return false;
        }
        EnemyDef.Skill s = skill("line", 1.8, 1.6, 11.0, 26.0);
        Vec3 dir = new Vec3(far.getX() - getX(), 0.0, far.getZ() - getZ());
        if (dir.lengthSqr() < 1.0E-4) {
            dir = new Vec3(0.0, 0.0, 1.0);
        }
        lineDir = dir.normalize();
        lockedYaw = (float) (Math.toDegrees(Math.atan2(lineDir.z, lineDir.x)) - 90.0);
        action = Action.LINE;
        timer = Math.max(16, s.windupTicks());
        setTelegraph(TELEGRAPH_LINE, timer, lockedYaw, (float) s.range(), (float) s.param("width", 2.5));
        playAction("skill_line");
        announce("boss.amemaru.null_body.line", ChatFormatting.RED);
        return true;
    }

    private void tickLine(ServerLevel level) {
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = skill("line", 1.8, 1.6, 11.0, 26.0);
        Vec3 dir = lineDir == null ? new Vec3(0.0, 0.0, 1.0) : lineDir;
        double halfWidth = s.param("width", 2.5) / 2.0 + 0.4;
        for (ServerPlayer p : targets(level)) {
            double dx = p.getX() - getX();
            double dz = p.getZ() - getZ();
            double along = dx * dir.x + dz * dir.z;
            double side = Math.abs(dx * dir.z - dz * dir.x);
            if (along >= -1.0 && along <= s.range() && side <= halfWidth) {
                EnemyCombat.strike(this, p, s.power(), null);
            }
        }
        impactFx("line");
        clearTelegraph();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.HOSTILE, 1.6F, 0.7F);
        startCooldown("line", cooldown(s));
        recover(12);
    }

    private boolean startRings(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill s = skill("rings", 1.4, 2.0, 14.0, 2.8);
        List<ServerPlayer> pool = new ArrayList<>(players);
        java.util.Collections.shuffle(pool, new java.util.Random(level.getGameTime()));
        int count = Math.max(1, Math.min((int) Math.round(s.param("max", 6.0)), 1 + players.size() / 3));
        action = Action.RINGS;
        timer = Math.max(20, s.windupTicks());
        marks.clear();
        for (int i = 0; i < Math.min(count, pool.size()); i++) {
            Vec3 at = pool.get(i).position();
            marks.add(at);
            GroundMarker.place(level, at, (float) s.range(), timer);
        }
        playAction("skill_rings");
        announce("boss.amemaru.null_body.rings", ChatFormatting.GRAY);
        return true;
    }

    private void tickRings(ServerLevel level) {
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = skill("rings", 1.4, 2.0, 14.0, 2.8);
        int need = (int) Math.round(s.param("share_need", 2.0));
        List<ServerPlayer> players = targets(level);
        for (Vec3 m : marks) {
            landRing(level, m, players, s, need);
        }
        marks.clear();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.HOSTILE, 1.4F, 0.5F);
        startCooldown("rings", cooldown(s));
        recover(10);
    }

    /** 零の輪がひとつ落ちる（零の眷属と同じ決まり：ふたり以上で受ければ分けて受ける）。輪の中にいた人の数。 */
    public int landRing(ServerLevel level, Vec3 at, List<? extends ServerPlayer> among, EnemyDef.Skill s, int need) {
        List<ServerPlayer> inside = new ArrayList<>();
        for (ServerPlayer p : among) {
            if (p.isAlive() && !p.isSpectator() && Math.hypot(p.getX() - at.x, p.getZ() - at.z) <= s.range() + 0.3
                    && Math.abs(p.getY() - at.y) < 3.0) {
                inside.add(p);
            }
        }
        level.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y + 0.4, at.z, 40, s.range() * 0.5, 0.2, s.range() * 0.5, 0.02);
        if (inside.size() >= need) {
            for (ServerPlayer p : inside) {
                EnemyCombat.strike(this, p, s.power() / inside.size() * need * 0.5, null);
                BuffEater.devourOne(p);
            }
            return inside.size();
        }
        for (ServerPlayer p : inside) {
            EnemyCombat.strike(this, p, s.power(), null);
            BuffEater.devourAll(p);
            LostService.inflict(p, ModEffects.LOST_UNREACHED.get(), (int) Math.round(s.param("unreached", 5.0) * 20.0));
        }
        return inside.size();
    }

    private boolean startAllSever(ServerLevel level) {
        EnemyDef.Skill s = skill("all_sever", 0.0, 3.0, 55.0, 0.0);
        action = Action.ALL_SEVER;
        timer = Math.max(20, s.windupTicks());
        setTelegraph(TELEGRAPH_ALERT, timer, getYRot(), 6.0F);
        playAction("skill_all_sever");
        say(level, "all_sever");
        announce("boss.amemaru.null_body.all_sever", ChatFormatting.DARK_GRAY);
        return true;
    }

    private void tickAllSever(ServerLevel level) {
        if (--timer > 0) {
            if (timer % 4 == 0) {
                level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + getBbHeight() * 0.5, getZ(), 12, 2.0, 1.5, 2.0, 0.02);
            }
            return;
        }
        EnemyDef.Skill s = skill("all_sever", 0.0, 3.0, 55.0, 0.0);
        List<ServerPlayer> players = targets(level);
        CutService.cutAny(players, (int) Math.round(s.param("seconds", 20.0) * 20.0), FinaleService.CUT_SOURCE);
        for (ServerPlayer p : players) {
            p.displayClientMessage(Component.translatable("boss.amemaru.null_body.all_sever_hit").withStyle(ChatFormatting.GRAY), true);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
        clearTelegraph();
        startCooldown("all_sever", cooldown(s));
        recover(20);
    }

    private boolean startZeroWave(ServerLevel level) {
        EnemyDef.Skill s = skill("zero_wave", 1.2, 4.0, 45.0, 0.0);
        action = Action.ZERO_WAVE;
        timer = Math.max(30, s.windupTicks());
        float radius = (float) (level.getServer() == null ? 38.0 : FinaleService.hallRadius());
        setTelegraph(TELEGRAPH_CIRCLE, timer, getYRot(), radius);
        playAction("skill_zero_wave");
        say(level, "zero_wave");
        announce("boss.amemaru.null_body.zero_wave", ChatFormatting.WHITE);
        return true;
    }

    private void tickZeroWave(ServerLevel level) {
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = skill("zero_wave", 1.2, 4.0, 45.0, 0.0);
        List<ServerPlayer> players = targets(level);
        for (ServerPlayer p : players) {
            boolean linked = connected(p, players, s.param("link_range", 4.0));
            EnemyCombat.strike(this, p, s.power() * (linked ? s.param("linked", 0.5) : 1.0), null);
            BuffEater.devourOne(p);
            p.displayClientMessage(Component.translatable(linked ? "boss.amemaru.null_body.zero_wave_linked"
                    : "boss.amemaru.null_body.zero_wave_alone").withStyle(linked ? ChatFormatting.AQUA : ChatFormatting.GRAY), true);
        }
        impactFx("zero_wave");
        clearTelegraph();
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + getBbHeight() * 0.5, getZ(), 160, 8.0, 2.0, 8.0, 0.2);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 3.0F, 0.5F);
        if (!testing()) {
            // 波は、大結晶へ届く（祈りが防ぐ）
            FinaleService.zeroWave(level.getServer());
        }
        startCooldown("zero_wave", cooldown(s));
        recover(16);
    }

    /** つながっているか：2人組の絆があるか、まわりに切られていない仲間がいる。 */
    public static boolean connected(ServerPlayer p, List<? extends ServerPlayer> others, double range) {
        if (p.hasEffect(ModEffects.PAIR_BOND.get())) {
            return true;
        }
        if (CutService.isCut(p)) {
            return false;
        }
        for (ServerPlayer o : others) {
            if (o != p && o.isAlive() && !CutService.isCut(o) && o.distanceTo(p) <= range) {
                return true;
            }
        }
        return false;
    }

    private boolean startBarrier(ServerLevel level) {
        EnemyDef.Skill s = skill("barrier", 0.0, 0.0, 50.0, 0.0);
        int seconds = (int) Math.max(2, Math.round(s.param("seconds", 10.0) * (1.0 - FinaleService.barrierShorten(level.getServer()))));
        barrierLeft = seconds * 20;
        setFlag(FLAG_BARRIER, true);
        setStatus("barrier", seconds);
        playAction("skill_barrier");
        say(level, "barrier");
        announce("boss.amemaru.null_body.barrier", ChatFormatting.WHITE, seconds);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 2.0F, 1.6F);
        startCooldown("barrier", cooldown(s) + barrierLeft);
        return true;
    }

    // ---------------------------------------------------------------- 道具

    private void recover(int t) {
        action = Action.RECOVER;
        timer = t;
    }

    private EnemyDef.Skill skill(String name, double power, double windup, double cooldown, double range) {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(power, windup, cooldown, range, Map.of()) : def.skill(name, power, windup, cooldown, range);
    }

    private static int ticks(double seconds) {
        return (int) Math.round(seconds * 20.0);
    }

    private int cooldown(EnemyDef.Skill s) {
        double scale = phase() >= 2 ? 0.85 : 1.0;
        return Math.max(20, (int) Math.round(s.cooldownTicks() * scale * pace()));
    }

    private void announce(String key, ChatFormatting color, Object... args) {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        for (ServerPlayer player : targets(level)) {
            player.displayClientMessage(Component.translatable(key, args).withStyle(color), true);
        }
    }

    /** NULL の声を、コアの間の人へ（ひとつの言葉は一度だけ。です・ます、「！」なし）。 */
    public void say(ServerLevel level, String key) {
        if (!spoken.add(key) && !"all_sever".equals(key) && !"zero_wave".equals(key)) {
            return;
        }
        if (("all_sever".equals(key) || "zero_wave".equals(key)) && !spoken.add(key + "#" + tickCount / 1200)) {
            return;
        }
        String text = Component.translatable("finale.amemaru.null_body." + key).getString();
        for (ServerPlayer p : targets(level)) {
            ModNetwork.sendTo(p, new StoryTextS2C(StoryTextS2C.Kind.SUBTITLE, "NULL", text, 90));
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 0.8F, 1.9F);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    @Override
    public float getVoicePitch() {
        return 1.8F;
    }
}
