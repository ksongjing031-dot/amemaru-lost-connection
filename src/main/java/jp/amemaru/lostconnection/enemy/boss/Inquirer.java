package jp.amemaru.lostconnection.enemy.boss;

import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.sanctum.DoubtShadow;
import jp.amemaru.lostconnection.entity.GroundMarker;
import jp.amemaru.lostconnection.story.AnswerRecord;
import jp.amemaru.lostconnection.tower.BossRoom;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.SoloTest;
import jp.amemaru.lostconnection.tower.sanctum.SanctumService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 18階のボス、問いかけの像（12月7日。Phase 0-A 9章の18階「問いかけの像（NULLの投影体）。フェーズの合間に、参加者全員へ問いを出す
 * （例：「大切な人を失うなら、出会わなければよかったと思いますか」）。多数決で次のフェーズの攻撃が変わる。正解はなく、答えは記録されて
 * 最終決戦で使われる」）【補完】。白い大理石の長衣の像。顔のない白い面に、細い一本の線。背に壊れた環の欠片。両手で天秤を掲げる。
 * NULLが像を通して語る（です・ます。「！」を使わない）。
 *
 * <ul>
 *   <li>天秤の手（{@code palm}。通常攻撃。前の扇）・白い裁き（{@code verdict}。強攻撃。長い線）・誓いの輪（{@code ring}。範囲：
 *       まわりの輪〈{@code inner} から {@code range}〉）・静寂の鐘（{@code hush}。縛る：ひとり〈3人からは2人〉をロスト状態
 *       「静寂」の強さ1。清め・静寂払い・結び直し・時間でほどける）・追い問い（{@code chase}。条件：{@code far} より遠くに
 *       {@code seconds} 秒いる人の足もとに、問いの光が降る）</li>
 *   <li><b>天秤の問い</b>（{@code scales}。固有のギミック）：像が天秤を掲げ、東西の皿（階の定義の {@code boss_marks.pans}）が光る。
 *       予兆のあいだ崩せる構え（高い鈴。最大HPの {@code break}。崩すと {@code stagger} 秒ひざをつく）。予兆が終わったとき、皿に乗った
 *       人の数が釣り合っていれば（差が1まで）、だれも裁かれず、像は {@code sway} 秒ゆらぐ（受けるダメージ {@code sway_taken} 倍）。
 *       傾いていれば、重い方の皿の人と、どちらの皿にもいない人に、傾いた裁き（{@code judge}。いちばん強い一撃）。ひとりのときは、
 *       どちらかの皿に乗れば釣り合う（もう片方には、あなたの影が乗る）</li>
 *   <li><b>問い</b>（段階の変わり目。{@code question}）：像が浮かび、問いを出す（{@code seconds} 秒。その間、像は打たれない）。南北の
 *       答えの円（{@code boss_marks.answers}。北が「はい」、南が「いいえ」）のうち、自分の答えの円に立つ。どちらにも立たないのは
 *       「答えない」。多い方の答えで、次の段階の攻め方が変わる（同じ数なら、二つの攻め方が入れ替わる）。答えは
 *       {@link AnswerRecord} に残る（最終決戦で使う）</li>
 *   <li>第2段階（70〜40%）・問い1「大切な人を失うなら、出会わなければよかったと思いますか」：「はい」なら<b>隔ての型</b>
 *       （{@code apart}：みなをロスト状態「孤立」にし、そばに寄った人どうしを隔ての刃で打つ。散って戦う）。「いいえ」なら
 *       <b>分かちの型</b>（{@code thread}：ふたりずつ痛みの糸で結ぶ。結ばれた相手が打たれると、自分も分けて受ける。そばにいれば
 *       ふたりとも軽く、離れすぎると糸が切れる）</li>
 *   <li>第3段階（40%〜）・問い2「信じた人に裏切られても、もう一度、信じますか」：「信じる」なら<b>委ねの型</b>（{@code trust}：
 *       ひとりの足もとに委ねの印。印の中の人みなで一撃を分けて受ける）。「信じない」なら<b>疑いの型</b>（{@code doubt}：白い影を
 *       呼ぶ。影がいる間、像は受けるダメージが減り、みなは名前が見えなくなる〈名奪い〉）</li>
 * </ul>
 */
public class Inquirer extends AmemaruBoss {
    public static final List<String> SKILLS = List.of("palm", "verdict", "ring", "hush", "chase", "scales", "question", "apart", "thread",
            "trust", "doubt");
    /** 管理者のコマンドの確かめ用（問いを今すぐ締める・段階の型を決める）。 */
    public static final List<String> CHECKS = List.of("answer_yes", "answer_no", "answer_split");
    public static final String PANS = "pans";
    public static final String ANSWERS = "answers";
    /** 答えの記録の問いの名前（{@link AnswerRecord}）。 */
    public static final String Q_LOSE = "f18_lose";
    public static final String Q_TRUST = "f18_trust";
    private static final EntityDataAccessor<Byte> DATA_FLAGS = SynchedEntityData.defineId(Inquirer.class, EntityDataSerializers.BYTE);
    private static final int FLAG_RISEN = 1;
    private static final int FLAG_SCALES = 2;
    private static final int FLAG_CRACKED = 4;
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.84F, 0.42F), 1.4F);
    private static final DustParticleOptions WHITE = new DustParticleOptions(new Vector3f(0.95F, 0.96F, 1.0F), 1.2F);

    private enum Action { NONE, PALM, VERDICT, RING, HUSH, CHASE, SCALES, QUESTION, TRUST, STAGGER, RECOVER }

    private Action action = Action.NONE;
    private int timer;
    private float lockedYaw;
    @Nullable
    private Vec3 aim;
    private final List<Vec3> marks = new ArrayList<>();
    /** 第2段階・第3段階の攻め方（{@code apart}・{@code thread}・{@code sway}／{@code trust}・{@code doubt}・{@code sway}）。 */
    private String mode2 = "";
    private String mode3 = "";
    /** 揺らぎの型で、今どちらか（入れ替わる）。 */
    private boolean swayFlip;
    /** 今出している問い（1・2。0 なら出していない）。 */
    private int asking;
    private final Map<UUID, Integer> farTicks = new HashMap<>();
    /** 痛みの糸（ふたりずつ）と、離れている tick。 */
    private final List<UUID[]> threads = new ArrayList<>();
    private int threadTicks;
    private final Map<String, Integer> apartTicks = new HashMap<>();
    /** 隔ての光（孤立）の残り tick。 */
    private int apartLeft;
    /** ゆらぎ（天秤が釣り合った）の残り tick。 */
    private int swayLeft;
    private int scalesDone;
    private int scalesTilted;
    private int scalesBroken;
    private final Set<String> tips = new HashSet<>();
    /** ひと息おいて出す台詞（tick のあと）。 */
    @Nullable
    private String delayedLine;
    private int delayedLineTicks;
    @Nullable
    private List<ServerPlayer> testTargets;
    @Nullable
    private List<BlockPos> testPans;
    @Nullable
    private List<BlockPos> testAnswers;

    public Inquirer(EntityType<? extends Inquirer> type, Level level) {
        super(type, level, BossEvent.BossBarColor.YELLOW);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_FLAGS, (byte) 0);
    }

    @Override
    public String assetName() {
        return "inquirer";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_palm", "skill_verdict", "skill_ring", "skill_hush", "skill_chase", "skill_scales", "skill_question",
                "skill_apart", "skill_thread", "skill_trust", "skill_doubt", "stagger", "rise"};
    }

    private boolean flag(int f) {
        return (entityData.get(DATA_FLAGS) & f) != 0;
    }

    private void setFlag(int f, boolean on) {
        byte b = entityData.get(DATA_FLAGS);
        entityData.set(DATA_FLAGS, (byte) (on ? b | f : b & ~f));
    }

    /** 問いを出していて浮かんでいるか（クライアントでも読める）。 */
    public boolean risen() {
        return flag(FLAG_RISEN);
    }

    @Override
    public Map<String, Boolean> boneToggles() {
        return Map.of("scales_up", flag(FLAG_SCALES), "scales_down", !flag(FLAG_SCALES), "cracks", flag(FLAG_CRACKED));
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    public String mode2() {
        return mode2;
    }

    public String mode3() {
        return mode3;
    }

    public int asking() {
        return asking;
    }

    public int scalesDone() {
        return scalesDone;
    }

    public int scalesTilted() {
        return scalesTilted;
    }

    public int scalesBroken() {
        return scalesBroken;
    }

    // ---------------------------------------------------------------- 技の数値

    private EnemyDef.Skill skill(String name, double power, double windup, double cooldown, double range) {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(power, windup, cooldown, range, Map.of()) : def.skill(name, power, windup, cooldown, range);
    }

    private EnemyDef.Skill palmSkill() {
        return skill("palm", 1.1, 0.9, 3.0, 6.0);
    }

    private EnemyDef.Skill verdictSkill() {
        return skill("verdict", 1.6, 1.6, 11.0, 22.0);
    }

    private EnemyDef.Skill ringSkill() {
        return skill("ring", 1.4, 1.8, 16.0, 15.0);
    }

    private EnemyDef.Skill hushSkill() {
        return skill("hush", 0.5, 1.4, 20.0, 30.0);
    }

    private EnemyDef.Skill chaseSkill() {
        return skill("chase", 1.3, 1.4, 12.0, 40.0);
    }

    EnemyDef.Skill scalesSkill() {
        return skill("scales", 0.0, 5.0, 40.0, 5.5);
    }

    private EnemyDef.Skill judgeSkill() {
        return skill("judge", 2.6, 0.0, 0.0, 0.0);
    }

    private EnemyDef.Skill questionSkill() {
        return skill("question", 0.0, 15.0, 0.0, 5.5);
    }

    private EnemyDef.Skill apartSkill() {
        return skill("apart", 0.5, 1.2, 24.0, 4.0);
    }

    private EnemyDef.Skill threadSkill() {
        return skill("thread", 1.0, 1.2, 24.0, 16.0);
    }

    private EnemyDef.Skill trustSkill() {
        return skill("trust", 2.2, 4.0, 22.0, 3.0);
    }

    private EnemyDef.Skill doubtSkill() {
        return skill("doubt", 0.0, 1.4, 30.0, 0.0);
    }

    private int ticks(double seconds) {
        return (int) Math.round(seconds * 20.0);
    }

    private int cooldown(EnemyDef.Skill skill) {
        double scale = phase() >= 3 ? 0.85 : phase() == 2 ? 0.9 : 1.0;
        return (int) Math.round(skill.cooldownTicks() * scale * pace());
    }

    // ---------------------------------------------------------------- 人・場所

    List<ServerPlayer> targets(ServerLevel level) {
        List<ServerPlayer> list = new ArrayList<>();
        BossRoom room = room();
        if (room == null && testTargets != null) {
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

    /** 自動テスト：部屋のないときに、戦っている人・皿・答えの円とみなすもの（null で戻す）。 */
    public void testTargets(@Nullable List<ServerPlayer> players) {
        testTargets = players == null ? null : List.copyOf(players);
    }

    public void testMarks(@Nullable List<BlockPos> pans, @Nullable List<BlockPos> answers) {
        testPans = pans == null ? null : List.copyOf(pans);
        testAnswers = answers == null ? null : List.copyOf(answers);
    }

    private Vec3 center() {
        BossRoom room = room();
        return room == null ? position() : room.arenaCenter();
    }

    private double arenaRadius() {
        BossRoom room = room();
        return room == null ? 24.0 : room.def().arenaRadius();
    }

    private List<BlockPos> marks(String key, @Nullable List<BlockPos> test) {
        BossRoom room = room();
        if (room == null) {
            return test == null ? List.of() : test;
        }
        FloorDef def = room.floor();
        List<BlockPos> list = new ArrayList<>();
        for (BlockPos p : def.features().bossMarks(key)) {
            list.add(def.world(p));
        }
        return list;
    }

    /** 天秤の皿（世界の位置。西・東）。 */
    public List<BlockPos> pans() {
        return marks(PANS, testPans);
    }

    /** 答えの円（世界の位置。北〈はい〉・南〈いいえ〉）。 */
    public List<BlockPos> answers() {
        return marks(ANSWERS, testAnswers);
    }

    private void tipOnce(String key) {
        if (tips.add(key)) {
            tip("boss.amemaru.inquirer.tip." + key);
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

    /** その人（自動テストの人も。部屋のないときに渡された人から先に探す）。 */
    @Nullable
    private ServerPlayer playerById(ServerLevel level, UUID id) {
        if (testTargets != null) {
            for (ServerPlayer p : testTargets) {
                if (p.getUUID().equals(id)) {
                    return p;
                }
            }
        }
        return level.getServer().getPlayerList().getPlayer(id);
    }

    /** 自動テスト：人を打つ（痛みの糸を通して）。打った人の数（痛みの糸で結ばれた相手がいれば 2）。 */
    public int testHit(ServerPlayer player, double power) {
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        UUID partner = threadPartner(player.getUUID());
        ServerPlayer other = partner == null ? null : playerById(level, partner);
        hit(level, player, power);
        return other != null && other.isAlive() ? 2 : 1;
    }

    /** 人を打つ（痛みの糸で結ばれた相手も、分けて受ける）。打ったら true。 */
    private boolean hit(ServerLevel level, ServerPlayer player, double power) {
        UUID partner = threadPartner(player.getUUID());
        ServerPlayer other = partner == null ? null : playerById(level, partner);
        if (other == null || !other.isAlive()) {
            return EnemyCombat.strike(this, player, power, null);
        }
        EnemyDef.Skill t = threadSkill();
        boolean near = other.distanceTo(player) <= t.param("near", 8.0);
        double share = t.param("share", 0.6);
        boolean ok = EnemyCombat.strike(this, player, near ? power * share : power, null);
        EnemyCombat.strike(this, other, power * share, null);
        drawLine(level, player.position().add(0, 1.0, 0), other.position().add(0, 1.0, 0), WHITE, 10);
        return ok;
    }

    private void drawLine(ServerLevel level, Vec3 a, Vec3 b, DustParticleOptions dust, int steps) {
        for (int k = 0; k <= steps; k++) {
            Vec3 p = a.lerp(b, k / (double) steps);
            level.sendParticles(dust, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
        }
    }

    // ---------------------------------------------------------------- 段階

    @Override
    protected int phaseFor(double ratio) {
        if (ratio <= 0.4) {
            return 3;
        }
        return ratio <= 0.7 ? 2 : 1;
    }

    @Override
    public void onFightStarted(ServerLevel level, List<ServerPlayer> participants) {
        tips.clear();
        clearState(level);
        mode2 = "";
        mode3 = "";
        scalesDone = 0;
        scalesTilted = 0;
        scalesBroken = 0;
        farTicks.clear();
        setFlag(FLAG_RISEN | FLAG_SCALES | FLAG_CRACKED, false);
        startCooldown("verdict", ticks(verdictSkill().param("first", 6.0)));
        startCooldown("ring", ticks(ringSkill().param("first", 10.0)));
        startCooldown("hush", ticks(hushSkill().param("first", 14.0)));
        startCooldown("scales", ticks(scalesSkill().param("first", 18.0)));
        line("boss.amemaru.inquirer.line.start");
        tipOnce("scales");
    }

    @Override
    protected void onPhaseChanged(ServerLevel level, int from, int to) {
        if (to <= from) {
            return;
        }
        clearTelegraph();
        endStance();
        marks.clear();
        endThreads(level);
        apartLeft = 0;
        if (to == 3) {
            setFlag(FLAG_CRACKED, true);
        }
        startQuestion(level, to == 2 ? 1 : 2);
    }

    private void clearState(@Nullable ServerLevel level) {
        endStance();
        action = Action.NONE;
        timer = 0;
        aim = null;
        marks.clear();
        asking = 0;
        threads.clear();
        threadTicks = 0;
        apartTicks.clear();
        apartLeft = 0;
        swayLeft = 0;
        setFlag(FLAG_RISEN | FLAG_SCALES, false);
        setNoGravity(false);
        clearTelegraph();
        if (level != null) {
            showQuestion(level, "", List.of(), 0);
        }
    }

    @Override
    public void resetFight() {
        super.resetFight();
        ServerLevel level = level() instanceof ServerLevel l ? l : null;
        clearState(level);
        setStatus("", 0);
        mode2 = "";
        mode3 = "";
        setFlag(FLAG_CRACKED, false);
        if (level != null) {
            discardShadows(level);
        }
    }

    @Override
    public void onVictory(ServerLevel level, List<ServerPlayer> winners, boolean first) {
        line("boss.amemaru.inquirer.line.defeat");
        clearState(level);
        discardShadows(level);
    }

    /** 浮かんで問いを出している間・ゆらいでいる間・崩れている間で、受けるダメージが変わる。白い影がいる間は減る。 */
    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        if (action == Action.QUESTION) {
            return 0.0;
        }
        double m = 1.0;
        if (action == Action.STAGGER) {
            m *= scalesSkill().param("stagger_taken", 1.3);
        }
        if (swayLeft > 0) {
            m *= scalesSkill().param("sway_taken", 1.2);
        }
        if (level() instanceof ServerLevel level && shadowsAlive(level) > 0) {
            m *= doubtSkill().param("guard", 0.7);
        }
        return m;
    }

    // ---------------------------------------------------------------- 毎 tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive() && random.nextInt(3) == 0) {
                level().addParticle(risen() ? ParticleTypes.END_ROD : ParticleTypes.WHITE_ASH, getRandomX(1.2),
                        getY() + getBbHeight() * (0.4 + random.nextDouble() * 0.6), getRandomZ(1.2), 0.0, 0.01, 0.0);
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || !isAlive() || isRemoved()) {
            return;
        }
        BossRoom room = room();
        boolean fighting = room != null && room.fighting() || room == null && testTargets != null;
        if (!fighting) {
            if (action != Action.NONE || asking != 0) {
                clearState(level);
            }
            return;
        }
        if (tickCount % 20 == 0) {
            tickFar(level);
        }
        if (swayLeft > 0) {
            swayLeft--;
        }
        if (delayedLine != null && --delayedLineTicks <= 0) {
            line(delayedLine);
            delayedLine = null;
        }
        tickThreads(level);
        tickApart(level);
        if (tickCount % 10 == 0 && action != Action.SCALES && action != Action.QUESTION) {
            if (action == Action.STAGGER) {
                setStatus("stagger", (timer + 19) / 20);
            } else if (swayLeft > 0) {
                setStatus("sway", (swayLeft + 19) / 20);
            } else {
                setStatus("watch", phase());
            }
        }
        switch (action) {
            case NONE -> choose(level);
            case PALM -> tickPalm(level);
            case VERDICT -> tickVerdict(level);
            case RING -> tickRing(level);
            case HUSH -> tickHush(level);
            case CHASE -> tickChase(level);
            case SCALES -> tickScales(level);
            case QUESTION -> tickQuestion(level);
            case TRUST -> tickTrust(level);
            case STAGGER, RECOVER -> {
                getNavigation().stop();
                if (--timer <= 0) {
                    if (action == Action.STAGGER) {
                        playAction("rise");
                    }
                    action = Action.NONE;
                }
            }
        }
    }

    private void tickFar(ServerLevel level) {
        double far = chaseSkill().param("far", 20.0);
        Set<UUID> seen = new HashSet<>();
        for (ServerPlayer p : targets(level)) {
            seen.add(p.getUUID());
            if (p.distanceTo(this) > far) {
                farTicks.merge(p.getUUID(), 20, Integer::sum);
            } else {
                farTicks.remove(p.getUUID());
            }
        }
        farTicks.keySet().retainAll(seen);
    }

    /** 今の段階の、二つめの攻め方（揺らぎの型なら、入れ替わる）。 */
    private String mode() {
        String m = phase() >= 3 ? mode3 : phase() == 2 ? mode2 : "";
        if ("sway".equals(m)) {
            return phase() >= 3 ? (swayFlip ? "doubt" : "trust") : (swayFlip ? "thread" : "apart");
        }
        return m;
    }

    private void choose(ServerLevel level) {
        if (isBusy()) {
            return;
        }
        List<ServerPlayer> players = targets(level);
        if (players.isEmpty()) {
            return;
        }
        if (ready("scales") && pans().size() >= 2) {
            startScales(level);
            return;
        }
        String m = mode();
        if (phase() == 2 && ready("mode2")) {
            startCooldown("mode2", cooldown("apart".equals(m) ? apartSkill() : threadSkill()));
            swayFlip = !swayFlip;
            if ("apart".equals(m)) {
                startApart(level, players);
            } else if ("thread".equals(m)) {
                startThreads(level, players);
            }
            return;
        }
        if (phase() >= 3 && ready("mode3")) {
            startCooldown("mode3", cooldown("trust".equals(m) ? trustSkill() : doubtSkill()));
            swayFlip = !swayFlip;
            if ("trust".equals(m)) {
                startTrust(level, players);
            } else if ("doubt".equals(m)) {
                summonShadows(level, players);
            }
            return;
        }
        if (ready("chase")) {
            int need = ticks(chaseSkill().param("seconds", 8.0));
            for (ServerPlayer p : players) {
                if (farTicks.getOrDefault(p.getUUID(), 0) >= need) {
                    farTicks.remove(p.getUUID());
                    startChase(level, p);
                    return;
                }
            }
        }
        if (ready("hush")) {
            startHush(level, players);
            return;
        }
        ServerPlayer top = topThreat();
        if (top == null || !players.contains(top)) {
            top = players.get(random.nextInt(players.size()));
        }
        double distance = top.distanceTo(this) - getBbWidth() / 2.0;
        if (ready("ring") && distance <= ringSkill().range() + 4.0) {
            startRing(level);
            return;
        }
        if (ready("verdict") && distance <= verdictSkill().range()) {
            startVerdict(level, top);
            return;
        }
        if (ready("palm") && distance <= palmSkill().range()) {
            startPalm(level, top);
            return;
        }
        if (distance > palmSkill().range() - 1.0) {
            getNavigation().moveTo(top, phase() >= 3 ? 1.1 : 1.0);
        }
    }

    // ---- 天秤の手（通常）

    private void startPalm(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill s = palmSkill();
        action = Action.PALM;
        faceTowards(target.position());
        lockedYaw = getYRot();
        timer = Math.max(1, s.windupTicks());
        setBusy(timer + 8);
        getNavigation().stop();
        playAction("skill_palm");
        setTelegraph(TELEGRAPH_CONE, timer, lockedYaw, (float) (s.range() + getBbWidth() / 2.0), (float) s.param("angle", 75.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 1.6F, 0.8F);
    }

    private void tickPalm(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = palmSkill();
        impactFx("palm");
        clearTelegraph();
        double half = s.param("angle", 75.0) / 2.0;
        for (ServerPlayer p : targets(level)) {
            if (p.distanceTo(this) - getBbWidth() / 2.0 <= s.range() + 0.6 && inFront(p.position(), half) && Math.abs(p.getY() - getY()) < 4.0) {
                hit(level, p, s.power());
            }
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.2F, 1.4F);
        startCooldown("palm", cooldown(s));
        action = Action.RECOVER;
        timer = 6;
    }

    // ---- 白い裁き（強。長い線）

    private void startVerdict(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill s = verdictSkill();
        action = Action.VERDICT;
        faceTowards(target.position());
        lockedYaw = getYRot();
        timer = Math.max(16, s.windupTicks());
        setBusy(timer + 10);
        getNavigation().stop();
        playAction("skill_verdict");
        setTelegraph(TELEGRAPH_LINE, timer, lockedYaw, (float) s.range(), (float) s.param("width", 3.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.8F, 0.6F);
    }

    private void tickVerdict(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = verdictSkill();
        impactFx("verdict");
        clearTelegraph();
        Vec3 dir = Vec3.directionFromRotation(0.0F, lockedYaw);
        double half = s.param("width", 3.0) / 2.0 + 0.4;
        for (ServerPlayer p : targets(level)) {
            Vec3 rel = p.position().subtract(position());
            double along = rel.x * dir.x + rel.z * dir.z;
            double side = Math.abs(rel.x * dir.z - rel.z * dir.x);
            if (along >= -0.5 && along <= s.range() && side <= half && Math.abs(rel.y) < 4.0) {
                hit(level, p, s.power());
            }
        }
        for (int k = 2; k < (int) s.range(); k += 2) {
            Vec3 p = position().add(dir.scale(k));
            level.sendParticles(ParticleTypes.END_ROD, p.x, p.y + 1.2, p.z, 2, 0.2, 0.2, 0.2, 0.01);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 2.0F, 1.2F);
        startCooldown("verdict", cooldown(s));
        action = Action.RECOVER;
        timer = 10;
    }

    // ---- 誓いの輪（範囲）

    private void startRing(ServerLevel level) {
        EnemyDef.Skill s = ringSkill();
        action = Action.RING;
        timer = Math.max(16, s.windupTicks());
        setBusy(timer + 10);
        getNavigation().stop();
        playAction("skill_ring");
        double inner = s.param("inner", 6.0) + getBbWidth() / 2.0;
        double outer = s.range() + getBbWidth() / 2.0;
        GroundMarker.place(level, position(), (float) outer, timer);
        GroundMarker.place(level, position(), (float) inner, timer, GroundMarker.KIND_SAFE);
        cue(level, Cue.AREA);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 2.0F, 0.6F);
        tipOnce("ring");
    }

    private void tickRing(ServerLevel level) {
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = ringSkill();
        double inner = s.param("inner", 6.0) + getBbWidth() / 2.0;
        double outer = s.range() + getBbWidth() / 2.0;
        impactFx("ring", TELEGRAPH_CIRCLE, position(), getYRot(), (float) outer, (float) inner);
        for (ServerPlayer p : targets(level)) {
            double dx = p.getX() - getX();
            double dz = p.getZ() - getZ();
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d >= inner - 0.3 && d <= outer + 0.4 && Math.abs(p.getY() - getY()) < 4.0) {
                hit(level, p, s.power());
            }
        }
        for (int k = 0; k < 48; k++) {
            double a = Math.PI * 2.0 * k / 48.0;
            double r = (inner + outer) / 2.0;
            level.sendParticles(GOLD, getX() + Math.cos(a) * r, getY() + 0.6, getZ() + Math.sin(a) * r, 3, 0.6, 0.3, 0.6, 0.0);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 2.0F, 0.5F);
        startCooldown("ring", cooldown(s));
        action = Action.RECOVER;
        timer = 10;
    }

    // ---- 静寂の鐘（縛る）

    private void startHush(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill s = hushSkill();
        action = Action.HUSH;
        timer = Math.max(14, s.windupTicks());
        setBusy(timer + 6);
        getNavigation().stop();
        playAction("skill_hush");
        marks.clear();
        List<ServerPlayer> pool = new ArrayList<>(players);
        int n = players.size() >= 3 ? 2 : 1;
        float r = (float) s.param("radius", 2.4);
        for (int i = 0; i < n && !pool.isEmpty(); i++) {
            ServerPlayer p = pool.remove(random.nextInt(pool.size()));
            marks.add(p.position());
            GroundMarker.place(level, p.position(), r, timer, GroundMarker.KIND_SEVER);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.6F, 0.4F);
        tipOnce("hush");
    }

    private void tickHush(ServerLevel level) {
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = hushSkill();
        double r = s.param("radius", 2.4) + 0.4;
        int t = ticks(s.param("seconds", 8.0));
        for (ServerPlayer p : targets(level)) {
            for (Vec3 at : marks) {
                double dx = p.getX() - at.x;
                double dz = p.getZ() - at.z;
                if (dx * dx + dz * dz <= r * r && Math.abs(p.getY() - at.y) < 3.0) {
                    hit(level, p, s.power());
                    LostService.inflict(p, ModEffects.LOST_SILENCE.get(), t, 1);
                    break;
                }
            }
        }
        for (Vec3 at : marks) {
            level.sendParticles(WHITE, at.x, at.y + 0.8, at.z, 30, r * 0.4, 0.6, r * 0.4, 0.01);
        }
        marks.clear();
        startCooldown("hush", cooldown(s));
        action = Action.RECOVER;
        timer = 8;
    }

    // ---- 追い問い（条件）

    private void startChase(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill s = chaseSkill();
        action = Action.CHASE;
        aim = target.position();
        timer = Math.max(16, s.windupTicks());
        setBusy(timer + 6);
        playAction("skill_chase");
        GroundMarker.place(level, aim, (float) s.param("radius", 3.0), timer);
        level.playSound(null, aim.x, aim.y, aim.z, SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 1.6F, 1.6F);
        target.displayClientMessage(Component.translatable("boss.amemaru.inquirer.chase").withStyle(ChatFormatting.YELLOW), true);
        tipOnce("chase");
    }

    private void tickChase(ServerLevel level) {
        if (--timer > 0 || aim == null) {
            return;
        }
        EnemyDef.Skill s = chaseSkill();
        double r = s.param("radius", 3.0) + 0.4;
        impactFx("chase", TELEGRAPH_CIRCLE, aim, 0.0F, (float) r, 0.0F);
        for (ServerPlayer p : targets(level)) {
            double dx = p.getX() - aim.x;
            double dz = p.getZ() - aim.z;
            if (dx * dx + dz * dz <= r * r && Math.abs(p.getY() - aim.y) < 3.0) {
                hit(level, p, s.power());
            }
        }
        level.sendParticles(ParticleTypes.END_ROD, aim.x, aim.y + 1.0, aim.z, 40, r * 0.3, 2.0, r * 0.3, 0.05);
        aim = null;
        startCooldown("chase", cooldown(s));
        action = Action.RECOVER;
        timer = 6;
    }

    // ---- 天秤の問い（固有のギミック）

    /** 天秤の問いを始める（自動テストからも）。始めたら true。 */
    public boolean startScales(ServerLevel level) {
        List<BlockPos> pans = pans();
        if (pans.size() < 2) {
            return false;
        }
        EnemyDef.Skill s = scalesSkill();
        clearTelegraph();
        endStance();
        action = Action.SCALES;
        double windup = s.windup() * (alone() ? s.param("solo", 1.4) : 1.0) * (phase() >= 3 ? s.param("hurry", 0.85) : 1.0);
        timer = Math.max(60, ticks(windup));
        setBusy(timer + 12);
        getNavigation().stop();
        setFlag(FLAG_SCALES, true);
        float r = (float) s.range();
        GroundMarker.place(level, Vec3.atBottomCenterOf(pans.get(0)), r, timer, GroundMarker.KIND_NOTE + 2);
        GroundMarker.place(level, Vec3.atBottomCenterOf(pans.get(1)), r, timer, GroundMarker.KIND_NOTE);
        playAction("skill_scales");
        double need = getEnemyMaxHp() * s.param("break", 0.08) * (alone() ? 0.7 : 1.0);
        beginStance(level, timer, need);
        setStatus("scales", (timer + 19) / 20);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 2.0F, 0.7F);
        line("boss.amemaru.inquirer.line.scales");
        announce(alone() ? "boss.amemaru.inquirer.scales_solo" : "boss.amemaru.inquirer.scales", ChatFormatting.YELLOW);
        tipOnce("scales");
        return true;
    }

    private void tickScales(ServerLevel level) {
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        if (tickCount % 10 == 0) {
            setStatus("scales", (timer + 19) / 20);
            for (BlockPos p : pans()) {
                Vec3 c = Vec3.atBottomCenterOf(p);
                level.sendParticles(GOLD, c.x, c.y + 0.5, c.z, 6, 2.0, 0.2, 2.0, 0.0);
            }
        }
        int stance = tickStance();
        if (stance == STANCE_BROKEN) {
            scalesBroken++;
            endStance();
            setFlag(FLAG_SCALES, false);
            action = Action.STAGGER;
            timer = ticks(scalesSkill().param("stagger", 3.0));
            playAction("stagger");
            announce("boss.amemaru.inquirer.broken", ChatFormatting.AQUA, (timer + 19) / 20);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 2.0F, 0.6F);
            startCooldown("scales", cooldown(scalesSkill()));
            return;
        }
        if (--timer > 0) {
            return;
        }
        landScales(level, targets(level));
    }

    /**
     * 天秤が量る（自動テストからも）：皿ごとの人の数を数え、釣り合っていれば（差が1まで。ひとりならどちらかの皿に乗っていれば）、
     * だれも裁かれず像がゆらぐ。傾いていれば、重い方の皿の人と、どちらの皿にもいない人に、傾いた裁き。裁いた人の数。
     */
    public int landScales(ServerLevel level, List<ServerPlayer> players) {
        endStance();
        setFlag(FLAG_SCALES, false);
        EnemyDef.Skill s = scalesSkill();
        List<BlockPos> pans = pans();
        double r = s.range() + 0.4;
        List<ServerPlayer> west = new ArrayList<>();
        List<ServerPlayer> east = new ArrayList<>();
        List<ServerPlayer> off = new ArrayList<>();
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator()) {
                continue;
            }
            if (pans.size() >= 2 && onPan(p, pans.get(0), r)) {
                west.add(p);
            } else if (pans.size() >= 2 && onPan(p, pans.get(1), r)) {
                east.add(p);
            } else {
                off.add(p);
            }
        }
        boolean solo = alone();
        boolean balanced = solo ? off.isEmpty() : off.isEmpty() && Math.abs(west.size() - east.size()) <= 1;
        scalesDone++;
        startCooldown("scales", cooldown(s));
        action = Action.RECOVER;
        timer = 16;
        playAction("rise");
        if (balanced) {
            swayLeft = ticks(s.param("sway", 8.0));
            announce("boss.amemaru.inquirer.balanced", ChatFormatting.GREEN, (swayLeft + 19) / 20);
            line("boss.amemaru.inquirer.line.balanced");
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 2.0F, 1.2F);
            for (BlockPos p : pans) {
                Vec3 c = Vec3.atBottomCenterOf(p);
                level.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 1.0, c.z, 30, 2.0, 0.6, 2.0, 0.03);
            }
            return 0;
        }
        scalesTilted++;
        List<ServerPlayer> judged = new ArrayList<>(off);
        if (west.size() > east.size() + 1) {
            judged.addAll(west);
        } else if (east.size() > west.size() + 1) {
            judged.addAll(east);
        }
        EnemyDef.Skill j = judgeSkill();
        double power = j.power() * (solo ? j.param("solo", 0.75) : 1.0);
        for (ServerPlayer p : judged) {
            EnemyCombat.strike(this, p, power, null);
            level.sendParticles(WHITE, p.getX(), p.getY() + 1.0, p.getZ(), 30, 0.5, 1.0, 0.5, 0.03);
        }
        impactFx("judge", TELEGRAPH_CIRCLE, center(), 0.0F, (float) arenaRadius(), 0.0F);
        line("boss.amemaru.inquirer.line.tilted");
        announce("boss.amemaru.inquirer.tilted", ChatFormatting.RED, west.size(), east.size());
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2.0F, 0.5F);
        tipOnce("tilted");
        return judged.size();
    }

    private static boolean onPan(ServerPlayer p, BlockPos pan, double r) {
        Vec3 c = Vec3.atBottomCenterOf(pan);
        double dx = p.getX() - c.x;
        double dz = p.getZ() - c.z;
        return dx * dx + dz * dz <= r * r && Math.abs(p.getY() - c.y) < 3.0;
    }

    // ---- 問い（段階の変わり目）

    /** 問いを出す（1：失うなら出会わなければ・2：裏切られても信じるか。自動テストからも）。 */
    public void startQuestion(ServerLevel level, int which) {
        List<BlockPos> answers = answers();
        clearTelegraph();
        endStance();
        asking = which;
        action = Action.QUESTION;
        EnemyDef.Skill s = questionSkill();
        timer = Math.max(100, ticks(s.windup()));
        setBusy(timer + 20);
        getNavigation().stop();
        setFlag(FLAG_RISEN, true);
        setNoGravity(true);
        setDeltaMovement(0.0, 0.0, 0.0);
        playAction("skill_question");
        float r = (float) s.range();
        if (answers.size() >= 2) {
            GroundMarker.place(level, Vec3.atBottomCenterOf(answers.get(0)), r, timer, GroundMarker.KIND_NOTE + 2);
            GroundMarker.place(level, Vec3.atBottomCenterOf(answers.get(1)), r, timer, GroundMarker.KIND_NOTE + 1);
        }
        String key = which == 1 ? "boss.amemaru.inquirer.question.lose" : "boss.amemaru.inquirer.question.trust";
        line(key);
        showQuestion(level, Component.translatable(key).getString(), answers, timer / 20);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 2.0F, 0.6F);
        announce("boss.amemaru.inquirer.asking", ChatFormatting.GOLD);
        tipOnce("question");
    }

    private void showQuestion(ServerLevel level, String text, List<BlockPos> answers, int seconds) {
        BossRoom room = room();
        if (room == null) {
            return;
        }
        List<CompoundTag> choices = new ArrayList<>();
        if (!text.isEmpty() && answers.size() >= 2) {
            String[] labels = asking == 1 ? new String[]{"boss.amemaru.inquirer.answer.yes", "boss.amemaru.inquirer.answer.no"}
                    : new String[]{"boss.amemaru.inquirer.answer.trust", "boss.amemaru.inquirer.answer.doubt"};
            int[] colors = {0xF2C94C, 0x6CB8FF};
            for (int i = 0; i < 2; i++) {
                CompoundTag c = new CompoundTag();
                Vec3 at = Vec3.atBottomCenterOf(answers.get(i));
                c.putString("label", Component.translatable(labels[i]).getString());
                c.putDouble("x", at.x);
                c.putDouble("y", at.y);
                c.putDouble("z", at.z);
                c.putInt("color", colors[i]);
                choices.add(c);
            }
        }
        SanctumService.showQuestion(level.getServer(), room.floor(), text, choices, seconds);
    }

    private void tickQuestion(ServerLevel level) {
        getNavigation().stop();
        setDeltaMovement(0.0, Math.max(-0.02, Math.min(0.04, (center().y + 3.0 - getY()) * 0.05)), 0.0);
        if (tickCount % 10 == 0) {
            setStatus("question", (timer + 19) / 20);
            level.sendParticles(GOLD, getX(), getY() + getBbHeight() * 0.8, getZ(), 6, 1.0, 0.6, 1.0, 0.01);
        }
        if (--timer > 0) {
            return;
        }
        closeQuestion(level, targets(level));
    }

    /**
     * 問いを締める（自動テスト・管理者からも）：答えの円ごとに数え、多い方の答えで次の段階の攻め方を決める。答えを残す。
     * 多数決（{@code yes}・{@code no}・{@code split}・{@code silent}）。
     */
    public String closeQuestion(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill s = questionSkill();
        List<BlockPos> answers = answers();
        double r = s.range() + 0.4;
        Map<UUID, String> votes = new LinkedHashMap<>();
        int yes = 0;
        int no = 0;
        for (ServerPlayer p : players) {
            String a = AnswerRecord.SILENT;
            if (answers.size() >= 2 && onPan(p, answers.get(0), r)) {
                a = AnswerRecord.YES;
                yes++;
            } else if (answers.size() >= 2 && onPan(p, answers.get(1), r)) {
                a = AnswerRecord.NO;
                no++;
            }
            votes.put(p.getUUID(), a);
        }
        String verdict = yes > no ? AnswerRecord.YES : no > yes ? AnswerRecord.NO : yes + no == 0 ? AnswerRecord.SILENT : AnswerRecord.SPLIT;
        return settle(level, verdict, votes);
    }

    /** 問いの答えを決める（{@code verdict}：yes・no・split・silent）。次の段階の攻め方を決め、像を下ろす。 */
    private String settle(ServerLevel level, String verdict, Map<UUID, String> votes) {
        int which = asking == 0 ? (phase() >= 3 ? 2 : 1) : asking;
        AnswerRecord.get(level.getServer()).record(which == 1 ? Q_LOSE : Q_TRUST, votes, verdict);
        String mode = switch (verdict) {
            case AnswerRecord.YES -> which == 1 ? "apart" : "trust";
            case AnswerRecord.NO -> which == 1 ? "thread" : "doubt";
            default -> "sway";
        };
        if (which == 1) {
            mode2 = mode;
        } else {
            mode3 = mode;
        }
        swayFlip = false;
        String key = "boss.amemaru.inquirer.line." + (which == 1 ? "lose_" : "trust_") + verdict;
        line(key);
        announce("boss.amemaru.inquirer.mode." + mode + (which == 1 ? "2" : "3"), ChatFormatting.GOLD);
        if (which == 2) {
            // 18日目からは、NULLの結論（確定設定の5行目）を語る（ひと息おいて）
            delayedLine = "boss.amemaru.inquirer.line.conclusion";
            delayedLineTicks = 80;
        }
        asking = 0;
        setFlag(FLAG_RISEN, false);
        setNoGravity(false);
        showQuestion(level, "", List.of(), 0);
        action = Action.RECOVER;
        timer = 20;
        startCooldown(which == 1 ? "mode2" : "mode3", ticks(4.0));
        startCooldown("scales", Math.max(cooldownLeft("scales"), ticks(12.0)));
        tipOnce(mode + which);
        jp.amemaru.lostconnection.AmemaruMod.LOGGER.info("[amemaru] The inquirer's question {} was answered: {} ({} people)", which, verdict,
                votes.size());
        return verdict;
    }

    // ---- 隔ての型（第2段階・「はい」）

    private void startApart(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill s = apartSkill();
        apartLeft = ticks(s.param("seconds", 10.0));
        apartTicks.clear();
        playAction("skill_apart");
        int t = apartLeft;
        for (ServerPlayer p : players) {
            LostService.inflict(p, ModEffects.LOST_ISOLATION.get(), t);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2.0F, 0.6F);
        announce("boss.amemaru.inquirer.apart", ChatFormatting.WHITE, (t + 19) / 20);
        action = Action.RECOVER;
        timer = 10;
    }

    /** 隔ての光の間：そばに寄った人どうしを、隔ての刃で打つ（2秒ごと）。 */
    private void tickApart(ServerLevel level) {
        if (apartLeft <= 0) {
            return;
        }
        apartLeft--;
        if (apartLeft % 40 != 0) {
            return;
        }
        EnemyDef.Skill s = apartSkill();
        List<ServerPlayer> players = targets(level);
        double r = s.range();
        Set<ServerPlayer> cut = new HashSet<>();
        for (int i = 0; i < players.size(); i++) {
            for (int j = i + 1; j < players.size(); j++) {
                ServerPlayer a = players.get(i);
                ServerPlayer b = players.get(j);
                if (a.distanceTo(b) <= r) {
                    cut.add(a);
                    cut.add(b);
                    drawLine(level, a.position().add(0, 1.0, 0), b.position().add(0, 1.0, 0), WHITE, 8);
                }
            }
        }
        for (ServerPlayer p : cut) {
            EnemyCombat.strike(this, p, s.power(), null);
            p.displayClientMessage(Component.translatable("boss.amemaru.inquirer.apart_cut").withStyle(ChatFormatting.WHITE), true);
        }
    }

    // ---- 分かちの型（第2段階・「いいえ」）

    private void startThreads(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill s = threadSkill();
        threads.clear();
        apartTicks.clear();
        List<ServerPlayer> pool = new ArrayList<>(players);
        java.util.Collections.shuffle(pool, new java.util.Random(random.nextLong()));
        for (int i = 0; i + 1 < pool.size(); i += 2) {
            threads.add(new UUID[]{pool.get(i).getUUID(), pool.get(i + 1).getUUID()});
        }
        threadTicks = ticks(s.param("seconds", 14.0));
        playAction("skill_thread");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 2.0F, 0.6F);
        for (UUID[] t : threads) {
            ServerPlayer a = playerById(level, t[0]);
            ServerPlayer b = playerById(level, t[1]);
            if (a != null && b != null) {
                a.displayClientMessage(Component.translatable("boss.amemaru.inquirer.threaded", b.getDisplayName())
                        .withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD), true);
                b.displayClientMessage(Component.translatable("boss.amemaru.inquirer.threaded", a.getDisplayName())
                        .withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD), true);
                drawLine(level, a.position().add(0, 1.0, 0), b.position().add(0, 1.0, 0), WHITE, 24);
            }
        }
        if (threads.isEmpty()) {
            announce("boss.amemaru.inquirer.thread_alone", ChatFormatting.WHITE);
        }
        action = Action.RECOVER;
        timer = 10;
    }

    @Nullable
    private UUID threadPartner(UUID who) {
        if (threadTicks <= 0) {
            return null;
        }
        for (UUID[] t : threads) {
            if (t[0].equals(who)) {
                return t[1];
            }
            if (t[1].equals(who)) {
                return t[0];
            }
        }
        return null;
    }

    /** 自動テスト：痛みの糸を、決めたふたりに結ぶ。 */
    public void testThread(ServerPlayer a, ServerPlayer b) {
        threads.clear();
        threads.add(new UUID[]{a.getUUID(), b.getUUID()});
        threadTicks = ticks(threadSkill().param("seconds", 14.0));
    }

    public boolean threaded(ServerPlayer p) {
        return threadPartner(p.getUUID()) != null;
    }

    private void tickThreads(ServerLevel level) {
        if (threadTicks <= 0) {
            return;
        }
        if (--threadTicks <= 0) {
            endThreads(level);
            return;
        }
        EnemyDef.Skill s = threadSkill();
        List<UUID[]> snapped = new ArrayList<>();
        for (UUID[] t : threads) {
            ServerPlayer a = playerById(level, t[0]);
            ServerPlayer b = playerById(level, t[1]);
            if (a == null || b == null || !a.isAlive() || !b.isAlive()) {
                snapped.add(t);
                continue;
            }
            if (threadTicks % 5 == 0) {
                drawLine(level, a.position().add(0, 1.0, 0), b.position().add(0, 1.0, 0), WHITE, 8);
            }
            String key = t[0] + ":" + t[1];
            if (a.distanceTo(b) > s.range()) {
                int n = apartTicks.merge(key, 1, Integer::sum);
                if (n >= ticks(s.param("break_seconds", 2.0))) {
                    // 離れすぎて、糸が切れる：ふたりとも打たれ、ロスト状態「断線」
                    for (ServerPlayer p : List.of(a, b)) {
                        EnemyCombat.strike(this, p, s.power(), null);
                        LostService.inflict(p, ModEffects.LOST_SEVER.get(), ticks(s.param("sever", 6.0)));
                        p.displayClientMessage(Component.translatable("boss.amemaru.inquirer.thread_snap").withStyle(ChatFormatting.RED), true);
                    }
                    level.playSound(null, a.getX(), a.getY(), a.getZ(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.6F, 0.6F);
                    snapped.add(t);
                }
            } else {
                apartTicks.remove(key);
            }
        }
        threads.removeAll(snapped);
    }

    private void endThreads(@Nullable ServerLevel level) {
        threads.clear();
        threadTicks = 0;
        apartTicks.clear();
    }

    // ---- 委ねの型（第3段階・「信じる」）

    private void startTrust(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill s = trustSkill();
        action = Action.TRUST;
        timer = Math.max(40, ticks(s.windup() * (alone() ? 1.3 : 1.0)));
        setBusy(timer + 8);
        getNavigation().stop();
        playAction("skill_trust");
        marks.clear();
        List<ServerPlayer> pool = new ArrayList<>(players);
        int n = players.size() >= 4 ? 2 : 1;
        for (int i = 0; i < n && !pool.isEmpty(); i++) {
            ServerPlayer p = pool.remove(random.nextInt(pool.size()));
            marks.add(p.position());
            GroundMarker.place(level, p.position(), (float) s.range(), timer, GroundMarker.KIND_SHARE);
            p.displayClientMessage(Component.translatable("boss.amemaru.inquirer.trusted").withStyle(ChatFormatting.AQUA), true);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 2.0F, 1.0F);
    }

    private void tickTrust(ServerLevel level) {
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        landTrust(level, targets(level));
    }

    /** 委ねの印が決まる（印の中の人みなで、一撃を分けて受ける）。受けた人の数。 */
    public int landTrust(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill s = trustSkill();
        double r = s.range() + 0.4;
        int hit = 0;
        for (Vec3 at : marks) {
            List<ServerPlayer> in = new ArrayList<>();
            for (ServerPlayer p : players) {
                double dx = p.getX() - at.x;
                double dz = p.getZ() - at.z;
                if (dx * dx + dz * dz <= r * r && Math.abs(p.getY() - at.y) < 3.0 && p.isAlive()) {
                    in.add(p);
                }
            }
            impactFx("trust", TELEGRAPH_CIRCLE, at, 0.0F, (float) r, 0.0F);
            if (in.isEmpty()) {
                continue;
            }
            double each = s.power() * (alone() ? s.param("solo", 0.6) : 1.0) / in.size();
            for (ServerPlayer p : in) {
                hit(level, p, Math.max(s.param("min_share", 0.4), each));
                hit++;
            }
            if (in.size() >= 2) {
                announce("boss.amemaru.inquirer.shared", ChatFormatting.GREEN, in.size());
            }
            level.sendParticles(GOLD, at.x, at.y + 1.0, at.z, 40, 1.0, 0.8, 1.0, 0.03);
        }
        marks.clear();
        action = Action.RECOVER;
        timer = 10;
        return hit;
    }

    // ---- 疑いの型（第3段階・「信じない」）

    private int shadowsAlive(ServerLevel level) {
        AABB box = new AABB(center(), center()).inflate(arenaRadius() + 4.0, 12.0, arenaRadius() + 4.0);
        return level.getEntitiesOfClass(DoubtShadow.class, box, d -> d.isAlive() && d.isTransient()).size();
    }

    private void discardShadows(ServerLevel level) {
        AABB box = new AABB(center(), center()).inflate(arenaRadius() + 4.0, 12.0, arenaRadius() + 4.0);
        for (DoubtShadow d : level.getEntitiesOfClass(DoubtShadow.class, box, DoubtShadow::isTransient)) {
            d.discard();
        }
    }

    /** 白い影を呼ぶ（数は人数で。自動テストからも）。呼んだ数。 */
    public int summonShadows(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill s = doubtSkill();
        playAction("skill_doubt");
        int n = alone() ? (int) Math.round(s.param("solo_count", 1.0))
                : (int) Math.round(s.param("count", 2.0) + Math.max(0, players.size() - 2) / 2);
        n = Math.min(n, Math.max(0, (int) Math.round(s.param("max", 4.0)) - shadowsAlive(level)));
        int made = 0;
        Vec3 c = center();
        for (int i = 0; i < n; i++) {
            DoubtShadow shadow = ModEntities.DOUBT_SHADOW.get().create(level);
            if (shadow == null) {
                continue;
            }
            double a = random.nextDouble() * Math.PI * 2.0;
            double rr = Math.max(6.0, arenaRadius() * 0.35);
            Vec3 at = new Vec3(c.x + Math.cos(a) * rr, c.y, c.z + Math.sin(a) * rr);
            shadow.moveTo(at.x, at.y, at.z, random.nextFloat() * 360.0F, 0.0F);
            shadow.setTransient(true);
            shadow.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.MOB_SUMMONED, null, null);
            level.addFreshEntity(shadow);
            if (!players.isEmpty()) {
                shadow.setTarget(players.get(random.nextInt(players.size())));
            }
            level.sendParticles(WHITE, at.x, at.y + 1.0, at.z, 30, 0.5, 1.0, 0.5, 0.02);
            made++;
        }
        for (ServerPlayer p : players) {
            LostService.inflict(p, ModEffects.LOST_NAMELESS.get(), ticks(s.param("nameless", 10.0)));
        }
        announce("boss.amemaru.inquirer.doubt", ChatFormatting.WHITE, made);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.HOSTILE, 2.0F, 0.8F);
        action = Action.RECOVER;
        timer = 10;
        return made;
    }

    // ---------------------------------------------------------------- 管理者・自動テスト

    @Override
    public List<String> skillNames() {
        List<String> names = new ArrayList<>(SKILLS);
        names.addAll(CHECKS);
        return names;
    }

    @Override
    public boolean forceSkill(String name) {
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return false;
        }
        List<ServerPlayer> players = targets(level);
        ServerPlayer top = players.isEmpty() ? null : players.get(0);
        clearTelegraph();
        endStance();
        if (action != Action.QUESTION) {
            action = Action.NONE;
        }
        switch (name) {
            case "answer_yes", "answer_no", "answer_split" -> {
                if (asking == 0) {
                    asking = phase() >= 3 ? 2 : 1;
                }
                Map<UUID, String> votes = new LinkedHashMap<>();
                String v = name.substring("answer_".length());
                for (ServerPlayer p : players) {
                    votes.put(p.getUUID(), "split".equals(v) ? AnswerRecord.SILENT : v);
                }
                settle(level, v, votes);
                return true;
            }
            case "question" -> {
                startQuestion(level, phase() >= 3 ? 2 : 1);
                return true;
            }
            case "scales" -> {
                return startScales(level);
            }
            case "ring" -> {
                startRing(level);
                return true;
            }
            case "apart" -> {
                startApart(level, players);
                return true;
            }
            case "thread" -> {
                startThreads(level, players);
                return true;
            }
            case "trust" -> {
                startTrust(level, players);
                return true;
            }
            case "doubt" -> {
                summonShadows(level, players);
                return true;
            }
            case "hush" -> {
                startHush(level, players);
                return true;
            }
            default -> {
            }
        }
        if (top == null) {
            return false;
        }
        switch (name) {
            case "palm" -> startPalm(level, top);
            case "verdict" -> startVerdict(level, top);
            case "chase" -> startChase(level, top);
            default -> {
                return false;
            }
        }
        return true;
    }

    /** 全員を狙う技は、天秤・問い・崩れている間は出さない。 */
    @Override
    protected boolean partyAttackAllowed() {
        return action != Action.SCALES && action != Action.QUESTION && action != Action.STAGGER && action != Action.TRUST;
    }
}
