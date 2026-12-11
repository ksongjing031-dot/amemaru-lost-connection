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
import jp.amemaru.lostconnection.network.s2c.BossImpactS2C;
import jp.amemaru.lostconnection.network.s2c.StoryTextS2C;
import jp.amemaru.lostconnection.tower.finale.FinaleService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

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
 *
 * <p>12月9日のご要望「NULLの攻撃のレパートリーが少ない」「NULLの攻撃が避けやすい（もっと後半の攻撃などを用意する）」「NULLの攻撃が地味、
 * もっと攻撃のモーションやエフェクトを追加する」【補完】：技を3つの段（{@link #tier}）に分け、後半ほど避けにくい技を足す。</p>
 * <ul>
 *   <li>前半（はじめから）：上の技と、糸の雨（{@code thread_rain}：3度に分けて、みなの足もとへ上から糸が降る。降るたびに今いる所へ）・
 *       ほどけの環（{@code unravel}：内の円のあとに外の輪。輪が来たら内へ戻る）</li>
 *   <li>後半（共有HPが {@code late_ratio}〈50%〉を切ってから）：断ちの十字（{@code sever_cross}：コアの間を横切る十字のあと、斜めの十字）・
 *       追う白線（{@code line_chain}：いちばん遠い人を、白線が3度追う）。白い指は、返しの二度目（{@code finger_back}）がつく。
 *       ほどけの環は、外と内の順が入れ替わることがある</li>
 *   <li>終盤（30%を切ってから。段階4「最終断絶」も）：ひとりの印（{@code lone_mark}：印のついた人のまわりが、4秒後に弾ける。
 *       印のついた人は仲間から離れる）・零の格子（{@code zero_grid}：コアの間が市松の升目になり、片方の升が打たれ、すぐにもう一方）。
 *       断ちの白線は、三条になる（左右にもう2本）。大きな技と技の間も短くなる</li>
 *   <li>技は、いちばん長く使っていないものから順に選ぶ（同じ技ばかりにしない）。大きな技（全断絶・零化の波・零化の障壁）は、これまでどおり先</li>
 *   <li>予兆と演出は、浮かんでいる下の床（∅の紋）に出す。白い床でも見えるように、予兆は暗い影の上に濃い赤
 *       （{@link #whiteGround}）、演出は墨の黒と、切れた糸の紅と、光輪の金（クライアントの {@code NullFx}）</li>
 * </ul>
 *
 * <p>12月10日のご指示「アクセサリー、防具をしっかりと積んだ時に敵の攻撃がほとんど効かない。NULLやボスには防御貫通の攻撃などをつけて
 * しっかりとHPが削れるようにする」「NULLは今までとは違うハラハラするような戦いにする」【補完】：</p>
 * <ul>
 *   <li>守りを通る技：受ける人の防御の半分（{@code behavior.pierce}）を通り抜け、技の倍率 1 あたり最大HPの 7%（{@code hp_floor}）は
 *       必ず削る（{@link AmemaruBoss#strikeFloor}。防具と装飾品で減る分を使いきっても。構え・障壁などの技の守りは効く）</li>
 *   <li>零化（{@link ZeroRot}）：技に当たるたびに重なり、重なるほど NULL から受けるダメージが増え、受ける回復が減る</li>
 *   <li>零の刻（{@code zero_hour}。後半から）：時を数える間に、金の結び目がひとつずつほどけていく。数え終えたときに結び目の外にいる人は、
 *       最大HPの6割を打たれる（{@link #startZeroHour}）。その間も、ほかの技で打ってくる</li>
 * </ul>
 */
public class NullBody extends AmemaruBoss {
    public static final List<String> SKILLS = List.of("finger", "line", "rings", "all_sever", "zero_wave", "barrier",
            "thread_rain", "unravel", "sever_cross", "line_chain", "lone_mark", "zero_grid", "zero_hour");
    /** 12月9日：段ごとに選ぶ技（大きな技と白い指のほか）。前半から・後半から・終盤から【補完】。 */
    private static final List<String> PATTERNS_EARLY = List.of("line", "rings", "thread_rain", "unravel");
    private static final List<String> PATTERNS_LATE = List.of("sever_cross", "line_chain");
    private static final List<String> PATTERNS_END = List.of("lone_mark", "zero_grid");
    /** 12月10日：零の刻の間にも使う技（結び目へ走る人を、横から打つ。集まるのを邪魔する技・散らす技は使わない）【補完】。 */
    private static final List<String> PATTERNS_HOUR = List.of("line", "thread_rain", "line_chain");
    /** 白い床の上の、墨の粒（予兆と打った所。白い灰は白い床で見えない）。 */
    private static final DustParticleOptions INK_DUST = new DustParticleOptions(new Vector3f(0.10F, 0.08F, 0.12F), 1.6F);
    /** 切れた糸の紅の粒。 */
    private static final DustParticleOptions CUT_DUST = new DustParticleOptions(new Vector3f(0.86F, 0.10F, 0.19F), 1.2F);
    private static final EntityDataAccessor<Byte> DATA_FLAGS = SynchedEntityData.defineId(NullBody.class, EntityDataSerializers.BYTE);
    /** 零化の障壁を張っている。 */
    public static final int FLAG_BARRIER = 1;
    /** 戦いが止まっている（問いかけの間。段階3から）。 */
    public static final int FLAG_QUIET = 2;
    /** 核が見えている（段階4の終わりから。その19の2の2）。 */
    public static final int FLAG_CORE = 4;
    /** 浮かぶ高さ（∅の紋の上）。 */
    public static final double HOVER = 3.0;

    private enum Action { NONE, FINGER, LINE, RINGS, ALL_SEVER, ZERO_WAVE, THREAD_RAIN, UNRAVEL, SEVER_CROSS, LINE_CHAIN, LONE_MARK,
        ZERO_GRID, RECOVER }

    /** 糸の雨の、降りる糸（降りる所と、降りる時。{@link #clock} で数える）。 */
    private record Drop(Vec3 at, int land) {
    }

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
    // ---- 12月9日：増やした技【補完】
    /** 技の中の、何打ち目か（二度打つ技・三度打つ技）。 */
    private int step;
    /** 技を始めてからの tick（糸の雨）。 */
    private int clock;
    private final List<Drop> drops = new ArrayList<>();
    /** ほどけの環：外の輪から始めるか（後半は入れ替わることがある）。 */
    private boolean outFirst;
    /** 断ちの十字のはじめの向き。 */
    private float crossYaw;
    /** 追う白線が追う人。 */
    @Nullable
    private UUID chaseTarget;
    /** 断ちの白線が三条か（終盤）。 */
    private boolean triple;
    /** ひとりの印のついた人（エンティティの番号）。 */
    private final List<Integer> lone = new ArrayList<>();
    /** 零の格子のはじめの色の升（0 か 1）。 */
    private int gridParity;
    /** 技ごとの、最後に始めた tick（いちばん長く使っていない技から選ぶ）。 */
    private final Map<String, Integer> lastUsed = new HashMap<>();
    /** 次の技を選んでよい tick（技と技の間）。 */
    private int patternFree;
    /** 見せた段（段が上がったときに、声と演出）。 */
    private int tierSeen;
    /** 足もとの床の高さ（浮かんでいる下。予兆と演出を床に出す）と、調べた tick。 */
    private double floorY = Double.NaN;
    private int floorAt = -1000;
    // ---- 12月10日：零の刻【補完】
    /** 零の刻の結び目（結んだ所と、ほどける時。{@link #hourClock} で数える。最後まで残る結び目は {@link Integer#MAX_VALUE}）。 */
    public record Knot(Vec3 at, int untie) {
    }

    private final List<Knot> knots = new ArrayList<>();
    private final List<GroundMarker> knotMarkers = new ArrayList<>();
    /** 零の刻の長さ（tick。0 なら零の刻ではない）と、始めてからの tick。 */
    private int hourLength;
    private int hourClock;
    /** 零の刻のはじめの間を、もう決めたか（後半になってから）。 */
    private boolean hourArmed;
    /** 「零化」の知らせを、もう見せた人。 */
    private final Set<UUID> toldRot = new HashSet<>();
    /** コアの間の人がみな演出を見ていて、待っていた（見終えたら、技のはじめの間から）。 */
    private boolean waitedScene;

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
        return new String[]{"skill_finger", "skill_line", "skill_rings", "skill_all_sever", "skill_zero_wave", "skill_barrier", "skill_offer",
                "skill_finger_back", "skill_thread_rain", "skill_unravel", "skill_sever_cross", "skill_line_chain", "skill_lone_mark",
                "skill_zero_grid", "skill_zero_hour"};
    }

    /** 12月9日：コアの間の白い床の上で戦う（予兆を、暗い影の上に濃い赤で描く）。 */
    @Override
    public boolean whiteGround() {
        return true;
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
            resetMoves();
            endHour();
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
        List<ServerPlayer> list = everyone(level);
        // 12月10日：演出（ムービー）を見ている人は、技の相手にしない（全員が見ていれば、NULL は待つ）
        list.removeIf(jp.amemaru.lostconnection.story.SceneGuard::watching);
        return list;
    }

    /** コアの間の本隊（演出を見ている人も入れる。HPの帯を見せる相手）。 */
    private List<ServerPlayer> everyone(ServerLevel level) {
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
            if (isAlive() && random.nextInt(5) == 0) {
                // 12月9日：白い床と白い空でも見える、墨のような切れた糸の粒（すそから落ちる）
                level().addParticle(INK_DUST, getRandomX(1.2), getY() + random.nextDouble() * getBbHeight() * 0.3, getRandomZ(1.2),
                        0.0, -0.02, 0.0);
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
            setParticipants(fighting() || quiet() ? everyone(level) : List.of());
        }
        if (barrierLeft > 0 && --barrierLeft == 0) {
            setFlag(FLAG_BARRIER, false);
            setStatus("", 0);
        } else if (barrierLeft > 0 && barrierLeft % 20 == 0) {
            setStatus("barrier", barrierLeft / 20);
        }
        if (tickCount % 10 == 5) {
            severStatus(level);
        }
        if (!fighting()) {
            return;
        }
        List<ServerPlayer> players = targets(level);
        if (players.isEmpty()) {
            // 12月10日：コアの間の人がみな演出（降臨・最終断絶の場面）を見ている間は待ち、見終えたら、はじめの間から始め直す
            // （場面の間に技の間が過ぎて、見終えたとたんに大きな技が重なって来ないように）
            if (!everyone(level).isEmpty()) {
                waitedScene = true;
            }
            return;
        }
        if (waitedScene) {
            waitedScene = false;
            armCooldowns();
            setBusy(30);
        }
        if (!testing() && tickCount % 20 == 0) {
            say(level, "start");
            if (phase() >= 2) {
                say(level, "phase");
            }
        }
        // 12月9日：段が上がった（後半・終盤）：声と演出
        int tier = tier();
        if (tier > tierSeen) {
            int from = tierSeen;
            tierSeen = tier;
            if (from > 0 && !testing()) {
                onTierUp(level, tier);
            }
        }
        // 12月10日：零の刻は、ほかの技と並んで数える
        if (hourLength > 0) {
            tickHour(level);
        }
        ServerPlayer top = nearest(players);
        if (top != null && action == Action.NONE) {
            face(yawTo(top));
        }
        switch (action) {
            case FINGER -> tickFinger(level);
            case LINE -> tickLine(level);
            case RINGS -> tickRings(level);
            case ALL_SEVER -> tickAllSever(level);
            case ZERO_WAVE -> tickZeroWave(level);
            case THREAD_RAIN -> tickThreadRain(level);
            case UNRAVEL -> tickUnravel(level);
            case SEVER_CROSS -> tickSeverCross(level);
            case LINE_CHAIN -> tickLineChain(level);
            case LONE_MARK -> tickLoneMark(level);
            case ZERO_GRID -> tickZeroGrid(level);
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
        // 12月10日：後半になったら、零の刻のはじめの間を決める
        if (!hourArmed && tier() >= 2) {
            hourArmed = true;
            startCooldown("zero_hour", ticks(zeroHour().param("first", 8.0)));
        }
        boolean hour = hourLength > 0;
        if (!hour) {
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
            // 12月10日：零の刻（後半から）
            if (tier() >= 2 && ready("zero_hour") && !barrier() && startZeroHour(level, players)) {
                return;
            }
        }
        // 12月9日：段ごとの技を、いちばん長く使っていないものから（技と技の間をあけて）
        if (tickCount >= patternFree) {
            String pick = pickPattern(hour);
            if (pick != null && startPattern(level, pick, players)) {
                return;
            }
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
        resetMoves();
        action = Action.NONE;
        ServerPlayer top = nearest(players);
        return switch (name) {
            case "finger" -> top != null && startFinger(level, top);
            case "all_sever" -> startAllSever(level);
            case "zero_wave" -> startZeroWave(level);
            case "barrier" -> startBarrier(level);
            case "zero_hour" -> startZeroHour(level, players);
            default -> startPattern(level, name, players);
        };
    }

    /** 技の途中の数を、みな戻す（決戦の間・管理者が技を出させる前）。 */
    private void resetMoves() {
        step = 0;
        clock = 0;
        drops.clear();
        lone.clear();
        triple = false;
        chaseTarget = null;
    }

    /**
     * 12月9日：技の段【補完】。1：はじめから（前半）・2：共有HPが {@code late_ratio}（50%）を切ってから（後半）・3：30%を切ってから
     * （終盤。HPの帯の段階2と同じ。段階4「最終断絶」の間も）。段が上がるほど、避けにくい技を使う。
     */
    public int tier() {
        if (phase() >= 2 || level() instanceof ServerLevel level && !testing() && FinaleService.severance(level.getServer())) {
            return 3;
        }
        EnemyDef def = def();
        double late = def == null ? 0.5 : def.behavior("late_ratio", 0.5);
        return getEnemyHp() <= getEnemyMaxHp() * late + 1.0E-6 ? 2 : 1;
    }

    /** 段が上がった（後半・終盤。声と、∅の紋の演出）。 */
    private void onTierUp(ServerLevel level, int tier) {
        if (tier == 2) {
            say(level, "late");
            announce("boss.amemaru.null_body.tier_late", ChatFormatting.GRAY);
        }
        fx("tier", TELEGRAPH_NONE, floorPos(), getYRot(), tier, 0.0F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 2.0F, 0.5F);
    }

    /** 今の段で選んでよい技。 */
    private static List<String> patternsFor(int tier) {
        List<String> out = new ArrayList<>(PATTERNS_EARLY);
        if (tier >= 2) {
            out.addAll(PATTERNS_LATE);
        }
        if (tier >= 3) {
            out.addAll(PATTERNS_END);
        }
        return out;
    }

    /** 使える技のうち、いちばん長く使っていない技（まだ使っていない技は、並びの順に先）。なければ null。 */
    @Nullable
    private String pickPattern(boolean hour) {
        String best = null;
        int bestAt = Integer.MAX_VALUE;
        for (String name : patternsFor(tier())) {
            if (!ready(name) || hour && !PATTERNS_HOUR.contains(name)) {
                continue;
            }
            int at = lastUsed.getOrDefault(name, Integer.MIN_VALUE);
            if (best == null || at < bestAt) {
                best = name;
                bestAt = at;
            }
        }
        return best;
    }

    /** 段ごとの技を始める（出せたら true）。 */
    private boolean startPattern(ServerLevel level, String name, List<ServerPlayer> players) {
        boolean started = switch (name) {
            case "line" -> startLine(level, players);
            case "rings" -> startRings(level, players);
            case "thread_rain" -> startThreadRain(level);
            case "unravel" -> startUnravel(level);
            case "sever_cross" -> startSeverCross(level, players);
            case "line_chain" -> startLineChain(level, players);
            case "lone_mark" -> startLoneMark(level, players);
            case "zero_grid" -> startZeroGrid(level);
            default -> false;
        };
        if (started) {
            lastUsed.put(name, tickCount);
        }
        return started;
    }

    /** 段ごとの技が終わった：次まで待つ時間・休み・技と技の間（段が上がるほど短い）。 */
    private void finishPattern(String name, EnemyDef.Skill s, int rest) {
        startCooldown(name, cooldown(s));
        recover(rest);
        patternFree = tickCount + rest + patternGap();
    }

    /** 技と技の間（tick）。前半 {@code pattern_gap}・後半 {@code pattern_gap_late}・終盤 {@code pattern_gap_end}（秒）。 */
    private int patternGap() {
        EnemyDef def = def();
        int tier = tier();
        String key = tier >= 3 ? "pattern_gap_end" : tier == 2 ? "pattern_gap_late" : "pattern_gap";
        double fallback = tier >= 3 ? 0.6 : tier == 2 ? 1.0 : 1.5;
        double seconds = def == null ? fallback : def.behavior(key, fallback);
        return Math.max(0, (int) Math.round(seconds * 20.0 * pace()));
    }

    /** 技のはじめの間（出たばかりで、大きな技を出さない）。 */
    public void armCooldowns() {
        startCooldown("all_sever", ticks(skill("all_sever", 0.0, 3.0, 55.0, 0.0).param("first", 25.0)));
        startCooldown("zero_wave", ticks(skill("zero_wave", 1.2, 4.0, 45.0, 0.0).param("first", 15.0)));
        startCooldown("barrier", ticks(skill("barrier", 0.0, 0.0, 50.0, 0.0).param("first", 35.0)));
        startCooldown("line", ticks(skill("line", 1.8, 1.6, 11.0, 26.0).param("first", 6.0)));
        startCooldown("rings", ticks(skill("rings", 1.4, 2.0, 14.0, 2.8).param("first", 10.0)));
        // 12月9日：増やした技（後半・終盤の技は、段が上がってから使えるので、はじめの間はない）
        startCooldown("thread_rain", ticks(threadRain().param("first", 8.0)));
        startCooldown("unravel", ticks(unravel().param("first", 12.0)));
        // 12月10日：零の刻（後半から。後半になっていれば、少し待つ。前半なら、後半になったときに決める）
        hourArmed = tier() >= 2;
        if (hourArmed) {
            startCooldown("zero_hour", ticks(zeroHour().param("first", 8.0)));
        }
    }

    // ---------------------------------------------------------------- 技

    private boolean startFinger(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill s = skill("finger", 1.3, 1.0, 3.0, 7.0);
        lockedYaw = yawTo(target);
        action = Action.FINGER;
        step = 0;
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
        double angle = step == 0 ? s.param("angle", 70.0) : s.param("back_angle", 110.0);
        landCone(level, lockedYaw, reach, angle, s.power());
        fx(step == 0 ? "finger" : "finger_back", TELEGRAPH_CONE, floorPos(), lockedYaw, (float) reach, (float) angle);
        clearTelegraph();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.4F, step == 0 ? 0.6F : 0.8F);
        // 12月9日：後半からは、返しの二度目（いちばん近い人の方へ、広い扇。短い溜め）
        if (step == 0 && tier() >= 2) {
            ServerPlayer top = nearest(targets(level));
            if (top != null) {
                step = 1;
                lockedYaw = yawTo(top);
                face(lockedYaw);
                timer = Math.max(8, ticks(s.param("back_windup", 0.6)));
                setTelegraph(TELEGRAPH_CONE, timer, lockedYaw, (float) reach, (float) s.param("back_angle", 110.0));
                playAction("skill_finger_back");
                return;
            }
        }
        step = 0;
        startCooldown("finger", cooldown(s));
        recover(8);
    }

    /** 前の扇（向き {@code yaw}・半径 {@code reach}・開き {@code angle} 度）の中の人を打つ。打った人の数。 */
    private int landCone(ServerLevel level, float yaw, double reach, double angle, double power) {
        double half = Math.toRadians(angle / 2.0);
        double fx = -Math.sin(Math.toRadians(yaw));
        double fz = Math.cos(Math.toRadians(yaw));
        int hit = 0;
        for (ServerPlayer p : targets(level)) {
            double dx = p.getX() - getX();
            double dz = p.getZ() - getZ();
            double d = Math.hypot(dx, dz);
            if (d <= reach && (d < 1.0 || Math.acos(Math.max(-1.0, Math.min(1.0, (dx * fx + dz * fz) / d))) <= half)) {
                EnemyCombat.strike(this, p, power, null);
                hit++;
            }
        }
        return hit;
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
        face(lockedYaw);
        action = Action.LINE;
        timer = Math.max(16, s.windupTicks());
        setTelegraph(TELEGRAPH_LINE, timer, lockedYaw, (float) s.range(), (float) s.param("width", 2.5));
        playAction("skill_line");
        // 12月9日：終盤は三条（左右に、もう2本の白線）
        triple = tier() >= 3;
        if (triple) {
            float side = (float) s.param("side_angle", 25.0);
            for (float off : new float[]{-side, side}) {
                GroundMarker.placeLane(level, floorPos(), lockedYaw + off, (float) s.range(), (float) s.param("width", 2.5), timer, true);
            }
            setCast("line_triple", timer + 10);
            announce("boss.amemaru.null_body.line_triple", ChatFormatting.RED);
        } else {
            announce("boss.amemaru.null_body.line", ChatFormatting.RED);
        }
        fx("line_cast", TELEGRAPH_LINE, floorPos(), lockedYaw, (float) s.range(), timer);
        return true;
    }

    private void tickLine(ServerLevel level) {
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = skill("line", 1.8, 1.6, 11.0, 26.0);
        double halfWidth = s.param("width", 2.5) / 2.0 + 0.4;
        float side = (float) s.param("side_angle", 25.0);
        float[] yaws = triple ? new float[]{lockedYaw - side, lockedYaw, lockedYaw + side} : new float[]{lockedYaw};
        Set<ServerPlayer> hit = new HashSet<>();
        for (float yaw : yaws) {
            for (ServerPlayer p : targets(level)) {
                if (onLine(p.getX() - getX(), p.getZ() - getZ(), yaw, s.range(), halfWidth)) {
                    hit.add(p);
                }
            }
            fx("line", TELEGRAPH_LINE, floorPos(), yaw, (float) s.range(), (float) s.param("width", 2.5));
        }
        for (ServerPlayer p : hit) {
            EnemyCombat.strike(this, p, s.power(), null);
        }
        clearTelegraph();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.HOSTILE, 1.6F, 0.7F);
        triple = false;
        finishPattern("line", s, 12);
    }

    /** 線の上か（NULL から {@code yaw} の向きへ、長さ {@code length}・幅の半分 {@code half}。NULL の少し後ろも含む）。 */
    public static boolean onLine(double dx, double dz, float yaw, double length, double half) {
        double r = Math.toRadians(yaw);
        double fx = -Math.sin(r);
        double fz = Math.cos(r);
        double along = dx * fx + dz * fz;
        double side = Math.abs(dx * fz - dz * fx);
        return along >= -1.0 && along <= length && side <= half;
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
            GroundMarker.place(level, at, (float) s.range(), timer, GroundMarker.KIND_DANGER, true);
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
        finishPattern("rings", s, 10);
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
        // 12月9日：白い床でも見える、墨の粒と演出（灰の輪が閉じる）
        level.sendParticles(INK_DUST, at.x, at.y + 0.3, at.z, 16, s.range() * 0.45, 0.1, s.range() * 0.45, 0.0);
        fx("rings", TELEGRAPH_CIRCLE, at, 0.0F, (float) s.range(), 0.0F);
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
        fx("all_sever_cast", TELEGRAPH_NONE, floorPos(), getYRot(), (float) hallReach(), timer);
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
        fx("all_sever", TELEGRAPH_NONE, floorPos(), getYRot(), (float) hallReach(), 0.0F);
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
        fx("zero_wave_cast", TELEGRAPH_NONE, floorPos(), getYRot(), radius, timer);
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
        fx("zero_wave", TELEGRAPH_CIRCLE, floorPos(), getYRot(), (float) hallReach(), 0.0F);
        clearTelegraph();
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + getBbHeight() * 0.5, getZ(), 160, 8.0, 2.0, 8.0, 0.2);
        level.sendParticles(INK_DUST, getX(), floorPos().y + 0.4, getZ(), 120, 10.0, 0.3, 10.0, 0.0);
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
        fx("barrier", TELEGRAPH_NONE, floorPos(), getYRot(), seconds, 0.0F);
        startCooldown("barrier", cooldown(s) + barrierLeft);
        return true;
    }

    // ---------------------------------------------------------------- 12月9日：増やした技【補完】

    private EnemyDef.Skill threadRain() {
        return skill("thread_rain", 0.9, 1.1, 16.0, 2.2);
    }

    private EnemyDef.Skill unravel() {
        return skill("unravel", 1.4, 2.0, 18.0, 8.0);
    }

    private EnemyDef.Skill severCross() {
        return skill("sever_cross", 1.6, 1.6, 20.0, 40.0);
    }

    private EnemyDef.Skill lineChain() {
        return skill("line_chain", 1.4, 1.2, 17.0, 30.0);
    }

    private EnemyDef.Skill loneMark() {
        return skill("lone_mark", 1.6, 4.0, 24.0, 5.0);
    }

    private EnemyDef.Skill zeroGrid() {
        return skill("zero_grid", 1.8, 2.4, 30.0, 6.0);
    }

    /**
     * 糸の雨（前半から）：袖の先の切れた糸を高く放り、何度かに分けて（{@code volleys}・{@code gap} 秒ごと）、コアの間の人みなの足もとへ
     * 上から糸が降る（{@code max} 人まで）。印は降るたびに今いる所へ出るので、止まらずに動く。
     */
    private boolean startThreadRain(ServerLevel level) {
        action = Action.THREAD_RAIN;
        step = 0;
        clock = 0;
        drops.clear();
        playAction("skill_thread_rain");
        say(level, "thread_rain");
        announce("boss.amemaru.null_body.thread_rain", ChatFormatting.RED);
        fx("thread_rain_cast", TELEGRAPH_NONE, floorPos(), getYRot(), 0.0F, 0.0F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, SoundSource.HOSTILE, 1.4F, 1.2F);
        return true;
    }

    private void tickThreadRain(ServerLevel level) {
        EnemyDef.Skill s = threadRain();
        int volleys = Math.max(1, (int) Math.round(s.param("volleys", 3.0)));
        int gap = Math.max(4, ticks(s.param("gap", 0.7)));
        int windup = Math.max(12, s.windupTicks());
        if (step < volleys && clock >= step * gap) {
            int max = Math.max(1, (int) Math.round(s.param("max", 10.0)));
            List<ServerPlayer> players = targets(level);
            for (int i = 0; i < Math.min(max, players.size()); i++) {
                Vec3 at = players.get(i).position();
                drops.add(new Drop(at, clock + windup));
                GroundMarker.place(level, at, (float) s.range(), windup, GroundMarker.KIND_DANGER, true);
                fx("thread_fall", TELEGRAPH_NONE, at, 0.0F, (float) s.range(), windup);
            }
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.6F, 0.6F + 0.2F * step);
            step++;
        }
        for (Iterator<Drop> it = drops.iterator(); it.hasNext(); ) {
            Drop d = it.next();
            if (clock >= d.land()) {
                landThread(level, d.at(), targets(level), s);
                it.remove();
            }
        }
        clock++;
        if (step >= volleys && drops.isEmpty()) {
            finishPattern("thread_rain", s, 10);
        }
    }

    /** 糸がひとつ降りる：印（半径 {@code range}）の中の人を打つ。中にいた人の数。 */
    public int landThread(ServerLevel level, Vec3 at, List<? extends ServerPlayer> among, EnemyDef.Skill s) {
        int hit = 0;
        for (ServerPlayer p : among) {
            if (p.isAlive() && !p.isSpectator() && Math.hypot(p.getX() - at.x, p.getZ() - at.z) <= s.range() + 0.3
                    && Math.abs(p.getY() - at.y) < 3.0) {
                EnemyCombat.strike(this, p, s.power(), null);
                hit++;
            }
        }
        fx("thread_rain", TELEGRAPH_CIRCLE, at, 0.0F, (float) s.range(), 0.0F);
        level.sendParticles(INK_DUST, at.x, at.y + 0.3, at.z, 10, s.range() * 0.4, 0.1, s.range() * 0.4, 0.0);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 0.6F, 1.5F);
        return hit;
    }

    /**
     * ほどけの環（前半から）：体に巻いた糸を、内へ、外へほどく。はじめに内の円（半径 {@code range}）、すぐに外の輪（内の円の外から、
     * コアの間のふちまで）。輪が来たら内へ戻る。後半からは、外の輪から始まることもある。
     */
    private boolean startUnravel(ServerLevel level) {
        EnemyDef.Skill s = unravel();
        action = Action.UNRAVEL;
        step = 0;
        outFirst = tier() >= 2 && random.nextBoolean();
        timer = Math.max(20, s.windupTicks());
        telegraphUnravel(s, outFirst, timer);
        playAction("skill_unravel");
        say(level, "unravel");
        announce(outFirst ? "boss.amemaru.null_body.unravel_out" : "boss.amemaru.null_body.unravel", ChatFormatting.RED);
        fx("unravel_cast", TELEGRAPH_NONE, floorPos(), getYRot(), (float) s.range(), timer);
        return true;
    }

    /** ほどけの環の予兆（外の輪の内のふちは、打たれる所のふちにそろえる）。 */
    private void telegraphUnravel(EnemyDef.Skill s, boolean outer, int ticks) {
        float inner = (float) s.range();
        if (outer) {
            setTelegraph(TELEGRAPH_DONUT, ticks, getYRot(), (float) hallReach(), inner + 0.3F);
        } else {
            setTelegraph(TELEGRAPH_CIRCLE, ticks, getYRot(), inner);
        }
    }

    private void tickUnravel(ServerLevel level) {
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = unravel();
        boolean outer = step == 0 ? outFirst : !outFirst;
        landUnravel(level, outer, targets(level), s);
        clearTelegraph();
        if (step == 0) {
            step = 1;
            timer = Math.max(12, ticks(s.param("second", 1.5)));
            telegraphUnravel(s, !outFirst, timer);
            return;
        }
        finishPattern("unravel", s, 12);
    }

    /** ほどけの環の一打ち：{@code outer} なら外の輪、そうでなければ内の円の中の人を打つ。打った人の数。 */
    public int landUnravel(ServerLevel level, boolean outer, List<? extends ServerPlayer> among, EnemyDef.Skill s) {
        double inner = s.range();
        double reach = hallReach();
        int hit = 0;
        for (ServerPlayer p : among) {
            if (!p.isAlive() || p.isSpectator()) {
                continue;
            }
            double d = Math.hypot(p.getX() - getX(), p.getZ() - getZ());
            if (outer ? d > inner + 0.3 && d <= reach + 0.8 : d <= inner + 0.3) {
                EnemyCombat.strike(this, p, s.power(), null);
                hit++;
            }
        }
        fx(outer ? "unravel_out" : "unravel_in", outer ? TELEGRAPH_DONUT : TELEGRAPH_CIRCLE, floorPos(), getYRot(),
                (float) (outer ? reach : inner), (float) inner);
        if (outer) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_RIPTIDE_2, SoundSource.HOSTILE, 1.8F, 0.6F);
        } else {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.8F, 0.4F);
        }
        return hit;
    }

    /**
     * 断ちの十字（後半から）：いちばん近い人の方と、それに直角の向きに、コアの間を横切る2本の白線（十字）。すぐに斜めの十字
     * （{@code second} 秒）。線と線の間へ動く。
     */
    private boolean startSeverCross(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill s = severCross();
        ServerPlayer top = nearest(players);
        crossYaw = top == null ? getYRot() : yawTo(top);
        face(crossYaw);
        action = Action.SEVER_CROSS;
        step = 0;
        timer = Math.max(16, s.windupTicks());
        placeCross(level, s, crossYaw, timer);
        playAction("skill_sever_cross");
        say(level, "sever_cross");
        announce("boss.amemaru.null_body.sever_cross", ChatFormatting.RED);
        fx("sever_cross_cast", TELEGRAPH_NONE, floorPos(), crossYaw, (float) crossReach(s), timer);
        return true;
    }

    /** 十字の線の長さ（真ん中から片がわ。コアの間のふちまで）。 */
    private double crossReach(EnemyDef.Skill s) {
        return Math.min(s.range(), hallReach());
    }

    /**
     * 十字の予兆（コアの間を横切る、白い床の上の帯）。真ん中から4方向へ、ふちまでの帯を4本（明るい線が、NULL の足もとから外へ
     * 進む。印は NULL の足もとに置く）。
     */
    private void placeCross(ServerLevel level, EnemyDef.Skill s, float yaw, int ticks) {
        double reach = crossReach(s);
        float width = (float) s.param("width", 3.0);
        Vec3 center = floorPos();
        for (int k = 0; k < 4; k++) {
            GroundMarker.placeLane(level, center, yaw + k * 90.0F, (float) reach, width, ticks, true);
        }
    }

    private void tickSeverCross(ServerLevel level) {
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = severCross();
        landCross(level, crossYaw + (step == 0 ? 0.0F : 45.0F), targets(level), s);
        if (step == 0) {
            step = 1;
            timer = Math.max(10, ticks(s.param("second", 1.1)));
            placeCross(level, s, crossYaw + 45.0F, timer);
            return;
        }
        finishPattern("sever_cross", s, 12);
    }

    /** 断ちの十字の一打ち（{@code yaw} の向きと、それに直角の向きの2本の線の上の人を打つ）。打った人の数。 */
    public int landCross(ServerLevel level, float yaw, List<? extends ServerPlayer> among, EnemyDef.Skill s) {
        double reach = crossReach(s);
        double half = s.param("width", 3.0) / 2.0 + 0.3;
        int hit = 0;
        for (ServerPlayer p : among) {
            if (p.isAlive() && !p.isSpectator() && onCross(p.getX() - getX(), p.getZ() - getZ(), yaw, reach, half)) {
                EnemyCombat.strike(this, p, s.power(), null);
                hit++;
            }
        }
        fx("sever_cross", TELEGRAPH_LINE, floorPos(), yaw, (float) reach, (float) s.param("width", 3.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.HOSTILE, 1.8F, 0.9F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.4F, 1.2F);
        return hit;
    }

    /** 十字の上か（{@code yaw} の線か、それに直角の線。幅の半分 {@code half}・長さは真ん中から両がわへ {@code reach}）。 */
    public static boolean onCross(double dx, double dz, float yaw, double reach, double half) {
        for (int k = 0; k < 2; k++) {
            double r = Math.toRadians(yaw + k * 90.0);
            double fx = -Math.sin(r);
            double fz = Math.cos(r);
            double along = dx * fx + dz * fz;
            double side = Math.abs(dx * fz - dz * fx);
            if (Math.abs(along) <= reach && side <= half) {
                return true;
            }
        }
        return false;
    }

    /** 追う白線（後半から）：いちばん遠い人を、白線が {@code count} 度追う（2度目からは {@code next} 秒の溜めで、今いる所へ向け直す）。 */
    private boolean startLineChain(ServerLevel level, List<ServerPlayer> players) {
        ServerPlayer far = farthest(players);
        if (far == null) {
            return false;
        }
        EnemyDef.Skill s = lineChain();
        chaseTarget = far.getUUID();
        action = Action.LINE_CHAIN;
        step = 0;
        timer = Math.max(14, s.windupTicks());
        aimChain(far, s, timer);
        playAction("skill_line_chain");
        announce("boss.amemaru.null_body.line_chain", ChatFormatting.RED);
        far.displayClientMessage(Component.translatable("boss.amemaru.null_body.line_chain_you").withStyle(ChatFormatting.RED), true);
        return true;
    }

    private double chainLength(EnemyDef.Skill s) {
        return Math.min(s.range(), hallReach());
    }

    private void aimChain(ServerPlayer target, EnemyDef.Skill s, int ticks) {
        lockedYaw = yawTo(target);
        face(lockedYaw);
        setTelegraph(TELEGRAPH_LINE, ticks, lockedYaw, (float) chainLength(s), (float) s.param("width", 2.5));
    }

    private void tickLineChain(ServerLevel level) {
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = lineChain();
        double half = s.param("width", 2.5) / 2.0 + 0.4;
        List<ServerPlayer> players = targets(level);
        for (ServerPlayer p : players) {
            if (onLine(p.getX() - getX(), p.getZ() - getZ(), lockedYaw, chainLength(s), half)) {
                EnemyCombat.strike(this, p, s.power(), null);
            }
        }
        fx("line_chain", TELEGRAPH_LINE, floorPos(), lockedYaw, (float) chainLength(s), (float) s.param("width", 2.5));
        clearTelegraph();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_RIPTIDE_1, SoundSource.HOSTILE, 1.5F, 0.8F + 0.15F * step);
        step++;
        if (step < Math.max(1, (int) Math.round(s.param("count", 3.0)))) {
            ServerPlayer target = chaseTarget(players);
            if (target != null) {
                timer = Math.max(8, ticks(s.param("next", 0.8)));
                aimChain(target, s, timer);
                return;
            }
        }
        chaseTarget = null;
        finishPattern("line_chain", s, 12);
    }

    /** 追う白線が追う人（いなくなったら、いちばん遠い人）。 */
    @Nullable
    private ServerPlayer chaseTarget(List<ServerPlayer> players) {
        for (ServerPlayer p : players) {
            if (p.getUUID().equals(chaseTarget)) {
                return p;
            }
        }
        ServerPlayer far = farthest(players);
        chaseTarget = far == null ? null : far.getUUID();
        return far;
    }

    /**
     * ひとりの印（終盤から）：何人か（4人に1人。{@code max} 人まで）に∅の印がつき、{@code windup} 秒のあと、印のついた人のまわり
     * （半径 {@code range}）の仲間を打って、強化をひとつ食う。印のついた人は仲間から離れる（自分は {@code self} 倍だけ受ける）。
     * 「ひとりになれば、もう痛みません」。
     */
    private boolean startLoneMark(ServerLevel level, List<ServerPlayer> players) {
        if (players.isEmpty()) {
            return false;
        }
        EnemyDef.Skill s = loneMark();
        List<ServerPlayer> pool = new ArrayList<>(players);
        Collections.shuffle(pool, new java.util.Random(level.getGameTime() * 31L + getId()));
        int count = Math.max(1, Math.min((int) Math.round(s.param("max", 4.0)), 1 + players.size() / 4));
        action = Action.LONE_MARK;
        timer = Math.max(30, s.windupTicks());
        lone.clear();
        int seconds = Math.max(1, Math.round(timer / 20.0F));
        for (int i = 0; i < Math.min(count, pool.size()); i++) {
            ServerPlayer p = pool.get(i);
            lone.add(p.getId());
            fx("lone_mark_on", TELEGRAPH_NONE, p.position(), 0.0F, (float) s.range(), timer, p.getId());
            p.displayClientMessage(Component.translatable("boss.amemaru.null_body.lone_mark_you", seconds).withStyle(ChatFormatting.RED), true);
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.0F, 1.6F);
        }
        for (ServerPlayer p : players) {
            if (!lone.contains(p.getId())) {
                p.displayClientMessage(Component.translatable("boss.amemaru.null_body.lone_mark", seconds).withStyle(ChatFormatting.RED), true);
            }
        }
        playAction("skill_lone_mark");
        say(level, "lone_mark");
        return true;
    }

    private void tickLoneMark(ServerLevel level) {
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = loneMark();
        List<ServerPlayer> players = targets(level);
        for (ServerPlayer p : players) {
            if (lone.contains(p.getId())) {
                landLone(level, p, players, s);
            }
        }
        lone.clear();
        finishPattern("lone_mark", s, 12);
    }

    /** ひとりの印が弾ける：印のついた人のまわり（{@code range}）の仲間を打ち、強化をひとつ食う。印のついた人も少し。打った仲間の数。 */
    public int landLone(ServerLevel level, ServerPlayer marked, List<? extends ServerPlayer> among, EnemyDef.Skill s) {
        int hit = 0;
        for (ServerPlayer p : among) {
            if (p == marked || !p.isAlive() || p.isSpectator()) {
                continue;
            }
            if (Math.hypot(p.getX() - marked.getX(), p.getZ() - marked.getZ()) <= s.range() + 0.3 && Math.abs(p.getY() - marked.getY()) < 3.0) {
                EnemyCombat.strike(this, p, s.power(), null);
                BuffEater.devourOne(p);
                hit++;
            }
        }
        EnemyCombat.strike(this, marked, s.power() * s.param("self", 0.4), null);
        fx("lone_mark", TELEGRAPH_CIRCLE, marked.position(), 0.0F, (float) s.range(), 0.0F, marked.getId());
        level.sendParticles(CUT_DUST, marked.getX(), marked.getY() + 1.0, marked.getZ(), 24, s.range() * 0.4, 0.6, s.range() * 0.4, 0.0);
        level.playSound(null, marked.getX(), marked.getY(), marked.getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.2F, 0.6F);
        return hit;
    }

    /**
     * 零の格子（終盤から）：コアの間が市松の升目（一辺 {@code range}）になり、片方の色の升が打たれ（{@code windup} 秒）、すぐにもう一方
     * （{@code second} 秒）。打たれる升から、となりの升へ跳ぶ。
     */
    private boolean startZeroGrid(ServerLevel level) {
        EnemyDef.Skill s = zeroGrid();
        action = Action.ZERO_GRID;
        step = 0;
        gridParity = random.nextInt(2);
        timer = Math.max(24, s.windupTicks());
        telegraphGrid(s, gridParity, timer);
        playAction("skill_zero_grid");
        say(level, "zero_grid");
        announce("boss.amemaru.null_body.zero_grid", ChatFormatting.RED);
        fx("zero_grid_cast", TELEGRAPH_NONE, floorPos(), 0.0F, (float) hallReach(), timer);
        return true;
    }

    private double gridCell(EnemyDef.Skill s) {
        return Math.max(2.0, s.range());
    }

    private void telegraphGrid(EnemyDef.Skill s, int parity, int ticks) {
        float cell = (float) gridCell(s);
        setTelegraph(TELEGRAPH_GRID, ticks, 0.0F, (float) hallReach(), parity == 0 ? cell : -cell);
    }

    private void tickZeroGrid(ServerLevel level) {
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = zeroGrid();
        landGrid(level, step == 0 ? gridParity : 1 - gridParity, targets(level), s);
        clearTelegraph();
        if (step == 0) {
            step = 1;
            timer = Math.max(12, ticks(s.param("second", 1.4)));
            telegraphGrid(s, 1 - gridParity, timer);
            return;
        }
        finishPattern("zero_grid", s, 16);
    }

    /** 零の格子の一打ち：{@code parity} の色の升の上の人を打つ。打った人の数。 */
    public int landGrid(ServerLevel level, int parity, List<? extends ServerPlayer> among, EnemyDef.Skill s) {
        double cell = gridCell(s);
        double reach = hallReach();
        int hit = 0;
        for (ServerPlayer p : among) {
            if (p.isAlive() && !p.isSpectator() && onGrid(p.getX() - getX(), p.getZ() - getZ(), cell, parity, reach)) {
                EnemyCombat.strike(this, p, s.power(), null);
                hit++;
            }
        }
        fx("zero_grid", TELEGRAPH_GRID, floorPos(), 0.0F, (float) reach, (float) (parity == 0 ? cell : -cell));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.6F, 0.5F);
        return hit;
    }

    /**
     * 升目の、打たれる色の升の上か（升 (i, j) の真ん中は (i×cell, j×cell)。i＋j を2で割った余りが {@code parity} で、升の真ん中が
     * 半径 {@code reach} の円の中の升。クライアントの予兆と同じ決まり）。
     */
    public static boolean onGrid(double dx, double dz, double cell, int parity, double reach) {
        long i = Math.round(dx / cell);
        long j = Math.round(dz / cell);
        if (Math.floorMod(i + j, 2L) != parity) {
            return false;
        }
        return Math.hypot(i * cell, j * cell) <= reach;
    }

    // ---------------------------------------------------------------- 12月10日：段階4の様子【補完】

    /**
     * 段階4「最終断絶」の間の、HPの帯の下の様子（12月10日：「一度倒した後もう一度NULLが出てきたときに、4つ目の途中から攻撃が通らなく
     * なってしまいました」。段階4では、NULL は共有HPの5%より下には削れず、先へ進むのは結び直しの数だった。それが画面のどこにも
     * 出ていなかった）。零の刻・零化の障壁の様子が出ていないときに、結び直しの数と、すること（下限まで削ったら、そうと分かる文）を出す。
     */
    private void severStatus(ServerLevel level) {
        String now = status();
        if (!now.isEmpty() && !now.startsWith("sever")) {
            return;
        }
        if (testing() || quiet() || !FinaleService.severance(level.getServer())) {
            if (now.startsWith("sever")) {
                setStatus("", 0);
            }
            return;
        }
        jp.amemaru.lostconnection.tower.finale.FinaleData data = FinaleService.data(level.getServer());
        boolean floor = getEnemyHp() <= getEnemyMaxHp() * FinaleService.bodyFloor(level.getServer()) + 0.5;
        setStatus((floor ? "sever_floor:" : "sever:") + data.severRebinds() + "," + Math.max(1, data.severThreshold()), 0);
    }

    // ---------------------------------------------------------------- 12月10日：零化と零の刻【補完】

    /** 「零化」が重なっているほど、NULL の技は重く当たる（{@link ZeroRot}）。 */
    @Override
    public double strikeMultiplier(ServerPlayer player) {
        return ZeroRot.takenMultiplier(player);
    }

    /** NULL の技に当たるたびに、「零化」がひとつ重なる（零の刻の一撃は、{@link #landHour} が重ねる）。 */
    @Override
    public void onStruck(ServerPlayer player, double coefficient) {
        super.onStruck(player, coefficient);
        if (coefficient <= 0.0) {
            return;
        }
        int now = ZeroRot.add(player, 1);
        if (now == 1 && toldRot.add(player.getUUID())) {
            player.displayClientMessage(Component.translatable("boss.amemaru.null_body.zero_rot", ZeroRot.SECONDS)
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }

    private EnemyDef.Skill zeroHour() {
        return skill("zero_hour", 0.0, 9.0, 42.0, 3.5);
    }

    /** 零の刻の途中か。 */
    public boolean hourActive() {
        return hourLength > 0;
    }

    /** 零の刻の結び目（自動テスト用）。 */
    public List<Knot> knots() {
        return List.copyOf(knots);
    }

    /** 零の刻の、始めてからの tick と長さ（自動テスト用）。 */
    public int hourClock() {
        return hourClock;
    }

    public int hourLength() {
        return hourLength;
    }

    /**
     * 零の刻（12月10日のご指示「NULLは今までとは違うハラハラするような戦いにする」【補完】。後半から）：NULL が時を数えはじめ
     * （{@code windup} 秒）、コアの間に金の結び目（半径 {@code range}）が、人数＋1（3〜{@code max}）結ばれる。結び目は、紅に瞬いて
     * ひとつずつほどけ（最後に残るのは、4人に1つ。少なくとも1つ）、数え終えたときに結び目の外にいる人は、最大HPの {@code hit} を
     * 打たれ（防御・防具・装飾品では減らない。構え・障壁・決戦の加護は効く）、零化が {@code stacks} 重なる。結び目の中で受けきった人は、
     * 零化がほどける。その間も NULL は、断ちの白線・糸の雨・追う白線・白い指で打ってくる。
     */
    private boolean startZeroHour(ServerLevel level, List<ServerPlayer> players) {
        if (players.isEmpty()) {
            return false;
        }
        EnemyDef.Skill s = zeroHour();
        endHour();
        hourLength = Math.max(100, s.windupTicks());
        hourClock = 0;
        int count = Math.max(3, Math.min((int) Math.round(s.param("max", 7.0)), players.size() + 1));
        int keep = Math.max(1, Math.min(count - 1, players.size() / 4));
        List<Vec3> spots = knotSpots(count, s.range());
        Collections.shuffle(spots, new java.util.Random(level.getGameTime() * 17L + getId()));
        int unties = Math.max(0, spots.size() - keep);
        for (int i = 0; i < spots.size(); i++) {
            int untie = Integer.MAX_VALUE;
            if (i < unties) {
                double t = unties == 1 ? 0.6 : 0.3 + 0.55 * i / (unties - 1);
                untie = Math.max(30, (int) Math.round(hourLength * t));
            }
            Vec3 at = spots.get(i);
            knots.add(new Knot(at, untie));
            int life = Math.min(untie, hourLength);
            knotMarkers.add(GroundMarker.place(level, at, (float) s.range(), life, GroundMarker.KIND_SAFE, true));
            fx("zero_hour_knot", TELEGRAPH_NONE, at, 0.0F, (float) s.range(), life);
        }
        setStatus("zero_hour", hourLength / 20);
        playAction("skill_zero_hour");
        say(level, "zero_hour");
        announce("boss.amemaru.null_body.zero_hour", ChatFormatting.GOLD);
        fx("zero_hour_cast", TELEGRAPH_NONE, floorPos(), getYRot(), (float) hallReach(), hourLength);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 2.5F, 0.5F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 2.0F, 0.6F);
        return true;
    }

    /**
     * 結び目を結ぶ所（NULL の足もとのまわりの輪の上に、なるべく等しく散らす。真ん中から 7 ブロックより外、コアの間のふちより内）。
     */
    private List<Vec3> knotSpots(int count, double radius) {
        Vec3 center = floorPos();
        double inner = 7.0 + radius;
        double outer = Math.max(inner + 1.0, hallReach() - radius - 3.0);
        double start = random.nextDouble() * Math.PI * 2.0;
        List<Vec3> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double a = start + Math.PI * 2.0 * i / count + (random.nextDouble() - 0.5) * (Math.PI / count);
            double r = inner + random.nextDouble() * (outer - inner);
            out.add(new Vec3(center.x + Math.cos(a) * r, center.y, center.z + Math.sin(a) * r));
        }
        return out;
    }

    private void tickHour(ServerLevel level) {
        EnemyDef.Skill s = zeroHour();
        hourClock++;
        for (Knot k : knots) {
            if (k.untie() == Integer.MAX_VALUE) {
                continue;
            }
            if (k.untie() - 20 == hourClock) {
                // ほどける1秒前：紅に瞬く
                fx("zero_hour_warn", TELEGRAPH_NONE, k.at(), 0.0F, (float) s.range(), 20.0F);
                level.playSound(null, k.at().x, k.at().y, k.at().z, SoundEvents.TRIPWIRE_CLICK_OFF, SoundSource.HOSTILE, 1.6F, 0.6F);
            } else if (k.untie() == hourClock) {
                fx("zero_hour_untie", TELEGRAPH_NONE, k.at(), 0.0F, (float) s.range(), 0.0F);
                level.sendParticles(CUT_DUST, k.at().x, k.at().y + 0.6, k.at().z, 18, s.range() * 0.4, 0.4, s.range() * 0.4, 0.0);
                level.playSound(null, k.at().x, k.at().y, k.at().z, SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.6F, 0.7F);
            }
        }
        int left = hourLength - hourClock;
        if (left > 0 && left % 20 == 0) {
            setStatus("zero_hour", left / 20);
            if (left <= 60) {
                // 残り3・2・1秒：鐘が高くなる
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 2.5F, 0.6F + (60 - left) / 120.0F);
            }
        }
        if (left <= 0) {
            landHour(level, targets(level), s);
            endHour();
            startCooldown("zero_hour", cooldown(s));
        }
    }

    /**
     * 零の刻を打つ：まだほどけていない結び目の外の人は、最大HPの {@code hit} を受け、零化が {@code stacks} 重なる。中の人は、
     * 零化がほどける。打った人の数。
     */
    public int landHour(ServerLevel level, List<? extends ServerPlayer> among, EnemyDef.Skill s) {
        double reach = s.range() + 0.3;
        int hit = 0;
        for (ServerPlayer p : among) {
            if (!p.isAlive() || p.isSpectator()) {
                continue;
            }
            if (inKnot(p.position(), reach)) {
                ZeroRot.clear(p);
                p.displayClientMessage(Component.translatable("boss.amemaru.null_body.zero_hour_safe").withStyle(ChatFormatting.GOLD), true);
                level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 1.3F);
                continue;
            }
            if (EnemyCombat.strikeShare(this, p, s.param("hit", 0.6))) {
                ZeroRot.add(p, (int) Math.round(s.param("stacks", 3.0)));
                p.displayClientMessage(Component.translatable("boss.amemaru.null_body.zero_hour_hit").withStyle(ChatFormatting.RED), true);
                hit++;
            }
        }
        for (Knot k : knots) {
            if (k.untie() > hourClock) {
                fx("zero_hour_hold", TELEGRAPH_NONE, k.at(), 0.0F, (float) s.range(), 0.0F);
            }
        }
        fx("zero_hour", TELEGRAPH_NONE, floorPos(), 0.0F, (float) hallReach(), 0.0F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 3.0F, 0.6F);
        return hit;
    }

    /** その所が、まだほどけていない結び目の中か（{@code reach} は結び目の半径に、少し足したもの）。 */
    public boolean inKnot(Vec3 at, double reach) {
        for (Knot k : knots) {
            if (k.untie() > hourClock && Math.hypot(at.x - k.at().x, at.z - k.at().z) <= reach && Math.abs(at.y - k.at().y) < 3.0) {
                return true;
            }
        }
        return false;
    }

    /** 零の刻を終える（結び目の印も消す）。 */
    private void endHour() {
        hourLength = 0;
        hourClock = 0;
        knots.clear();
        for (GroundMarker marker : knotMarkers) {
            if (marker != null && marker.isAlive()) {
                marker.discard();
            }
        }
        knotMarkers.clear();
        if ("zero_hour".equals(status())) {
            setStatus("", 0);
        }
    }

    /** 自動テスト：零の刻を、数え終えたところまで進める（結び目がほどける時も、順に過ぎる）。 */
    public void finishHourForTest(ServerLevel level) {
        while (hourLength > 0) {
            tickHour(level);
        }
    }

    /** 自動テスト：零の刻を、始めてから {@code clock} tick のところまで進める（数え終える前で止める）。 */
    public void advanceHourForTest(ServerLevel level, int clock) {
        while (hourLength > 0 && hourClock < Math.min(clock, hourLength - 1)) {
            tickHour(level);
        }
    }

    // ---------------------------------------------------------------- 道具

    /** 体の向きを変える（技の向きへ）。 */
    private void face(float yaw) {
        setYRot(yaw);
        setYHeadRot(yaw);
        yBodyRot = yaw;
    }

    /** その人の方の向き（度。体の向きと同じ決まり）。 */
    private float yawTo(Entity target) {
        return (float) (Math.toDegrees(Math.atan2(target.getZ() - getZ(), target.getX() - getX())) - 90.0);
    }

    @Nullable
    private ServerPlayer farthest(List<ServerPlayer> players) {
        return players.stream().max(Comparator.comparingDouble(p -> p.distanceToSqr(this))).orElse(null);
    }

    /** コアの間の半径（零化の波・ほどけの環の外の輪・十字・零の格子の大きさ）。 */
    private double hallReach() {
        return level().getServer() == null ? 38.0 : FinaleService.hallRadius();
    }

    /** 足もとの床（浮かんでいる下の∅の紋。12月9日：予兆と演出は床に出す。床がなければ、体の高さ）。 */
    public Vec3 floorPos() {
        if (Double.isNaN(floorY) || tickCount - floorAt >= 40) {
            floorY = scanFloor();
            floorAt = tickCount;
        }
        return new Vec3(getX(), floorY, getZ());
    }

    private double scanFloor() {
        Level level = level();
        double y = getY();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Mth.floor(getX()), Mth.floor(y + 0.01), Mth.floor(getZ()));
        for (int i = 0; i <= TELEGRAPH_DROP_MAX; i++) {
            BlockState state = level.getBlockState(pos);
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                double top = pos.getY() + shape.max(Direction.Axis.Y);
                if (top <= y + 0.01) {
                    return top;
                }
            }
            pos.move(Direction.DOWN);
        }
        return y;
    }

    /** 12月9日：NULL の技の演出（クライアントの {@code NullFx}。白い床でも見える墨と紅と金）。 */
    private void fx(String skill, int shape, Vec3 at, float yaw, float size, float arg) {
        fx(skill, shape, at, yaw, size, arg, getId());
    }

    /** 演出（{@code entityId} は演出をつける体。ふつうは NULL。ひとりの印は、印のついた人）。 */
    private void fx(String skill, int shape, Vec3 at, float yaw, float size, float arg, int entityId) {
        if (level() instanceof ServerLevel level) {
            new BossImpactS2C(entityId, barKey(), skill, shape, at, yaw, size, arg).sendNear(level.dimension());
        }
    }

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
