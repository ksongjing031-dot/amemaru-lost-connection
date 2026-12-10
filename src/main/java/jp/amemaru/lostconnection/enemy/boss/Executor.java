package jp.amemaru.lostconnection.enemy.boss;

import jp.amemaru.lostconnection.combat.CutService;
import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.entity.GroundMarker;
import jp.amemaru.lostconnection.tower.BossRoom;
import jp.amemaru.lostconnection.tower.SoloTest;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 15階の章ボス、断絶の執行者（12月1日。Phase 0-A 10章・9章の15階。レイド最大18人）【補完】。NULLが作った防衛存在。リンク・コアの
 * 召喚に気づいたNULLが、召喚装置を守り、召喚された者たちのつながりを断ち切るために生んだ。体は、千年のあいだにロストで切れた無数の
 * 糸でできている。白い仮面の長身の処刑人。外套は切れた糸の束。両手に白い大鋏。胸に「∅」。
 *
 * <ul>
 *   <li>第1段階（100〜70%）：白い刃の連撃（{@code skills.shears}。前の扇を二度）・外套の糸の薙ぎ（{@code sweep}。まわりの円）・
 *       大鋏投げ（{@code throw}。遠くの人への線）・断ち切り（{@code sever}：2人のあいだに白い線を引き、予兆のあとで断ち切る。
 *       {@link CutService#cut}。断ち切られた2人はパーティから一時的に外れる。2人が近づいてしゃがみ、3秒触れ合う「結び直し」で戻る）</li>
 *   <li>第2段階（70〜40%）：名を奪う（{@code nameless}：みなにロスト状態「名奪い」。名前と姿が白い影になる。武器の形と声かけだけが
 *       頼り）・孤立の檻（{@code cage}：1人を白い檻に閉じこめる〈ロスト状態「孤立」〉。外から {@code need} 人以上で叩くと開く。
 *       ひとりなら、中から {@code solo_hits} 回叩けば開く。放っておくと、時間が来たときに中の人へ大きな一撃）</li>
 *   <li>第3段階（40〜0%）：全断絶（{@code all_sever}：みなのつながりが一時的に切れる。{@link CutService#cutAny}。近くのだれとでも
 *       結び直すと、新しい2人組の絆〈{@link ModEffects#PAIR_BOND}〉ができる。絆の数がしきい値〈参加した人の数 × {@code ratio}。
 *       ひとりなら1〉に届くと、鎧が崩れる：{@code break} 秒止まり、× {@code break_taken} 受ける）</li>
 *   <li>台詞（0-A 10章）：開戦「接続を確認。切断する」／第2段階「名は不要。個は不要」／第3段階「つながりのない来訪者は、ただの迷い人だ」
 *       ／撃破「……なぜ……切っても……結び直す……」</li>
 *   <li>全員を狙う技（一斉の印・大技。{@code tools/datagen/add_party_attacks.py}）は、鎧が崩れている間・全断絶の間は出さない</li>
 * </ul>
 */
public class Executor extends AmemaruBoss {
    public static final List<String> SKILLS = List.of("shears", "sweep", "throw", "sever", "nameless", "cage", "all_sever");
    /** 管理者のコマンドの確かめ用（全断絶の絆をそろえたことにする・檻を開ける）。 */
    public static final List<String> CHECKS = List.of("bonds", "open_cage");
    private static final EntityDataAccessor<Byte> DATA_FLAGS = SynchedEntityData.defineId(Executor.class, EntityDataSerializers.BYTE);
    private static final int FLAG_BROKEN = 1;
    private static final int FLAG_SEVERING = 2;
    private static final DustParticleOptions THREAD = new DustParticleOptions(new Vector3f(0.96F, 0.97F, 1.0F), 1.1F);
    private static final DustParticleOptions CUT = new DustParticleOptions(new Vector3f(0.05F, 0.05F, 0.07F), 1.4F);
    /** 戦っている執行者（結び直しの知らせを受ける）。 */
    private static final Set<Executor> ACTIVE = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    private static boolean listening;

    private enum Action { NONE, SHEARS, SWEEP, THROW, SEVER, CAGE, BROKEN, RECOVER }

    private Action action = Action.NONE;
    private int timer;
    private int second;
    private float lockedYaw;
    private final Set<String> tips = new HashSet<>();
    // 断ち切り
    @Nullable
    private ServerPlayer severA;
    @Nullable
    private ServerPlayer severB;
    private int severs;
    // 孤立の檻
    @Nullable
    private ServerPlayer caged;
    @Nullable
    private UUID cage;
    private int cagesOpened;
    // 全断絶
    private int allSeverTicks;
    private int nextAllSever;
    private final Set<String> bonds = new LinkedHashSet<>();
    /**
     * 12月7日（その19の3の5）：この戦いで結び直した数（人ごと。断ち切りの結び直しと、ロスト状態の結び直し。ふたりで結び直せば、ふたりとも
     * 1つ）。初撃破のとき、いちばん多い人に23章のユニーク「断ち切れぬ糸巻き」。
     */
    private final java.util.Map<UUID, Integer> reties = new java.util.HashMap<>();
    private int bondsNeeded;
    private int breaks;
    private int namelessCount;

    /** 自動テストで、戦っている人とみなす人たち（{@link #testTargets}）。 */
    @Nullable
    private List<ServerPlayer> testTargets;

    public Executor(EntityType<? extends Executor> type, Level level) {
        super(type, level, BossEvent.BossBarColor.WHITE);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_FLAGS, (byte) 0);
    }

    @Override
    public String assetName() {
        return "executor";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_shears", "skill_sweep", "skill_throw", "skill_sever", "skill_nameless", "skill_cage", "skill_all_sever",
                "broken"};
    }

    @Override
    protected boolean acting() {
        return action != Action.NONE;
    }

    /** 全員を狙う技は、鎧が崩れている間・全断絶の間は出さない。 */
    @Override
    protected boolean partyAttackAllowed() {
        return action != Action.BROKEN && allSeverTicks <= 0;
    }

    @Override
    protected int phaseFor(double ratio) {
        if (ratio <= 0.4) {
            return 3;
        }
        return ratio <= 0.7 ? 2 : 1;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    /** 鎧が崩れている間は、胸の「∅」の鎧が割れて見える。断ち切りの予兆の間は、大鋏が開く。 */
    @Override
    public Map<String, Boolean> boneToggles() {
        byte flags = entityData.get(DATA_FLAGS);
        return Map.of("armor", (flags & FLAG_BROKEN) == 0, "armor_broken", (flags & FLAG_BROKEN) != 0);
    }

    private void setFlag(int flag, boolean on) {
        byte now = entityData.get(DATA_FLAGS);
        byte next = (byte) (on ? now | flag : now & ~flag);
        if (next != now) {
            entityData.set(DATA_FLAGS, next);
        }
    }

    public boolean broken() {
        return action == Action.BROKEN;
    }

    public int severs() {
        return severs;
    }

    public int bonds() {
        return bonds.size();
    }

    public int bondsNeeded() {
        return bondsNeeded;
    }

    public int breaks() {
        return breaks;
    }

    public boolean allSevering() {
        return allSeverTicks > 0;
    }

    public int cagesOpened() {
        return cagesOpened;
    }

    public int namelessCount() {
        return namelessCount;
    }

    @Nullable
    public ServerPlayer caged() {
        return caged;
    }

    // ---------------------------------------------------------------- 技の数値

    private EnemyDef.Skill skill(String name, double power, double windup, double cooldown, double range) {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(power, windup, cooldown, range, Map.of()) : def.skill(name, power, windup, cooldown, range);
    }

    private EnemyDef.Skill shearsSkill() {
        return skill("shears", 1.3, 0.9, 4.0, 6.5);
    }

    private EnemyDef.Skill sweepSkill() {
        return skill("sweep", 1.2, 1.3, 11.0, 8.0);
    }

    private EnemyDef.Skill throwSkill() {
        return skill("throw", 1.2, 1.4, 12.0, 30.0);
    }

    private EnemyDef.Skill severSkill() {
        return skill("sever", 0.0, 1.5, 18.0, 40.0);
    }

    private EnemyDef.Skill namelessSkill() {
        return skill("nameless", 0.0, 0.0, 45.0, 0.0);
    }

    EnemyDef.Skill cageSkill() {
        return skill("cage", 2.6, 1.2, 30.0, 40.0);
    }

    private EnemyDef.Skill allSeverSkill() {
        return skill("all_sever", 0.0, 0.0, 55.0, 0.0);
    }

    private int ticks(double seconds) {
        return (int) Math.round(seconds * 20.0);
    }

    private int cooldown(EnemyDef.Skill skill) {
        double scale = phase() >= 3 ? 0.8 : phase() == 2 ? 0.9 : 1.0;
        return (int) Math.round(skill.cooldownTicks() * scale * pace());
    }

    // ---------------------------------------------------------------- 人

    List<ServerPlayer> targets(ServerLevel level) {
        List<ServerPlayer> list = new ArrayList<>();
        BossRoom room = room();
        if (room == null && testTargets != null) {
            // 自動テストの人（世界の人の一覧にいない）
            for (ServerPlayer player : testTargets) {
                if (player.isAlive() && !player.isRemoved() && !player.isSpectator()) {
                    list.add(player);
                }
            }
            return list;
        }
        if (room == null) {
            for (ServerPlayer player : level.players()) {
                if (player.distanceTo(this) < 48 && !player.isCreative() && !player.isSpectator()) {
                    list.add(player);
                }
            }
            return list;
        }
        for (ServerPlayer player : room.participants()) {
            if (player.isAlive() && !player.isSpectator() && !player.isCreative() && !BossRoom.isDown(player)) {
                list.add(player);
            }
        }
        return list;
    }

    boolean alone() {
        BossRoom room = room();
        if (room == null && testTargets != null) {
            return testTargets.size() <= 1;
        }
        return SoloTest.on() || room == null || SoloTest.aloneInFight(room.participants());
    }

    /** 自動テスト：部屋のないときに、戦っている人とみなす人たち（null で戻す）。 */
    public void testTargets(@Nullable List<ServerPlayer> players) {
        testTargets = players == null ? null : List.copyOf(players);
    }

    private void tipOnce(String key) {
        if (tips.add(key)) {
            tip("boss.amemaru.executor.tip." + key);
        }
    }

    void announce(String key, ChatFormatting color, Object... args) {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        for (ServerPlayer player : targets(level)) {
            player.displayClientMessage(Component.translatable(key, args).withStyle(color), true);
        }
    }

    // ---------------------------------------------------------------- 戦いの始まり・終わり

    @Override
    public void onFightStarted(ServerLevel level, List<ServerPlayer> participants) {
        tips.clear();
        clearState(level);
        startCooldown("sever", ticks(severSkill().param("first", 10.0)));
        startCooldown("throw", ticks(throwSkill().param("first", 6.0)));
        startCooldown("sweep", ticks(sweepSkill().param("first", 4.0)));
        line("boss.amemaru.executor.line.start");
        tipOnce("sever");
        listen();
        ACTIVE.add(this);
    }

    @Override
    protected void onPhaseChanged(ServerLevel level, int from, int to) {
        if (to <= from) {
            return;
        }
        clearTelegraph();
        if (action == Action.BROKEN) {
            endBroken();
        }
        if (to == 2) {
            line("boss.amemaru.executor.line.phase2");
            tipOnce("nameless");
            stealNames(level);
            startCooldown("cage", ticks(cageSkill().param("first", 15.0)));
        } else {
            line("boss.amemaru.executor.line.phase3");
            tipOnce("all_sever");
            nextAllSever = ticks(allSeverSkill().param("first", 4.0));
        }
        action = Action.RECOVER;
        timer = 30;
    }

    private void clearState(ServerLevel level) {
        action = Action.NONE;
        severA = null;
        severB = null;
        releaseCage(level, false);
        allSeverTicks = 0;
        nextAllSever = 0;
        bonds.clear();
        bondsNeeded = 0;
        setFlag(FLAG_BROKEN | FLAG_SEVERING, false);
    }

    @Override
    public void resetFight() {
        super.resetFight();
        clearTelegraph();
        if (level() instanceof ServerLevel level) {
            clearState(level);
        }
        setStatus("", 0);
        ACTIVE.remove(this);
    }

    @Override
    public void onVictory(ServerLevel level, List<ServerPlayer> winners, boolean first) {
        clearState(level);
        line("boss.amemaru.executor.line.defeat");
        ACTIVE.remove(this);
        // 12月7日（その19の3の5）：初撃破のレイドで、結び直しをいちばん多くした人に「断ち切れぬ糸巻き」（23章のユニーク）
        if (first) {
            giveSpool(winners);
        }
        // 断ち切られたまま終わらないように（戦いの断ち切りは、みなほどける）
        for (ServerPlayer p : winners) {
            if (CutService.isCut(p)) {
                CutService.uncut(p);
            }
        }
    }

    @Override
    public void die(net.minecraft.world.damagesource.DamageSource source) {
        if (level() instanceof ServerLevel level) {
            releaseCage(level, false);
        }
        ACTIVE.remove(this);
        super.die(source);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (level() instanceof ServerLevel level) {
            releaseCage(level, false);
        }
        ACTIVE.remove(this);
        super.remove(reason);
    }

    /** 受けるダメージの倍率：鎧が崩れている間は多く受ける。 */
    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        if (action == Action.BROKEN) {
            return allSeverSkill().param("break_taken", 1.6);
        }
        return 1.0;
    }

    // ---------------------------------------------------------------- 名を奪う（第2段階）

    /** みなにロスト状態「名奪い」。 */
    public void stealNames(ServerLevel level) {
        EnemyDef.Skill s = namelessSkill();
        startCooldown("nameless", cooldown(s));
        int ticks = ticks(s.param("seconds", 20.0));
        for (ServerPlayer p : targets(level)) {
            LostService.inflict(p, ModEffects.LOST_NAMELESS.get(), ticks);
        }
        namelessCount++;
        playAction("skill_nameless");
        level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + getBbHeight() * 0.6, getZ(), 120, 6.0, 2.0, 6.0, 0.02);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 2.0F, 0.5F);
        announce("boss.amemaru.executor.nameless", ChatFormatting.WHITE);
    }

    // ---------------------------------------------------------------- 断ち切り

    /** 断ち切りの予兆を始める（2人を選ぶ。ひとりならその人）。始めたら true。 */
    private boolean startSever(ServerLevel level, List<ServerPlayer> players) {
        List<ServerPlayer> pool = new ArrayList<>();
        for (ServerPlayer p : players) {
            if (!CutService.isCut(p)) {
                pool.add(p);
            }
        }
        if (pool.isEmpty()) {
            startCooldown("sever", 60);
            return false;
        }
        severA = pool.remove(random.nextInt(pool.size()));
        severB = pool.isEmpty() ? null : pool.remove(random.nextInt(pool.size()));
        action = Action.SEVER;
        timer = Math.max(10, severSkill().windupTicks());
        setBusy(timer + 8);
        getNavigation().stop();
        faceTowards(severA.position());
        playAction("skill_sever");
        setFlag(FLAG_SEVERING, true);
        setTelegraph(TELEGRAPH_ALERT, timer, getYRot(), 4.0F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.HOSTILE, 2.0F, 0.5F);
        return true;
    }

    private void tickSever(ServerLevel level) {
        getNavigation().stop();
        if (severA != null && timer % 3 == 0) {
            drawThread(level, severA, severB);
        }
        if (--timer > 0) {
            return;
        }
        setFlag(FLAG_SEVERING, false);
        clearTelegraph();
        startCooldown("sever", cooldown(severSkill()));
        int seconds = ticks(severSkill().param("seconds", 40.0));
        ServerPlayer a = severA;
        ServerPlayer b = severB;
        severA = null;
        severB = null;
        if (a != null && a.isAlive() && !a.isRemoved()) {
            if (b != null && b.isAlive() && !b.isRemoved()) {
                CutService.cut(a, b, seconds, "executor");
                announce("boss.amemaru.executor.severed", ChatFormatting.WHITE, a.getDisplayName(), b.getDisplayName());
            } else {
                CutService.cutAlone(a, seconds, "executor");
                announce("boss.amemaru.executor.severed_alone", ChatFormatting.WHITE, a.getDisplayName());
            }
            severs++;
        }
        action = Action.RECOVER;
        timer = 10;
    }

    private void drawThread(ServerLevel level, ServerPlayer a, @Nullable ServerPlayer b) {
        Vec3 from = a.position().add(0.0, 1.1, 0.0);
        Vec3 to = b == null ? position().add(0.0, getBbHeight() * 0.6, 0.0) : b.position().add(0.0, 1.1, 0.0);
        int n = (int) Math.min(40, Math.max(6, from.distanceTo(to) * 1.5));
        for (int i = 0; i <= n; i++) {
            Vec3 p = from.lerp(to, i / (double) n);
            level.sendParticles(THREAD, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /**
     * 自動テスト：決めた2人のあいだで、すぐに断ち切る（{@code b} が null ならひとり。部屋のない自動テストでは毎 tick の技の処理が
     * 動かないので、予兆の終わりの処理をその場で呼ぶ）。
     */
    public void testSever(ServerPlayer a, @Nullable ServerPlayer b) {
        severA = a;
        severB = b;
        action = Action.SEVER;
        timer = 1;
        if (level() instanceof ServerLevel level) {
            tickSever(level);
        }
    }

    // ---------------------------------------------------------------- 孤立の檻（第2段階から）

    /** 1人を檻に閉じこめる（自動テストからも）。閉じこめたら true。 */
    public boolean startCage(ServerLevel level, ServerPlayer target) {
        if (cage != null) {
            return false;
        }
        EnemyDef.Skill s = cageSkill();
        startCooldown("cage", cooldown(s));
        ExecutorCage c = ModEntities.EXECUTOR_CAGE.get().create(level);
        if (c == null) {
            return false;
        }
        c.moveTo(target.getX(), target.getY(), target.getZ(), 0.0F, 0.0F);
        int need = alone() ? 0 : (int) Math.max(1, Math.min(Math.round(s.param("need", 3.0)), targets(level).size() - 1));
        c.bind(this, target, need, (int) Math.round(s.param("solo_hits", 8.0)), ticks(s.param("seconds", 20.0)));
        level.addFreshEntity(c);
        caged = target;
        cage = c.getUUID();
        playAction("skill_cage");
        LostService.inflict(target, ModEffects.LOST_ISOLATION.get(), ticks(s.param("seconds", 20.0)) + 20);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.HOSTILE, 2.0F, 0.6F);
        announce("boss.amemaru.executor.caged", ChatFormatting.WHITE, target.getDisplayName(), Math.max(1, need));
        tipOnce("cage");
        return true;
    }

    /** 檻が開いた（{@link ExecutorCage} から）。 */
    void onCageOpened(ServerLevel level, boolean broken) {
        if (broken) {
            cagesOpened++;
            announce("boss.amemaru.executor.cage_open", ChatFormatting.AQUA);
        }
        cage = null;
        if (caged != null) {
            caged.removeEffect(ModEffects.LOST_ISOLATION.get());
        }
        caged = null;
    }

    /** 檻が時間切れになった（{@link ExecutorCage} から）：中の人へ大きな一撃。 */
    void onCageExpired(ServerLevel level, ServerPlayer prisoner) {
        EnemyCombat.strike(this, prisoner, cageSkill().power(), null);
        level.sendParticles(CUT, prisoner.getX(), prisoner.getY() + 1.0, prisoner.getZ(), 30, 0.5, 0.8, 0.5, 0.0);
        announce("boss.amemaru.executor.cage_crush", ChatFormatting.RED, prisoner.getDisplayName());
        onCageOpened(level, false);
    }

    @Nullable
    public ExecutorCage cageEntity() {
        if (cage == null || !(level() instanceof ServerLevel level)) {
            return null;
        }
        return level.getEntity(cage) instanceof ExecutorCage c ? c : null;
    }

    private void releaseCage(ServerLevel level, boolean announce) {
        ExecutorCage c = cageEntity();
        if (c != null) {
            c.discard();
        }
        if (caged != null) {
            caged.removeEffect(ModEffects.LOST_ISOLATION.get());
        }
        cage = null;
        caged = null;
    }

    // ---------------------------------------------------------------- 全断絶（第3段階）と絆

    /** 全断絶（自動テストからも）。 */
    public void startAllSever(ServerLevel level) {
        EnemyDef.Skill s = allSeverSkill();
        List<ServerPlayer> players = targets(level);
        bonds.clear();
        bondsNeeded = alone() || players.size() <= 1 ? 1 : (int) Math.max(1, Math.ceil(players.size() * s.param("ratio", 0.5)));
        allSeverTicks = ticks(s.param("seconds", 30.0));
        nextAllSever = cooldown(s);
        CutService.cutAny(players, allSeverTicks, "executor_all");
        playAction("skill_all_sever");
        level.sendParticles(CUT, getX(), getY() + getBbHeight() * 0.6, getZ(), 200, 8.0, 2.0, 8.0, 0.0);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.HOSTILE, 3.0F, 0.4F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.2F, 1.6F);
        announce("boss.amemaru.executor.all_sever", ChatFormatting.WHITE, bondsNeeded);
        ACTIVE.add(this);
        listen();
    }

    private static void listen() {
        if (!listening) {
            listening = true;
            CutService.listen(Executor::onRetiedAny);
        }
    }

    /** 結び直した（CutService から）：全断絶の間の、戦っている人どうしなら、新しい2人組の絆。 */
    private static void onRetiedAny(ServerPlayer a, @Nullable ServerPlayer b, CutService.Cut cut) {
        noteRetie(a);
        if (b != null) {
            noteRetie(b);
        }
        for (Executor executor : List.copyOf(ACTIVE)) {
            if (executor.isAlive() && !executor.isRemoved() && executor.level() instanceof ServerLevel level) {
                executor.onRetied(level, a, b);
            }
        }
    }

    /**
     * 12月7日（その19の3の5）：結び直した（断ち切りの結び直しは {@link #onRetiedAny}、ロスト状態の結び直しは
     * {@code combat.LostService}）。その人が戦っている執行者の、結び直しの数に足す。
     */
    public static void noteRetie(ServerPlayer player) {
        for (Executor executor : List.copyOf(ACTIVE)) {
            if (executor.isAlive() && !executor.isRemoved() && executor.level() instanceof ServerLevel level
                    && executor.targets(level).contains(player)) {
                executor.reties.merge(player.getUUID(), 1, Integer::sum);
            }
        }
    }

    /** この戦いで、その人が結び直した数（自動テスト・確かめるとき）。 */
    public int retieCount(UUID who) {
        return reties.getOrDefault(who, 0);
    }

    /** 自動テスト：結び直しの数を足す。 */
    public void testRetie(UUID who, int count) {
        reties.merge(who, count, Integer::sum);
    }

    /**
     * 初撃破のとき：結び直しをいちばん多くした人（同じ数なら、戦いへの貢献の多い人【補完】）に「断ち切れぬ糸巻き」。渡した人（いなければ
     * null）。
     */
    @Nullable
    public ServerPlayer giveSpool(List<ServerPlayer> winners) {
        ServerPlayer top = null;
        int most = -1;
        double share = -1.0;
        for (ServerPlayer p : winners) {
            int n = reties.getOrDefault(p.getUUID(), 0);
            double c = contributions().getOrDefault(p.getUUID(), 0.0);
            if (n > most || n == most && c > share) {
                top = p;
                most = n;
                share = c;
            }
        }
        if (top != null && jp.amemaru.lostconnection.equipment.UniqueGifts.giveSpool(top, Math.max(0, most))) {
            jp.amemaru.lostconnection.AmemaruMod.LOGGER.info("[amemaru] Unbroken spool -> {} ({} reties in the first kill)",
                    top.getGameProfile().getName(), most);
            return top;
        }
        return null;
    }

    /** 絆が続く tick（12月1日：15階のレアのお守り「白鋏の糸留め」〈bond_keep〉を付けた人は長い）。 */
    public static int bondTicks(int base, ServerPlayer player) {
        return (int) Math.round(base * (1.0 + jp.amemaru.lostconnection.equipment.GearEffects.bondKeep(player) / 100.0));
    }

    /** 結び直した：全断絶の間なら絆（自動テストからも）。 */
    public void onRetied(ServerLevel level, ServerPlayer a, @Nullable ServerPlayer b) {
        if (allSeverTicks <= 0) {
            return;
        }
        List<ServerPlayer> players = targets(level);
        if (!players.contains(a) || b != null && !players.contains(b)) {
            return;
        }
        String key = b == null ? a.getUUID().toString()
                : (a.getUUID().compareTo(b.getUUID()) <= 0 ? a.getUUID() + "|" + b.getUUID() : b.getUUID() + "|" + a.getUUID());
        if (!bonds.add(key)) {
            return;
        }
        int bondTicks = ticks(allSeverSkill().param("bond_seconds", 30.0));
        a.addEffect(new MobEffectInstance(ModEffects.PAIR_BOND.get(), bondTicks(bondTicks, a), 0, false, true, true));
        if (b != null) {
            b.addEffect(new MobEffectInstance(ModEffects.PAIR_BOND.get(), bondTicks(bondTicks, b), 0, false, true, true));
        }
        level.sendParticles(ParticleTypes.END_ROD, a.getX(), a.getY() + 1.0, a.getZ(), 20, 0.5, 0.6, 0.5, 0.04);
        announce("boss.amemaru.executor.bond", ChatFormatting.AQUA, bonds.size(), bondsNeeded);
        if (bonds.size() >= bondsNeeded && action != Action.BROKEN) {
            crumble(level);
        }
    }

    /** 鎧が崩れる（絆がそろった）。 */
    private void crumble(ServerLevel level) {
        clearTelegraph();
        severA = null;
        severB = null;
        setFlag(FLAG_SEVERING, false);
        action = Action.BROKEN;
        timer = ticks(allSeverSkill().param("break", 8.0));
        setBusy(timer);
        breaks++;
        allSeverTicks = 0;
        setFlag(FLAG_BROKEN, true);
        playAction("broken");
        line("boss.amemaru.executor.line.broken");
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + getBbHeight() * 0.6, getZ(), 6, 1.0, 1.0, 1.0, 0.0);
        level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + getBbHeight() * 0.6, getZ(), 160, 2.0, 2.0, 2.0, 0.05);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_DESTROY, SoundSource.HOSTILE, 2.0F, 0.6F);
        // 全断絶の断ち切りは、ほどける
        for (ServerPlayer p : targets(level)) {
            CutService.Cut cut = CutService.cutOf(p.getUUID());
            if (cut != null && "executor_all".equals(cut.source())) {
                CutService.uncut(p);
            }
        }
    }

    private void endBroken() {
        action = Action.NONE;
        setFlag(FLAG_BROKEN, false);
    }

    // ---------------------------------------------------------------- 毎 tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive() && random.nextInt(3) == 0) {
                level().addParticle(ParticleTypes.WHITE_ASH, getRandomX(0.8), getY() + getBbHeight() * random.nextDouble(), getRandomZ(0.8), 0.0,
                        -0.01, 0.0);
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || !isAlive() || isRemoved()) {
            return;
        }
        BossRoom room = room();
        if (room == null || !room.fighting()) {
            if (action != Action.NONE) {
                action = Action.NONE;
                clearTelegraph();
            }
            return;
        }
        if (allSeverTicks > 0 && --allSeverTicks == 0) {
            announce("boss.amemaru.executor.all_sever_end", ChatFormatting.GRAY);
        }
        if (phase() >= 3 && allSeverTicks <= 0 && action != Action.BROKEN && --nextAllSever <= 0) {
            startAllSever(level);
        }
        if (phase() >= 2 && ready("nameless") && action == Action.NONE) {
            stealNames(level);
        }
        if (tickCount % 10 == 0) {
            if (action == Action.BROKEN) {
                setStatus("broken", (timer + 19) / 20);
            } else if (allSeverTicks > 0) {
                setStatus("all_sever_" + Math.min(9, bonds.size()) + "_" + Math.min(9, bondsNeeded), (allSeverTicks + 19) / 20);
            } else if (cage != null) {
                setStatus("caged", 0);
            } else {
                setStatus("watch", 0);
            }
        }
        switch (action) {
            case NONE -> choose(level);
            case SHEARS -> tickShears(level);
            case SWEEP -> tickSweep(level);
            case THROW -> tickThrow(level);
            case SEVER -> tickSever(level);
            case BROKEN -> {
                getNavigation().stop();
                if (--timer <= 0) {
                    endBroken();
                }
            }
            case RECOVER, CAGE -> {
                getNavigation().stop();
                if (--timer <= 0) {
                    action = Action.NONE;
                }
            }
        }
    }

    // ---------------------------------------------------------------- 技を選ぶ

    private void choose(ServerLevel level) {
        if (isBusy()) {
            return;
        }
        List<ServerPlayer> players = targets(level);
        if (players.isEmpty()) {
            return;
        }
        if (ready("sever") && allSeverTicks <= 0 && startSever(level, players)) {
            return;
        }
        if (phase() >= 2 && ready("cage") && cage == null && allSeverTicks <= 0) {
            ServerPlayer target = players.get(random.nextInt(players.size()));
            if (startCage(level, target)) {
                action = Action.CAGE;
                timer = 10;
                return;
            }
        }
        ServerPlayer top = topThreat();
        if (top == null || !players.contains(top)) {
            top = players.get(random.nextInt(players.size()));
        }
        double distance = top.distanceTo(this) - getBbWidth() / 2.0;
        List<Action> options = new ArrayList<>();
        if (ready("shears") && distance <= shearsSkill().range()) {
            options.add(Action.SHEARS);
            options.add(Action.SHEARS);
        }
        if (ready("sweep") && distance <= sweepSkill().range() + 2.0) {
            options.add(Action.SWEEP);
        }
        if (ready("throw") && distance > shearsSkill().range()) {
            options.add(Action.THROW);
        }
        if (options.isEmpty()) {
            if (distance > shearsSkill().range() - 1.0) {
                getNavigation().moveTo(top, phase() >= 3 ? 1.1 : 0.95);
            }
            return;
        }
        getNavigation().stop();
        switch (options.get(random.nextInt(options.size()))) {
            case SHEARS -> startShears(level, top);
            case SWEEP -> startSweep(level);
            case THROW -> startThrow(level, top);
            default -> {
            }
        }
    }

    // ---- 白い刃の連撃（前の扇を二度）

    private void startShears(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill s = shearsSkill();
        action = Action.SHEARS;
        faceTowards(target.position());
        lockedYaw = getYRot();
        timer = Math.max(1, s.windupTicks());
        second = -1;
        setBusy(timer + ticks(s.param("second", 0.45)) + 8);
        playAction("skill_shears");
        setTelegraph(TELEGRAPH_CONE, timer, lockedYaw, (float) (s.range() + getBbWidth() / 2.0), (float) s.param("angle", 120.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.HOSTILE, 2.0F, 0.7F);
    }

    private void tickShears(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        EnemyDef.Skill s = shearsSkill();
        if (second < 0) {
            if (--timer > 0) {
                return;
            }
            cutCone(level, s);
            second = Math.max(1, ticks(s.param("second", 0.45)));
            setTelegraph(TELEGRAPH_CONE, second, lockedYaw, (float) (s.range() + getBbWidth() / 2.0), (float) s.param("angle", 120.0));
            return;
        }
        if (--second > 0) {
            return;
        }
        cutCone(level, s);
        clearTelegraph();
        startCooldown("shears", cooldown(s));
        action = Action.RECOVER;
        timer = 8;
    }

    private void cutCone(ServerLevel level, EnemyDef.Skill s) {
        impactFx("shears");
        double half = s.param("angle", 120.0) / 2.0;
        for (ServerPlayer player : targets(level)) {
            if (player.distanceTo(this) - getBbWidth() / 2.0 <= s.range() + 0.6 && inFront(player.position(), half)
                    && Math.abs(player.getY() - getY()) < 4.0) {
                EnemyCombat.strike(this, player, s.power(), null);
            }
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 2.0F, 0.5F);
    }

    // ---- 外套の糸の薙ぎ（まわりの円）

    private void startSweep(ServerLevel level) {
        EnemyDef.Skill s = sweepSkill();
        action = Action.SWEEP;
        timer = Math.max(1, s.windupTicks());
        setBusy(timer + 10);
        playAction("skill_sweep");
        setTelegraph(TELEGRAPH_CIRCLE, timer, getYRot(), (float) (s.range() + getBbWidth() / 2.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WOOL_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
    }

    private void tickSweep(ServerLevel level) {
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        impactFx("sweep");
        clearTelegraph();
        EnemyDef.Skill s = sweepSkill();
        double radius = s.range() + getBbWidth() / 2.0 + 0.4;
        for (ServerPlayer player : targets(level)) {
            double dx = player.getX() - getX();
            double dz = player.getZ() - getZ();
            if (dx * dx + dz * dz <= radius * radius && Math.abs(player.getY() - getY()) < 3.0) {
                EnemyCombat.strike(this, player, s.power(), null);
            }
        }
        level.sendParticles(THREAD, getX(), getY() + 0.4, getZ(), 120, radius * 0.5, 0.2, radius * 0.5, 0.0);
        startCooldown("sweep", cooldown(s));
        action = Action.RECOVER;
        timer = 10;
    }

    // ---- 大鋏投げ（遠くの人への線）

    private void startThrow(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill s = throwSkill();
        action = Action.THROW;
        faceTowards(target.position());
        lockedYaw = getYRot();
        timer = Math.max(10, s.windupTicks());
        setBusy(timer + 8);
        playAction("skill_throw");
        GroundMarker.placeLane(level, position(), lockedYaw, (float) s.range(), (float) s.param("width", 2.4), timer);
        cue(level, Cue.AREA);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_RIPTIDE_1, SoundSource.HOSTILE, 2.0F, 0.6F);
    }

    private void tickThrow(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = throwSkill();
        double width = s.param("width", 2.4);
        Vec3 dir = Vec3.directionFromRotation(0.0F, lockedYaw);
        impactFx("throw", TELEGRAPH_LINE, position(), lockedYaw, (float) s.range(), (float) width);
        for (ServerPlayer player : targets(level)) {
            Vec3 rel = player.position().subtract(position());
            double along = rel.x * dir.x + rel.z * dir.z;
            double side = Math.abs(rel.x * dir.z - rel.z * dir.x);
            if (along >= 0.0 && along <= s.range() && side <= width / 2.0 + 0.4 && Math.abs(player.getY() - getY()) < 4.0) {
                EnemyCombat.strike(this, player, s.power(), null);
            }
        }
        for (int k = 2; k < (int) s.range(); k += 2) {
            Vec3 p = position().add(dir.scale(k));
            level.sendParticles(THREAD, p.x, p.y + 0.8, p.z, 2, 0.3, 0.2, 0.3, 0.0);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_RETURN, SoundSource.HOSTILE, 2.0F, 0.6F);
        startCooldown("throw", cooldown(s));
        action = Action.RECOVER;
        timer = 8;
    }

    // ---------------------------------------------------------------- 管理者

    @Override
    public List<String> skillNames() {
        List<String> names = new ArrayList<>(SKILLS);
        names.addAll(CHECKS);
        return names;
    }

    @Override
    public boolean forceSkill(String name) {
        BossRoom room = room();
        if (room == null || !room.fighting() || !(level() instanceof ServerLevel level)) {
            return false;
        }
        List<ServerPlayer> players = targets(level);
        if (players.isEmpty()) {
            return false;
        }
        if ("bonds".equals(name)) {
            if (allSeverTicks <= 0) {
                return false;
            }
            crumble(level);
            return true;
        }
        if ("open_cage".equals(name)) {
            ExecutorCage c = cageEntity();
            if (c == null) {
                return false;
            }
            c.open(true);
            return true;
        }
        clearTelegraph();
        action = Action.NONE;
        clearBusy();
        switch (name) {
            case "shears" -> startShears(level, players.get(0));
            case "sweep" -> startSweep(level);
            case "throw" -> startThrow(level, players.get(0));
            case "sever" -> {
                return startSever(level, players);
            }
            case "nameless" -> stealNames(level);
            case "cage" -> {
                return startCage(level, players.get(random.nextInt(players.size())));
            }
            case "all_sever" -> startAllSever(level);
            default -> {
                return false;
            }
        }
        return true;
    }
}
