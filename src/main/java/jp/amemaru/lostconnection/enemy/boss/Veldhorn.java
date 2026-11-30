package jp.amemaru.lostconnection.enemy.boss;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.AfflictionService;
import jp.amemaru.lostconnection.combat.StatusService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.Tsunomofu;
import jp.amemaru.lostconnection.entity.GroundMarker;
import jp.amemaru.lostconnection.network.s2c.StatusFxS2C;
import jp.amemaru.lostconnection.tower.BossRoom;
import jp.amemaru.lostconnection.tower.SoloTest;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 1階のボス、草原の主ヴェルドホーン（Phase 0-A 9章「巨大な角の獣で、突進の通り道が地面に線で表示される。HP50%でツノモフを呼ぶ。
 * ヘイト・回避・蘇生のチュートリアルを兼ねる」）。
 *
 * <p>どの技も、当たる所を地面に赤く出してから打つ（11月22日のご指示「ボスの通常攻撃も当たり判定を出したい」）。技は、そのとき
 * 出せるものから重みをつけて選び、毎回同じ順番にならないようにする（11月22日のご指示「ボスの攻撃パターンを増やす」）。</p>
 * <ul>
 *   <li>角の薙ぎ払い：敵視のいちばん高い人（盾役）へ。前の扇形（120度・5.5ブロック）【提案】。11月22日から扇形を地面に出す</li>
 *   <li>角の突き上げ：前のまっすぐな帯（幅2.6・長さ7）。当たると打ち上げられる【補完】（11月22日）</li>
 *   <li>後ろ蹴り：しばらく後ろにいる人へ。後ろの扇形（140度・4.5ブロック）【補完】（11月22日）</li>
 *   <li>突進：離れた人へ、地面に通り道の線を出してから、まっすぐ突っ込む。壁にぶつかると、しばらく動けない（攻める好機）【提案】。
 *       11月22日のご指示「突進はもっと早くていい」で、予兆を1.4秒から1.0秒に、速さを1.5倍にした</li>
 *   <li>踏みつけ：まわりに人が集まると、地面に円を出してから、まわりをまとめて打つ【提案】。11月22日から、ひとりでも近くにいれば、ときどき</li>
 *   <li>大跳躍：離れた人の足もとに円を出し、跳んでその円に降りる【補完】（11月22日）</li>
 *   <li>根の牙：みんなの足もとに円を出し、根の牙が突き上がる。第3段階からは2回続く【補完】（11月22日）</li>
 * </ul>
 * <p>11月25日のご指示「ボスそれぞれの固有のギミックを追加する」【提案】：<b>大地の咆哮</b>。角を地面に突き立てて大地の力を吸い上げる
 * （9秒）。その間にみんなで攻撃を集め、最大HPの {@code skills.earth_roar.break}%（2.5%）を削ると、角が折れて倒れ
 * （{@code stun} 秒）、しばらく受けるダメージが {@code weak} 倍。止められないと、部屋じゅうに大地の衝撃（{@code power}）が走り、
 * 足が重くなる。</p>
 *
 * <p>11月30日のご指示（ゲーム体験改善の追加指示書：1階のボスを、ほかのボスの基準のテストケースに。docs/boss_standard.md）【提案】：
 * 段階ごとに「よける」のほかの答えを1つずつ教える3つの場面にした。数値は {@code enemies/veldhorn.json}（【補完】）。</p>
 * <ol>
 *   <li><b>第1段階「草原の主」</b>（HP100〜65%）：広間に<b>苔むした立石</b>（参加の人数で4〜6本）が立つ。突進を立石に当てると、
 *       立石は砕け、主は壁より長く気絶する（環境を使う）。<b>角の構え</b>（崩せる構え）：角を低く構えて2秒ためる（高い鈴の音）。
 *       よろめき（盾撃・掌打・受け流しなど）か、みんなで決まった量を削ると止まり、主がよろめく（止める）。止めないと前への大きな突き上げ。
 *       薙ぎ払いは受け流しで消せる（受ける）。<b>背の苔石</b>：後ろからの攻撃はよく効くが、後ろ蹴りが来る</li>
 *   <li>HP65%：<b>大地の咆哮</b>。削って止めるか、<b>立石の陰</b>で衝撃をしのぐ（立石を突進で割るほど攻めどきは増えるが、陰は減る）</li>
 *   <li><b>第2段階「群れの呼び声」</b>（HP65〜30%）：角笛で群れと<b>鈴つきの若い長</b>を呼ぶ。若い長が生きて主のそばにいる間、
 *       主の受けるダメージが減る（毛皮の守り）。先に倒すか、ナイトの呼び声で引き離す（先に倒す・役割）。根の牙は<b>根の絡み</b>に
 *       （当たると動けない。仲間がそばでしゃがむか、清めでほどける）。全員を狙う技（11月28日）は、ボスごとの形にした：一斉の印は
 *       根の牙にまとめ、大技は<b>群れ走り</b>（低い角笛のあと、広間を横切る群れの帯。帯の間か、立石の陰へ）</li>
 *   <li>HP30%：2回目の大地の咆哮＝<b>大地裂き</b>。止めれば角が折れ、止められなければ広間に光る裂け目が走り、第3段階の戦場が狭くなる
 *       （前の選び方が残る）</li>
 *   <li><b>第3段階「大地の怒り」</b>（HP30〜0%）：角の構えが2回続き、群れが少し戻る。突進は2〜3回続く（組み合わせ）</li>
 * </ol>
 * <p>ひとりのとき（11月27日の「ひとり用の時間」と同じ考え）：角の構えは少ない量で止まる・若い長は1体・根の絡みは1秒・群れ走りの予兆は1秒長い。
 * 立石の陰は、ひとりでも使える。</p>
 * 管理者は {@code /amemaru admin boss skill 1 <技>} で、戦いの間に技を出させられる（{@link #SKILLS}）。
 */
public class Veldhorn extends AmemaruBoss {
    /** 技の名前（管理者のコマンドで出させる名前）。 */
    public static final List<String> SKILLS = List.of("sweep", "upthrust", "kick", "charge", "stomp", "leap", "roots", "roar", "earth_roar",
            "horn_stance", "stampede", "earth_split");
    /** 鈴つきの若い長（{@code enemies/veldhorn_bellwether.json}。見た目はツノモフ）。 */
    public static final net.minecraft.resources.ResourceLocation BELLWETHER = AmemaruMod.id("veldhorn_bellwether");

    private enum Action { NONE, SWEEP, UPTHRUST, KICK, CHARGE_WINDUP, CHARGING, STUNNED, RECOVER, STOMP, LEAP_WINDUP, LEAPING, ROOTS, ROAR,
        EARTH_ROAR, HORN_STANCE, STAGGERED, STAMPEDE }

    private Action action = Action.NONE;

    /** 技を出している途中か（技が終わったら、ボスは少し息つぎをする。{@link AmemaruBoss#breatheTicks}）。 */
    @Override
    protected boolean acting() {
        return action != Action.NONE;
    }

    /** 角の薙ぎ払いは「attack」のアニメーション。 */
    @Override
    protected String skillOfAction(String action) {
        return "attack".equals(action) ? "sweep" : super.skillOfAction(action);
    }

    private int timer;
    private float chargeYaw;
    private Vec3 chargeDir = Vec3.ZERO;
    private double chargeLength;
    private double traveled;
    private final Set<UUID> hit = new HashSet<>();
    private final List<UUID> summoned = new ArrayList<>();
    private int chargesLeft;
    /** 後ろに人がいる長さ（tick）。後ろ蹴りに使う */
    private int behindTicks;
    /** 大跳躍：跳ぶ所・降りる所・空にいる長さ・跳んでからの tick */
    private Vec3 leapFrom = Vec3.ZERO;
    private Vec3 leapTo = Vec3.ZERO;
    private int leapAir;
    private int leapTicks;
    /** 根の牙：牙が出る所と、残りの回数 */
    private final List<Vec3> rootSpots = new ArrayList<>();
    private int rootWaves;
    /** 段階が変わったときの角笛（群れを呼ぶ）を、大地の咆哮と、跳んでいる・突っ込んでいる技が終わるまで待つ（11月30日：第2段階と第3段階） */
    private boolean callPending;
    private boolean lateCallPending;
    /** 今の角笛で、若い長も呼ぶか（第2段階のはじめだけ） */
    private boolean callWithBellwether;
    /** 大地の咆哮（11月25日）：出した回数（11月30日：HP65%・30%で1回ずつ）・構えの間に受けたダメージ・止めるのに要る量・弱っている残り */
    private int earthRoarsDone;
    private double roarDamage;
    private double roarNeeded;
    private int weakTicks;
    /** 11月30日：今の大地の咆哮が「大地裂き」（止められないと広間が裂ける。2回目）か */
    private boolean splitting;
    @Nullable
    private jp.amemaru.lostconnection.entity.GroundMarker roarMarker;
    private final Set<String> tips = new HashSet<>();

    // ---- 11月30日：立石・角の構え・若い長・根の絡み・群れ走り・裂け目

    /** 広間の苔むした立石（2×2・高さ3。砕けたら、その立石のブロックだけを戻す）。 */
    public static final class Stone {
        private final BlockPos base;
        private final Vec3 center;
        private final TempBlocks blocks;

        Stone(BlockPos base, @Nullable net.minecraft.world.entity.Entity owner) {
            this.base = base.immutable();
            this.center = new Vec3(base.getX() + 1.0, base.getY(), base.getZ() + 1.0);
            // 持ち主つき：ボスが戻さずに消えても（区画が閉じた・サーバーが止まった）、塔の記録から戻る（TempBlocks#sweep）
            this.blocks = new TempBlocks(owner);
        }

        /** 立石の真ん中（足もとの高さ）。 */
        public Vec3 center() {
            return center;
        }

        public BlockPos base() {
            return base;
        }

        /** まだ立っているか。 */
        public boolean standing() {
            return !blocks.isEmpty();
        }

        /** 置いたブロックの所（自動テスト）。 */
        public List<BlockPos> cells() {
            return blocks.positions();
        }
    }

    private final List<Stone> stones = new ArrayList<>();
    /** 立石に突っ込んで気絶している（攻めどきの知らせ）。 */
    private boolean stoneStun;
    /** 角の構え：第3段階で、続けてもう一度構えるか。止めた数・打った数（自動テスト） */
    private boolean hornChainPending;
    private boolean hornChained;
    private int hornBreaks;
    private int hornReleases;
    /** 角の構えを崩されて、よろめいている（弱っている）。 */
    private boolean staggerTogether;
    /** 若い長（生きているか・主のそばか） */
    private final List<UUID> bellwethers = new ArrayList<>();
    private boolean guarded;
    private boolean guardSeen;
    /** 根に絡まれている人と、残りの tick */
    private final Map<ServerPlayer, Integer> bound = new HashMap<>();
    /** 群れ走り：帯・走る向き・走り終えるまで・当てた人・次まで */
    public record Lane(Vec3 start, Vec3 dir, double length, double half) {
    }

    private final List<Lane> lanes = new ArrayList<>();
    private int stampedeCooldown = -1;
    private int sweepTicks;
    private static final int SWEEP_TICKS = 20;
    /** 光る裂け目（大地裂き）：変えた床と、その上にいる人を打つまで */
    private final TempBlocks cracks = new TempBlocks(this);
    private final Set<BlockPos> crackCells = new HashSet<>();
    private final Map<UUID, Long> crackWarned = new HashMap<>();

    public Veldhorn(EntityType<? extends Veldhorn> type, Level level) {
        super(type, level, BossEvent.BossBarColor.GREEN);
    }

    @Override
    public String assetName() {
        return "veldhorn";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_charge", "skill_stomp", "skill_roar", "skill_upthrust", "skill_kick", "skill_leap", "skill_roots",
                "skill_horn_stance", "skill_staggered", "skill_stampede"};
    }

    /** 11月28日：全員を狙う技は、大地の咆哮の構えの間（角を打つ間）は出さない。 */
    @Override
    protected boolean partyAttackAllowed() {
        return !earthRoaring();
    }

    /** 11月30日：段階の境を HP65%・30% に（3つの場面）。 */
    @Override
    protected int phaseFor(double ratio) {
        if (ratio <= 0.3) {
            return 3;
        }
        return ratio <= 0.65 ? 2 : 1;
    }

    // ---------------------------------------------------------------- 技の数値

    private EnemyDef.Skill skill(String name, double power, double windup, double cooldown, double range) {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(power, windup, cooldown, range, java.util.Map.of())
                : def.skill(name, power, windup, cooldown, range);
    }

    private EnemyDef.Skill sweepSkill() {
        return skill("sweep", 1.2, 0.8, 3.5, 5.5);
    }

    private EnemyDef.Skill upthrustSkill() {
        return skill("upthrust", 1.3, 0.6, 5.0, 7.0);
    }

    private EnemyDef.Skill kickSkill() {
        return skill("kick", 1.0, 0.7, 6.0, 4.5);
    }

    private EnemyDef.Skill chargeSkill() {
        return skill("charge", 2.2, 1.0, 9.0, 22.0);
    }

    private EnemyDef.Skill stompSkill() {
        return skill("stomp", 1.4, 1.2, 12.0, 6.0);
    }

    private EnemyDef.Skill leapSkill() {
        return skill("leap", 1.8, 1.1, 11.0, 20.0);
    }

    private EnemyDef.Skill rootsSkill() {
        return skill("roots", 1.0, 1.0, 13.0, 24.0);
    }

    private EnemyDef.Skill earthRoarSkill() {
        return skill("earth_roar", 3.6, 9.0, 60.0, 40.0);
    }

    private EnemyDef.Skill hornSkill() {
        return skill("horn_stance", 2.0, 2.0, 15.0, 8.0);
    }

    private EnemyDef.Skill stampedeSkill() {
        return skill("stampede", 1.6, 3.0, 40.0, 30.0);
    }

    private EnemyDef.Skill stonesSkill() {
        return skill("stones", 0.0, 0.0, 0.0, 17.5);
    }

    private EnemyDef.Skill callSkill() {
        return skill("call", 0.0, 0.0, 0.0, 10.0);
    }

    private int cooldown(EnemyDef.Skill skill) {
        double scale = phase() >= 3 ? 0.7 : phase() == 2 ? 0.85 : 1.0;
        // 11月23日：参加の人数が多いほど、長引いて怒るほど、技の間が短い
        return (int) Math.round(skill.cooldownTicks() * scale * pace());
    }

    private static int ticks(double seconds) {
        return (int) Math.round(seconds * 20.0);
    }

    /** ひとりで戦っているか（部屋のないときは、ひとりと見る）。 */
    private boolean alone() {
        BossRoom room = room();
        return room == null || SoloTest.aloneInFight(room.participants());
    }

    // ---------------------------------------------------------------- 戦い

    @Override
    public void onFightStarted(ServerLevel level, List<ServerPlayer> participants) {
        line("boss.amemaru.veldhorn.line.start");
        tip("boss.amemaru.veldhorn.tip.hate");
        BossRoom room = room();
        if (room != null) {
            // 11月30日：広間に苔むした立石が立つ（参加の人数で4〜6本）
            placeStones(level, room.arenaCenter(), stoneCount(stonesSkill(), participants.size()));
        }
    }

    @Override
    protected void onPhaseChanged(ServerLevel level, int from, int to) {
        if (to >= 2 && from < 2) {
            // 11月30日：大地の咆哮（HP65%）のあとで、角笛で群れと若い長を呼ぶ
            callPending = true;
            line("boss.amemaru.veldhorn.line.call");
            if (stampedeCooldown < 0) {
                stampedeCooldown = ticks(stampedeSkill().param("first", 10.0));
            }
        }
        if (to >= 3 && from < 3) {
            tip("boss.amemaru.veldhorn.tip.enrage");
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.6F, 0.9F);
            // 11月30日：第3段階は、群れが少し戻る（大地裂きのあとで）
            lateCallPending = true;
        }
    }

    @Override
    public void resetFight() {
        super.resetFight();
        action = Action.NONE;
        timer = 0;
        hit.clear();
        behindTicks = 0;
        rootSpots.clear();
        rootWaves = 0;
        callPending = false;
        lateCallPending = false;
        earthRoarsDone = 0;
        roarDamage = 0.0;
        weakTicks = 0;
        splitting = false;
        stoneStun = false;
        hornChainPending = false;
        hornChained = false;
        guarded = false;
        guardSeen = false;
        stampedeCooldown = -1;
        lanes.clear();
        sweepTicks = 0;
        discardRoarMarker();
        setStatus("", 0);
        discardSummoned();
        unbindAll();
        if (level() instanceof ServerLevel level) {
            restoreArena(level);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive() || isRemoved() || isReturning()) {
            return;
        }
        BossRoom room = room();
        if (room != null && !room.fighting()) {
            // 戦いの前：部屋の真ん中で、ゆっくり見回す
            if (action != Action.NONE) {
                action = Action.NONE;
                clearTelegraph();
            }
            return;
        }
        if (stampedeCooldown > 0 && phase() >= 2 && action != Action.STAMPEDE) {
            stampedeCooldown--;
        }
        switch (action) {
            case NONE -> choose(level);
            case SWEEP -> tickSweep(level);
            case UPTHRUST -> tickUpthrust(level);
            case KICK -> tickKick(level);
            case CHARGE_WINDUP -> tickChargeWindup(level);
            case CHARGING -> tickCharging(level);
            case STUNNED -> tickStunned(level);
            case RECOVER -> tickRecover();
            case STOMP -> tickStomp(level);
            case LEAP_WINDUP -> tickLeapWindup(level);
            case LEAPING -> tickLeaping(level);
            case ROOTS -> tickRoots(level);
            case ROAR -> tickRoar(level);
            case EARTH_ROAR -> tickEarthRoar(level);
            case HORN_STANCE -> tickHornStance(level);
            case STAGGERED -> tickStaggered(level);
            case STAMPEDE -> tickStampede(level);
        }
        if (weakTicks > 0) {
            weakTicks--;
        }
        tickSweepHerd(level);
        tickBinds(level, targets(level));
        tickGuard(level);
        tickCracks(level);
        refreshStatus();
    }

    /** 次の技を選ぶ（何もしていないとき、毎 tick）。 */
    private void choose(ServerLevel level) {
        if (isBusy()) {
            return;
        }
        // 大地の咆哮：HP65%と30%で1回ずつ（11月25日。11月30日に70%・35%から段階の境へ。2回目は大地裂き）
        EnemyDef.Skill earth = earthRoarSkill();
        double ratio = getEnemyHp() / getEnemyMaxHp();
        if (earthRoarsDone == 0 && ratio <= earth.param("first_at", 0.65)
                || earthRoarsDone == 1 && ratio <= earth.param("second_at", 0.3)) {
            earthRoarsDone++;
            startEarthRoar(level, earth, earthRoarsDone >= 2);
            return;
        }
        if (callPending) {
            callPending = false;
            startRoar(level, true);
            return;
        }
        if (lateCallPending) {
            lateCallPending = false;
            startRoar(level, false);
            return;
        }
        List<ServerPlayer> players = targets(level);
        if (players.isEmpty()) {
            getNavigation().stop();
            behindTicks = 0;
            return;
        }
        // 第3段階：角の構えを打ったら、続けてもう一度
        if (hornChainPending) {
            hornChainPending = false;
            startHornStance(level, hornSkill());
            return;
        }
        // 群れ走り（第2段階から。全員を狙う技なので、管理者が止めている間は出さない）
        EnemyDef.Skill stampede = stampedeSkill();
        if (stampedeCooldown == 0 && phase() >= (int) Math.round(stampede.param("phase", 2.0)) && AmemaruBoss.partyAuto) {
            startStampede(level, stampede);
            return;
        }
        ServerPlayer top = topThreat();
        if (top == null || !players.contains(top)) {
            top = players.get(0);
        }
        // 後ろ蹴り：しばらく後ろにいる人がいる（後ろに回りこみ続けると蹴られる）
        EnemyDef.Skill kick = kickSkill();
        boolean someoneBehind = false;
        for (ServerPlayer player : players) {
            if (player.distanceTo(this) <= kick.range() + 0.5 && behind(player.position(), kick.param("angle", 140.0) / 2.0)) {
                someoneBehind = true;
                break;
            }
        }
        behindTicks = someoneBehind ? behindTicks + 1 : 0;
        if (someoneBehind && behindTicks >= ticks(kick.param("after", 0.8)) && ready("kick")) {
            startKick(kick);
            return;
        }
        // 踏みつけ：まわりに2人以上なら、先に
        EnemyDef.Skill stomp = stompSkill();
        int near = 0;
        for (ServerPlayer player : players) {
            if (player.distanceTo(this) <= stomp.range()) {
                near++;
            }
        }
        if (ready("stomp") && near >= 2) {
            startStomp(stomp);
            return;
        }
        // ほかの技：そのとき出せるものから、重みをつけて選ぶ（同じ順番にならないように）
        List<Action> pool = new ArrayList<>();
        double dist = top.distanceTo(this);
        EnemyDef.Skill sweep = sweepSkill();
        EnemyDef.Skill upthrust = upthrustSkill();
        EnemyDef.Skill charge = chargeSkill();
        EnemyDef.Skill leap = leapSkill();
        EnemyDef.Skill horn = hornSkill();
        if (ready("sweep") && dist <= sweep.range()) {
            add(pool, Action.SWEEP, 3);
        }
        if (ready("upthrust") && dist <= upthrust.range() - 0.5) {
            add(pool, Action.UPTHRUST, 2);
        }
        if (ready("stomp") && near >= 1) {
            add(pool, Action.STOMP, 1);
        }
        // 11月30日：角の構え（崩せる構え）。前の相手が近いとき
        if (ready("horn_stance") && dist <= horn.param("trigger_range", 7.0)) {
            add(pool, Action.HORN_STANCE, phase() >= 3 ? 3 : 2);
        }
        ServerPlayer far = farthest(players, charge.param("min_range", 6.0), charge.range(), true);
        if (ready("charge") && far != null) {
            add(pool, Action.CHARGE_WINDUP, 3);
        }
        ServerPlayer leapTarget = farthest(players, leap.param("min_range", 6.0), leap.range(), false);
        if (ready("leap") && leapTarget != null) {
            add(pool, Action.LEAP_WINDUP, phase() >= 3 ? 3 : 2);
        }
        // 11月30日：根の牙は第1段階から（一斉の印をまとめた、全員を狙う技）。絡むのは第2段階から
        if (ready("roots")) {
            add(pool, Action.ROOTS, phase() >= 2 ? 2 : 1);
        }
        if (!pool.isEmpty()) {
            Action pick = pool.get(random.nextInt(pool.size()));
            switch (pick) {
                case SWEEP -> {
                    faceTowards(top.position());
                    startSweep(sweep);
                }
                case UPTHRUST -> {
                    faceTowards(top.position());
                    startUpthrust(upthrust);
                }
                case STOMP -> startStomp(stomp);
                case HORN_STANCE -> {
                    faceTowards(top.position());
                    startHornStance(level, horn);
                }
                case CHARGE_WINDUP -> {
                    chargesLeft = chargeCount();
                    startCharge(far, charge);
                }
                case LEAP_WINDUP -> startLeap(level, leapTarget, leap);
                case ROOTS -> startRoots(level, rootsSkill());
                default -> {
                }
            }
            return;
        }
        // 近づく（11月30日：体を大きくしたので、体の幅に合わせて止まる。もとの大きさでは 3.5）
        if (dist > getBbWidth() * 0.5 + 2.2) {
            getNavigation().moveTo(top, 1.0);
        } else {
            getNavigation().stop();
            faceTowards(top.position());
        }
    }

    private static void add(List<Action> pool, Action action, int weight) {
        for (int i = 0; i < weight; i++) {
            pool.add(action);
        }
    }

    /** 続けて突っ込む回数（第2段階から1/3で2回、第3段階から2〜3回）。 */
    private int chargeCount() {
        if (phase() >= 3) {
            return 2 + random.nextInt(2);
        }
        return phase() == 2 && random.nextInt(3) == 0 ? 2 : 1;
    }

    /** 範囲の中で、いちばん遠い人（{@code sight}：見えている人だけ）。 */
    @Nullable
    private ServerPlayer farthest(List<ServerPlayer> players, double min, double max, boolean sight) {
        ServerPlayer best = null;
        double bestDistance = -1;
        for (ServerPlayer player : players) {
            double d = player.distanceTo(this);
            if (d >= min && d <= max && (!sight || hasLineOfSight(player)) && d > bestDistance) {
                best = player;
                bestDistance = d;
            }
        }
        return best;
    }

    /** その所が、後ろの扇形（半分の角度 {@code halfAngle}）の中か。 */
    private boolean behind(Vec3 point, double halfAngle) {
        return !inFront(point, 180.0 - halfAngle);
    }

    /** 部屋の参加者のうち、狙える人（倒れている人・見ているだけの人は除く）。 */
    private List<ServerPlayer> targets(ServerLevel level) {
        List<ServerPlayer> list = new ArrayList<>();
        BossRoom room = room();
        if (room == null) {
            for (ServerPlayer player : level.players()) {
                if (player.distanceTo(this) < 32 && !player.isCreative() && !player.isSpectator()) {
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

    private boolean tipped(String key) {
        return !tips.add(key);
    }

    private void tipOnce(String key) {
        if (!tipped(key)) {
            tip("boss.amemaru.veldhorn.tip." + key);
        }
    }

    /** 参加者みなに、画面の下の一行で知らせる。 */
    private void tell(Component message) {
        BossRoom room = room();
        if (room == null) {
            return;
        }
        for (ServerPlayer player : room.participants()) {
            player.displayClientMessage(message, true);
        }
    }

    private void strikeAway(ServerPlayer player, double power, double horizontal, double lift) {
        if (EnemyCombat.strike(this, player, power, null)) {
            Vec3 away = player.position().subtract(position()).multiply(1, 0, 1);
            Vec3 push = away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize().scale(horizontal);
            player.push(push.x, lift, push.z);
            player.hurtMarked = true;
        }
    }

    // ---- 角の薙ぎ払い（前の扇形）

    private void startSweep(EnemyDef.Skill sweep) {
        action = Action.SWEEP;
        timer = Math.max(1, sweep.windupTicks());
        getNavigation().stop();
        chargeYaw = getYRot();
        setBusy(timer + 10);
        setTelegraph(TELEGRAPH_CONE, timer, getYRot(), (float) sweep.range(), (float) sweep.param("angle", 120.0));
        playAction("attack");
        setCast("sweep", timer);
    }

    private void tickSweep(ServerLevel level) {
        getNavigation().stop();
        // 地面の扇形と同じ向きのまま打つ
        lockRotation();
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill sweep = sweepSkill();
        double half = sweep.param("angle", 120.0) / 2.0;
        for (ServerPlayer player : targets(level)) {
            if (player.distanceTo(this) <= sweep.range() + 0.6 && inFront(player.position(), half)) {
                strikeAway(player, sweep.power(), 0.8, 0.25);
            }
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ATTACK, SoundSource.HOSTILE, 1.4F, 0.8F);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, getX() + getLookAngle().x * 2.5, getY() + 1.5, getZ() + getLookAngle().z * 2.5,
                3, 1.0, 0.3, 1.0, 0.0);
        startCooldown("sweep", cooldown(sweep));
        impactFx("sweep");  // 11月27日：当たった瞬間の演出
        clearTelegraph();
        action = Action.NONE;
    }

    // ---- 角の突き上げ（前のまっすぐな帯。打ち上げる）

    private void startUpthrust(EnemyDef.Skill upthrust) {
        action = Action.UPTHRUST;
        timer = Math.max(1, upthrust.windupTicks());
        getNavigation().stop();
        chargeYaw = getYRot();
        setBusy(timer + 12);
        setTelegraph(TELEGRAPH_LINE, timer, chargeYaw, (float) upthrust.range(), (float) upthrust.param("width", 2.6));
        playAction("skill_upthrust");
    }

    private void tickUpthrust(ServerLevel level) {
        getNavigation().stop();
        lockRotation();
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill upthrust = upthrustSkill();
        Vec3 dir = Vec3.directionFromRotation(0.0F, chargeYaw).normalize();
        double half = upthrust.param("width", 2.6) / 2.0;
        for (ServerPlayer player : targets(level)) {
            Vec3 rel = player.position().subtract(position());
            double along = rel.x * dir.x + rel.z * dir.z;
            double side = Math.abs(rel.x * dir.z - rel.z * dir.x);
            if (along >= -0.5 && along <= upthrust.range() + 0.5 && side <= half + 0.4) {
                if (EnemyCombat.strike(this, player, upthrust.power(), null)) {
                    player.push(dir.x * 0.3, upthrust.param("lift", 0.9), dir.z * 0.3);
                    player.hurtMarked = true;
                }
            }
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ATTACK, SoundSource.HOSTILE, 1.4F, 0.6F);
        for (int i = 1; i <= 6; i++) {
            double d = upthrust.range() * i / 6.0;
            level.sendParticles(ParticleTypes.CRIT, getX() + dir.x * d, getY() + 0.3, getZ() + dir.z * d, 4, 0.4, 0.5, 0.4, 0.15);
        }
        startCooldown("upthrust", cooldown(upthrust));
        impactFx("upthrust");  // 11月27日：当たった瞬間の演出
        clearTelegraph();
        action = Action.RECOVER;
        timer = 6;
    }

    // ---- 後ろ蹴り（後ろの扇形）

    private void startKick(EnemyDef.Skill kick) {
        action = Action.KICK;
        timer = Math.max(1, kick.windupTicks());
        getNavigation().stop();
        chargeYaw = getYRot();
        behindTicks = 0;
        setBusy(timer + 10);
        setTelegraph(TELEGRAPH_CONE, timer, getYRot() + 180.0F, (float) kick.range(), (float) kick.param("angle", 140.0));
        playAction("skill_kick");
        tipOnce("kick");
    }

    private void tickKick(ServerLevel level) {
        getNavigation().stop();
        lockRotation();
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill kick = kickSkill();
        double half = kick.param("angle", 140.0) / 2.0;
        for (ServerPlayer player : targets(level)) {
            if (player.distanceTo(this) <= kick.range() + 0.6 && behind(player.position(), half)) {
                strikeAway(player, kick.power(), kick.param("push", 1.3), 0.4);
            }
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.HORSE_ANGRY, SoundSource.HOSTILE, 1.4F, 0.5F);
        Vec3 back = getLookAngle().multiply(-1, 0, -1).normalize();
        level.sendParticles(ParticleTypes.CLOUD, getX() + back.x * 2.5, getY() + 0.4, getZ() + back.z * 2.5, 12, 1.0, 0.2, 1.0, 0.04);
        startCooldown("kick", cooldown(kick));
        impactFx("kick");  // 11月27日：当たった瞬間の演出
        clearTelegraph();
        action = Action.NONE;
    }

    // ---- 突進（地面に通り道の線）

    private void startCharge(LivingEntity target, EnemyDef.Skill charge) {
        getNavigation().stop();
        faceTowards(target.position());
        chargeYaw = getYRot();
        chargeDir = Vec3.directionFromRotation(0.0F, chargeYaw).normalize();
        chargeLength = Math.min(charge.range(), distanceTo(target) + 4.0);
        double windup = charge.windup() * (phase() >= 2 ? 0.78 : 1.0);
        timer = Math.max(8, ticks(windup));
        traveled = 0.0;
        hit.clear();
        action = Action.CHARGE_WINDUP;
        setBusy(timer + 80);
        setTelegraph(TELEGRAPH_LINE, timer, chargeYaw, (float) chargeLength, (float) charge.param("width", 1.6));
        playAction("skill_charge");
        if (phase() == 1) {
            tipOnce("charge");
        }
    }

    private void lockRotation() {
        setYRot(chargeYaw);
        setYBodyRot(chargeYaw);
        setYHeadRot(chargeYaw);
    }

    private void tickChargeWindup(ServerLevel level) {
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        lockRotation();
        if (timer % 6 == 0) {
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.1, getZ(), 4, 0.6, 0.05, 0.6, 0.02);
        }
        if (--timer <= 0) {
            action = Action.CHARGING;
            impactFx("charge");  // 11月27日：当たった瞬間の演出
            clearTelegraph();
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.4F, 1.3F);
        }
    }

    private void tickCharging(ServerLevel level) {
        EnemyDef.Skill charge = chargeSkill();
        double speed = charge.param("speed", 1.5);
        lockRotation();
        setDeltaMovement(chargeDir.x * speed, getDeltaMovement().y, chargeDir.z * speed);
        hasImpulse = true;
        traveled += speed;
        double width = charge.param("width", 1.6);
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.2, getZ(), 3, 0.5, 0.05, 0.5, 0.02);
        for (ServerPlayer player : targets(level)) {
            if (player.getBoundingBox().intersects(getBoundingBox().inflate(width * 0.5, 0.0, width * 0.5)) && hit.add(player.getUUID())) {
                if (EnemyCombat.strike(this, player, charge.power(), null)) {
                    player.push(chargeDir.x * 1.4, 0.5, chargeDir.z * 1.4);
                    player.hurtMarked = true;
                }
            }
        }
        boolean wall = horizontalCollision;
        if (traveled >= chargeLength || wall) {
            setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
            Stone stone = wall ? stoneNear(position(), getBbWidth() * 0.5 + 2.4) : null;
            if (stone != null) {
                // 11月30日：立石に突っ込んだ：立石は砕け、壁より長く動けない（環境を使う）
                breakStone(level, stone);
                action = Action.STUNNED;
                stoneStun = true;
                timer = ticks(stonesSkill().param("stun", 4.0));
                setBusy(timer + 5);
                tipOnce("stone");
                startCooldown("charge", cooldown(charge));
            } else if (wall) {
                // 壁にぶつかった：しばらく動けない（攻める好機）
                action = Action.STUNNED;
                stoneStun = false;
                timer = ticks(charge.param("stun", 2.5));
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.0F, 0.5F);
                level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 2.5, getZ(), 20, 0.8, 0.4, 0.8, 0.1);
                tipOnce("stun");
                startCooldown("charge", cooldown(charge));
            } else if (--chargesLeft > 0) {
                // 第2段階から：続けてもう一度
                List<ServerPlayer> players = targets(level);
                if (!players.isEmpty()) {
                    startCharge(players.get(random.nextInt(players.size())), charge);
                    return;
                }
                finishCharge(charge);
            } else {
                finishCharge(charge);
            }
        }
    }

    private void finishCharge(EnemyDef.Skill charge) {
        action = Action.RECOVER;
        timer = ticks(charge.param("recover", 0.8));
        startCooldown("charge", cooldown(charge));
    }

    private void tickStunned(ServerLevel level) {
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        if (timer % 10 == 0) {
            level.sendParticles(ParticleTypes.CRIT, getX(), getY() + getBbHeight() + 0.3, getZ(), 4, 0.4, 0.1, 0.4, 0.05);
        }
        if (--timer <= 0) {
            action = Action.NONE;
            stoneStun = false;
            clearBusy();
        }
    }

    /** 技のあとの、短い立て直し（動かない）。 */
    private void tickRecover() {
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        if (--timer <= 0) {
            action = Action.NONE;
            clearBusy();
        }
    }

    // ---- 踏みつけ（まわりの円）

    private void startStomp(EnemyDef.Skill stomp) {
        action = Action.STOMP;
        timer = Math.max(1, stomp.windupTicks());
        getNavigation().stop();
        setBusy(timer + 10);
        setTelegraph(TELEGRAPH_CIRCLE, timer, getYRot(), (float) stomp.range());
        playAction("skill_stomp");
        tipOnce("stomp");
    }

    private void tickStomp(ServerLevel level) {
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill stomp = stompSkill();
        for (ServerPlayer player : targets(level)) {
            if (player.distanceTo(this) <= stomp.range() + 0.5) {
                strikeAway(player, stomp.power(), 0.6, 0.6);
            }
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.8F, 0.6F);
        for (int i = 0; i < 24; i++) {
            double a = i / 24.0 * Math.PI * 2.0;
            level.sendParticles(ParticleTypes.POOF, getX() + Math.cos(a) * stomp.range() * 0.8, getY() + 0.1,
                    getZ() + Math.sin(a) * stomp.range() * 0.8, 1, 0.1, 0.0, 0.1, 0.01);
        }
        startCooldown("stomp", cooldown(stomp));
        impactFx("stomp");  // 11月27日：当たった瞬間の演出
        clearTelegraph();
        action = Action.NONE;
    }

    // ---- 大跳躍（降りる所に円を出し、跳んで降りる）

    private void startLeap(ServerLevel level, ServerPlayer target, EnemyDef.Skill leap) {
        action = Action.LEAP_WINDUP;
        timer = Math.max(8, ticks(leap.windup() * (phase() >= 2 ? 0.85 : 1.0)));
        leapAir = Math.max(8, ticks(leap.param("air", 0.8)));
        getNavigation().stop();
        leapFrom = position();
        leapTo = landingSpot(target.position());
        leapTicks = 0;
        faceTowards(leapTo);
        chargeYaw = getYRot();
        setBusy(timer + leapAir + 30);
        GroundMarker.place(level, leapTo, (float) leap.param("radius", 4.0), timer + leapAir);
        playAction("skill_leap");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.4F, 0.6F);
        tipOnce("leap");
    }

    /** 降りる所（ねらった人の足もと。部屋の壁の近くなら、部屋の中へ寄せる。高さはボスの足もと＝部屋の床）。 */
    private Vec3 landingSpot(Vec3 target) {
        Vec3 at = new Vec3(target.x, getY(), target.z);
        BossRoom room = room();
        if (room != null) {
            Vec3 center = room.arenaCenter();
            double limit = Math.max(2.0, room.def().arenaRadius() - 4.0);
            Vec3 flat = new Vec3(at.x - center.x, 0.0, at.z - center.z);
            if (flat.length() > limit) {
                flat = flat.normalize().scale(limit);
                at = new Vec3(center.x + flat.x, getY(), center.z + flat.z);
            }
        }
        return at;
    }

    private void tickLeapWindup(ServerLevel level) {
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        lockRotation();
        if (timer % 5 == 0) {
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.1, getZ(), 5, 0.8, 0.05, 0.8, 0.02);
        }
        if (--timer <= 0) {
            action = Action.LEAPING;
            leapFrom = position();
            leapTicks = 0;
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.HORSE_JUMP, SoundSource.HOSTILE, 1.6F, 0.5F);
        }
    }

    private void tickLeaping(ServerLevel level) {
        EnemyDef.Skill leap = leapSkill();
        leapTicks++;
        double t = Math.min(1.0, leapTicks / (double) leapAir);
        double height = leap.param("height", 6.0);
        double y = Mth.lerp(t, leapFrom.y, leapTo.y) + 4.0 * height * t * (1.0 - t);
        lockRotation();
        setPos(Mth.lerp(t, leapFrom.x, leapTo.x), y, Mth.lerp(t, leapFrom.z, leapTo.z));
        setDeltaMovement(Vec3.ZERO);
        resetFallDistance();
        if (t < 1.0) {
            return;
        }
        // 降りた：円の中の人を打つ
        double radius = leap.param("radius", 4.0);
        impactFx("leap", TELEGRAPH_CIRCLE, leapTo, 0.0F, (float) radius, 0.0F);  // 11月27日：当たった瞬間の演出
        for (ServerPlayer player : targets(level)) {
            double dx = player.getX() - leapTo.x;
            double dz = player.getZ() - leapTo.z;
            if (dx * dx + dz * dz <= (radius + 0.5) * (radius + 0.5) && Math.abs(player.getY() - leapTo.y) < 3.0) {
                strikeAway(player, leap.power(), 0.9, 0.5);
            }
        }
        level.playSound(null, leapTo.x, leapTo.y, leapTo.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.2F, 0.5F);
        level.playSound(null, leapTo.x, leapTo.y, leapTo.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.8F, 0.4F);
        level.sendParticles(ParticleTypes.EXPLOSION, leapTo.x, leapTo.y + 0.5, leapTo.z, 3, 1.0, 0.2, 1.0, 0.0);
        for (int i = 0; i < 32; i++) {
            double a = i / 32.0 * Math.PI * 2.0;
            level.sendParticles(ParticleTypes.POOF, leapTo.x + Math.cos(a) * radius, leapTo.y + 0.1, leapTo.z + Math.sin(a) * radius,
                    1, 0.1, 0.0, 0.1, 0.02);
        }
        startCooldown("leap", cooldown(leap));
        action = Action.RECOVER;
        timer = ticks(leap.param("recover", 0.7));
    }

    // ---- 根の牙（みんなの足もとの円。第3段階からは2回。11月30日：第2段階からは根の絡み）

    private void startRoots(ServerLevel level, EnemyDef.Skill roots) {
        action = Action.ROOTS;
        rootWaves = phase() >= 3 ? (int) Math.round(roots.param("waves_enraged", 2.0)) : 1;
        getNavigation().stop();
        playAction("skill_roots");
        setCast("roots", Math.max(8, roots.windupTicks()));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.2F, 1.1F);
        placeRoots(level, roots, Math.max(8, roots.windupTicks()));
        tipOnce("roots");
    }

    /** みんなの足もとに円を置く（{@code delay} のあと牙が出る）。 */
    private void placeRoots(ServerLevel level, EnemyDef.Skill roots, int delay) {
        rootSpots.clear();
        timer = delay;
        float radius = (float) roots.param("radius", 2.2);
        for (ServerPlayer player : targets(level)) {
            if (player.distanceTo(this) <= roots.range()) {
                Vec3 at = new Vec3(player.getX(), getY(), player.getZ());
                rootSpots.add(at);
                GroundMarker.place(level, at, radius, delay);
            }
        }
        setBusy(delay + 20);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.4F, 0.6F);
    }

    private void tickRoots(ServerLevel level) {
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill roots = rootsSkill();
        double radius = roots.param("radius", 2.2);
        boolean binding = phase() >= (int) Math.round(roots.param("bind_phase", 2.0));
        int bindTicks = ticks(roots.param(alone() ? "bind_seconds_alone" : "bind_seconds", alone() ? 1.0 : 2.0));
        Set<UUID> struck = new HashSet<>();
        BlockParticleOption dirt = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState());
        BlockParticleOption moss = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MOSS_BLOCK.defaultBlockState());
        for (Vec3 spot : rootSpots) {
            impactFx("roots", TELEGRAPH_CIRCLE, spot, 0.0F, (float) radius, 0.0F);  // 11月27日：当たった瞬間の演出
            for (ServerPlayer player : targets(level)) {
                double dx = player.getX() - spot.x;
                double dz = player.getZ() - spot.z;
                if (dx * dx + dz * dz <= (radius + 0.4) * (radius + 0.4) && Math.abs(player.getY() - spot.y) < 3.0
                        && struck.add(player.getUUID())) {
                    if (EnemyCombat.strike(this, player, roots.power(), null)) {
                        if (binding) {
                            bind(player, bindTicks);
                        } else {
                            player.push(0.0, roots.param("lift", 0.8), 0.0);
                            player.hurtMarked = true;
                        }
                    }
                }
            }
            level.sendParticles(dirt, spot.x, spot.y + 0.4, spot.z, 30, radius * 0.4, 0.5, radius * 0.4, 0.15);
            level.sendParticles(moss, spot.x, spot.y + 0.8, spot.z, 16, radius * 0.3, 0.6, radius * 0.3, 0.1);
            level.sendParticles(ParticleTypes.CRIT, spot.x, spot.y + 1.0, spot.z, 10, radius * 0.3, 0.6, radius * 0.3, 0.2);
            level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.HOSTILE, 1.0F, 0.7F);
        }
        if (--rootWaves > 0) {
            // 第3段階：みんなの今の足もとに、もう一度
            placeRoots(level, roots, Math.max(8, ticks(roots.param("wave_gap", 0.8))));
            return;
        }
        rootSpots.clear();
        startCooldown("roots", cooldown(roots));
        action = Action.RECOVER;
        timer = 8;
    }

    // ---- 根の絡み（11月30日：第2段階から。当たると動けない。仲間がそばでしゃがむか、清めでほどける）

    /** 根に絡める（{@code ticks} の間、動けない）。 */
    public void bind(ServerPlayer player, int ticks) {
        AfflictionService.root(player, ticks, this);
        bound.put(player, ticks);
        player.displayClientMessage(Component.translatable("boss.amemaru.veldhorn.bound").withStyle(ChatFormatting.DARK_GREEN), true);
        tipOnce("bind");
    }

    /**
     * 根に絡まれた人を数える。時間が来た・清めでほどけた人は外し、そばで仲間がしゃがんでいれば、根をほどく（手をつなぐ）。
     * {@code helpers}：手を貸せる人（自動テストは、ここに人を渡して確かめる）。
     */
    public void tickBinds(ServerLevel level, List<ServerPlayer> helpers) {
        if (bound.isEmpty()) {
            return;
        }
        double range = rootsSkill().param("free_range", 2.2);
        BlockParticleOption root = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.HANGING_ROOTS.defaultBlockState());
        Iterator<Map.Entry<ServerPlayer, Integer>> it = bound.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<ServerPlayer, Integer> entry = it.next();
            ServerPlayer player = entry.getKey();
            int left = entry.getValue() - 1;
            if (left <= 0 || player.isRemoved() || !player.isAlive() || !AfflictionService.rooted(player)) {
                it.remove();
                continue;
            }
            entry.setValue(left);
            ServerPlayer helper = null;
            for (ServerPlayer other : helpers) {
                if (frees(player, other, range)) {
                    helper = other;
                    break;
                }
            }
            if (helper != null) {
                player.removeEffect(ModEffects.ROOTED.get());
                StatusService.sync(player, StatusFxS2C.Event.CLEANSED);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.5, 0.5, 0.5, 0.0);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS,
                        1.0F, 1.4F);
                player.displayClientMessage(Component.translatable("boss.amemaru.veldhorn.freed", helper.getDisplayName())
                        .withStyle(ChatFormatting.GREEN), true);
                helper.displayClientMessage(Component.translatable("boss.amemaru.veldhorn.freed_other", player.getDisplayName())
                        .withStyle(ChatFormatting.GREEN), true);
                it.remove();
            } else if (left % 4 == 0) {
                level.sendParticles(root, player.getX(), player.getY() + 0.4, player.getZ(), 6, 0.4, 0.3, 0.4, 0.0);
            }
        }
    }

    /** {@code helper} が、根に絡まれた {@code bound} をほどけるか（そばでしゃがんでいる仲間。倒れている人は手を貸せない）。 */
    public static boolean frees(ServerPlayer bound, ServerPlayer helper, double range) {
        return helper != bound && helper.isAlive() && !helper.isSpectator() && helper.isShiftKeyDown() && !BossRoom.isDown(helper)
                && helper.level() == bound.level() && helper.distanceTo(bound) <= range;
    }

    /** 根に絡まれている人の数（自動テスト）。 */
    public int boundCount() {
        return bound.size();
    }

    private void unbindAll() {
        for (ServerPlayer player : bound.keySet()) {
            if (player.isAlive() && !player.isRemoved()) {
                player.removeEffect(ModEffects.ROOTED.get());
                StatusService.sync(player, StatusFxS2C.Event.NONE);
            }
        }
        bound.clear();
    }

    // ---- 角笛（群れを呼ぶ。11月30日：第2段階のはじめは若い長も。第3段階のはじめは少しだけ）

    private void startRoar(ServerLevel level, boolean withBellwether) {
        action = Action.ROAR;
        callWithBellwether = withBellwether;
        timer = 40;
        clearTelegraph();
        setTelegraph(TELEGRAPH_ALERT, 40, getYRot(), 0.0F);
        playAction("skill_roar");
        setCast("roar", 40);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2.0F, 0.7F);
    }

    private void tickRoar(ServerLevel level) {
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        action = Action.NONE;
        clearBusy();
        EnemyDef.Skill call = callSkill();
        BossRoom room = room();
        int participants = room == null ? 1 : room.participants().size();
        int count = Math.min((int) call.param("max", 6.0), (int) call.param("count", 2.0) + participants * (int) call.param("per_player", 1.0));
        if (!callWithBellwether) {
            count = Math.max(2, count / 2);
        }
        List<ServerPlayer> players = targets(level);
        for (int i = 0; i < count; i++) {
            summon(level, call, null, players);
        }
        if (callWithBellwether) {
            int wethers = participants >= (int) Math.round(call.param("crowd", 4.0))
                    ? (int) Math.round(call.param("bellwether_crowd", 2.0)) : (int) Math.round(call.param("bellwether", 1.0));
            for (int i = 0; i < wethers; i++) {
                Tsunomofu wether = summon(level, call, BELLWETHER, players);
                if (wether != null) {
                    bellwethers.add(wether.getUUID());
                }
            }
            tipOnce("fur_guard");
        }
        tip("boss.amemaru.veldhorn.tip.call");
    }

    /** ツノモフを1匹呼ぶ（{@code variant}：若い長など）。 */
    @Nullable
    private Tsunomofu summon(ServerLevel level, EnemyDef.Skill call, @Nullable net.minecraft.resources.ResourceLocation variant,
            List<ServerPlayer> players) {
        Tsunomofu mofu = ModEntities.TSUNOMOFU.get().create(level);
        if (mofu == null) {
            return null;
        }
        if (variant != null) {
            mofu.setVariant(variant);
        }
        BossRoom room = room();
        double a = random.nextDouble() * Math.PI * 2.0;
        double r = variant != null ? 4.0 + random.nextDouble() * 3.0 : 4.0 + random.nextDouble() * call.range();
        Vec3 at = variant != null ? position().add(Math.cos(a) * r, 0.0, Math.sin(a) * r)
                : room != null ? room.arenaCenter().add(Math.cos(a) * r, 0.0, Math.sin(a) * r)
                : position().add(Math.cos(a) * r, 0.0, Math.sin(a) * r);
        BlockPos ground = BlockPos.containing(at.x, getY() + 3, at.z);
        int y = ground.getY();
        while (y > getY() - 6 && level.getBlockState(new BlockPos(ground.getX(), y - 1, ground.getZ())).isAir()) {
            y--;
        }
        mofu.moveTo(at.x, y, at.z, random.nextFloat() * 360.0F, 0.0F);
        mofu.setHome(new BlockPos(ground.getX(), y, ground.getZ()));
        mofu.setTransient(true);
        level.addFreshEntity(mofu);
        summoned.add(mofu.getUUID());
        level.sendParticles(ParticleTypes.POOF, at.x, y + 0.5, at.z, 8, 0.4, 0.4, 0.4, 0.02);
        if (!players.isEmpty()) {
            mofu.addThreat(players.get(random.nextInt(players.size())), 5.0);
        }
        return mofu;
    }

    // ---- 毛皮の守り（11月30日：鈴つきの若い長が生きて主のそばにいる間）

    private void tickGuard(ServerLevel level) {
        if (bellwethers.isEmpty()) {
            guarded = false;
            return;
        }
        if (tickCount % 5 == 0) {
            updateGuard(level, tickCount % 10 == 0, tickCount % 60 == 0);
        }
    }

    /** 若い長を数え直す（{@code thread}：主への光の糸を出す。{@code bell}：鈴を鳴らす）。 */
    private void updateGuard(ServerLevel level, boolean thread, boolean bell) {
        EnemyDef.Skill call = callSkill();
        double radius = call.param("guard_radius", 12.0);
        boolean now = false;
        Iterator<UUID> it = bellwethers.iterator();
        while (it.hasNext()) {
            Entity entity = level.getEntity(it.next());
            if (!(entity instanceof AmemaruMob wether) || !wether.isAlive()) {
                it.remove();
                continue;
            }
            if (wether.distanceTo(this) <= radius) {
                now = true;
                if (thread) {
                    // 若い長から主へ、鈴の光の糸
                    Vec3 from = wether.position().add(0.0, wether.getBbHeight() * 0.8, 0.0);
                    Vec3 to = position().add(0.0, getBbHeight() * 0.6, 0.0);
                    for (int i = 1; i <= 8; i++) {
                        Vec3 p = from.lerp(to, i / 9.0);
                        level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
                    }
                }
            }
            if (bell) {
                level.playSound(null, wether.getX(), wether.getY(), wether.getZ(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.HOSTILE,
                        1.4F, 1.2F);
                level.sendParticles(ParticleTypes.NOTE, wether.getX(), wether.getY() + wether.getBbHeight() + 0.4, wether.getZ(), 2, 0.3, 0.1,
                        0.3, 0.0);
            }
        }
        if (guarded && !now && guardSeen) {
            tell(Component.translatable("boss.amemaru.veldhorn.guard_lost").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
        if (now) {
            guardSeen = true;
        }
        guarded = now;
    }

    /** 毛皮の守りが効いているか（自動テスト）。 */
    public boolean guarded() {
        return guarded;
    }

    /** 自動テスト：若い長を、毛皮の守りの数に入れる。 */
    public void addBellwetherForTest(AmemaruMob wether) {
        bellwethers.add(wether.getUUID());
        guardSeen = false;
        guarded = false;
    }

    /** 自動テスト：毛皮の守りを、今すぐ数え直す。 */
    public void refreshGuardForTest() {
        if (level() instanceof ServerLevel level) {
            updateGuard(level, false, false);
        }
    }

    // ---- 大地の咆哮（11月25日。11月30日：HP65%・30%。2回目は大地裂き）

    private void startEarthRoar(ServerLevel level, EnemyDef.Skill earth, boolean split) {
        action = Action.EARTH_ROAR;
        splitting = split;
        timer = Math.max(20, earth.windupTicks());
        roarDamage = 0.0;
        roarNeeded = getEnemyMaxHp() * earth.param("break", 2.5) / 100.0;
        getNavigation().stop();
        setBusy(timer + 10);
        clearTelegraph();
        setTelegraph(TELEGRAPH_ALERT, timer, getYRot(), 0.0F);
        playAction("skill_roar");
        setCast("earth_roar", timer);
        line(split ? "boss.amemaru.veldhorn.line.earth_split" : "boss.amemaru.veldhorn.line.earth_roar");
        tipOnce("earth_roar");
        discardRoarMarker();
        BossRoom room = room();
        Vec3 center = room != null ? room.arenaCenter() : position();
        roarMarker = jp.amemaru.lostconnection.entity.GroundMarker.place(level, new Vec3(center.x, getY(), center.z),
                (float) Math.min(28.0, earth.range()), timer);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2.4F, 0.5F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 2.0F, 0.5F);
        updateRoarStatus();
    }

    private void tickEarthRoar(ServerLevel level) {
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        Vec3 head = position().add(getLookAngle().multiply(1.0, 0.0, 1.0).scale(1.6)).add(0.0, getBbHeight() * 0.8, 0.0);
        if (timer % 3 == 0) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, head.x, head.y, head.z, 6, 0.5, 0.3, 0.5, 0.2);
            level.sendParticles(ParticleTypes.END_ROD, head.x, head.y + 0.4, head.z, 2, 0.3, 0.3, 0.3, 0.02);
        }
        if (timer % 20 == 0) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()), getX(), getY() + 0.1, getZ(),
                    30, 4.0, 0.1, 4.0, 0.2);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 2.0F, 0.6F);
        }
        if (timer % 5 == 0) {
            updateRoarStatus();
        }
        if (roarDamage >= roarNeeded) {
            interruptEarthRoar(level);
            return;
        }
        if (--timer > 0) {
            return;
        }
        releaseEarthRoar(level);
    }

    /** 「大地の咆哮まで N 秒 ― 角を打って止めろ（あと M%）」 */
    private void updateRoarStatus() {
        int left = roarNeeded <= 0 ? 0 : (int) Math.ceil(Math.max(0.0, roarNeeded - roarDamage) / roarNeeded * 100.0);
        setStatus("earth_roar:" + left, (timer + 19) / 20);
    }

    /** 止めた：角が折れて倒れ、しばらく弱る。 */
    private void interruptEarthRoar(ServerLevel level) {
        EnemyDef.Skill earth = earthRoarSkill();
        discardRoarMarker();
        clearTelegraph();
        action = Action.STUNNED;
        stoneStun = false;
        splitting = false;
        timer = ticks(earth.param("stun", 5.0));
        weakTicks = ticks(earth.param("weak_seconds", 8.0));
        setBusy(timer + 5);
        setStatus("open_horn", (weakTicks + 19) / 20);
        Vec3 head = position().add(0.0, getBbHeight() * 0.8, 0.0);
        level.sendParticles(ParticleTypes.EXPLOSION, head.x, head.y, head.z, 2, 0.5, 0.3, 0.5, 0.0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()), head.x, head.y, head.z,
                40, 0.8, 0.5, 0.8, 0.3);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 2.0F, 0.6F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_STUNNED, SoundSource.HOSTILE, 2.0F, 0.8F);
        line("boss.amemaru.veldhorn.line.horn_broken");
        tell(Component.translatable("boss.amemaru.veldhorn.horn_broken", Math.round(earth.param("weak", 1.5) * 10.0) / 10.0)
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
    }

    /** 止められなかった：部屋じゅうに大地の衝撃（11月30日：立石の陰ではしのげる。2回目は広間が裂ける）。 */
    private void releaseEarthRoar(ServerLevel level) {
        EnemyDef.Skill earth = earthRoarSkill();
        Vec3 roarCenter = room() != null ? room().arenaCenter() : position();
        impactFx("earth_roar", TELEGRAPH_CIRCLE, new Vec3(roarCenter.x, getY(), roarCenter.z), 0.0F, (float) Math.min(28.0, earth.range()),
                0.0F);  // 11月27日：当たった瞬間の演出
        discardRoarMarker();
        clearTelegraph();
        action = Action.RECOVER;
        timer = 20;
        setStatus("", 0);
        double shelter = earth.param("shelter", 8.0);
        for (ServerPlayer player : targets(level)) {
            if (sheltered(position(), player.position(), shelter)) {
                player.displayClientMessage(Component.translatable("boss.amemaru.veldhorn.sheltered").withStyle(ChatFormatting.AQUA), true);
                continue;
            }
            strikeAway(player, earth.power(), 1.1, 0.5);
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN,
                    60, 1, false, true, true));
            player.displayClientMessage(Component.translatable("boss.amemaru.veldhorn.earth_roar_hit").withStyle(ChatFormatting.RED), true);
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 0.5, getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()), getX(), getY() + 0.2, getZ(),
                120, 10.0, 0.2, 10.0, 0.4);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.4F, 0.6F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2.4F, 0.4F);
        if (splitting) {
            splitGround(level, earth);
        }
        splitting = false;
    }

    private void discardRoarMarker() {
        if (roarMarker != null) {
            roarMarker.discard();
            roarMarker = null;
        }
    }

    // ---- 角の構え（11月30日：崩せる構え。AmemaruBoss#beginStance）

    private void startHornStance(ServerLevel level, EnemyDef.Skill horn) {
        action = Action.HORN_STANCE;
        getNavigation().stop();
        chargeYaw = getYRot();
        timer = Math.max(20, horn.windupTicks());
        setBusy(timer + 20);
        setTelegraph(TELEGRAPH_LINE, timer, chargeYaw, (float) horn.range(), (float) horn.param("width", 3.0));
        playAction("skill_horn_stance");
        setCast("horn_stance", timer);
        double percent = alone() ? horn.param("break_alone", 0.3) : horn.param("break", 0.6);
        beginStance(level, timer, getEnemyMaxHp() * percent / 100.0);
        tipOnce("horn_stance");
    }

    private void tickHornStance(ServerLevel level) {
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        lockRotation();
        if (timer % 3 == 0) {
            Vec3 head = position().add(getLookAngle().multiply(1.0, 0.0, 1.0).scale(2.0)).add(0.0, getBbHeight() * 0.45, 0.0);
            level.sendParticles(ParticleTypes.WAX_ON, head.x, head.y, head.z, 3, 0.4, 0.2, 0.4, 0.0);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, head.x, head.y, head.z, 2, 0.3, 0.2, 0.3, 0.05);
        }
        if (timer % 10 == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.6F, 1.7F);
        }
        timer--;
        int result = tickStance();
        if (result == STANCE_BROKEN) {
            breakHornStance(level);
        } else if (result == STANCE_DONE) {
            releaseHornStance(level);
        }
    }

    /** 構えを崩された：よろめく（攻めどき。2人以上で崩すと長い）。 */
    private void breakHornStance(ServerLevel level) {
        EnemyDef.Skill horn = hornSkill();
        clearTelegraph();
        staggerTogether = stanceHitterCount() >= 2;
        action = Action.STAGGERED;
        timer = ticks(horn.param(staggerTogether ? "stagger_together" : "stagger", staggerTogether ? 3.5 : 2.5));
        setBusy(timer + 5);
        playAction("skill_staggered");
        hornBreaks++;
        hornChainPending = false;
        hornChained = false;
        startCooldown("horn_stance", cooldown(horn));
        Vec3 head = position().add(getLookAngle().multiply(1.0, 0.0, 1.0).scale(2.0)).add(0.0, getBbHeight() * 0.5, 0.0);
        level.sendParticles(ParticleTypes.CRIT, head.x, head.y, head.z, 30, 0.8, 0.5, 0.8, 0.3);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MOSS_BLOCK.defaultBlockState()), head.x, head.y, head.z,
                24, 0.8, 0.5, 0.8, 0.2);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.4F, 0.7F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_STUNNED, SoundSource.HOSTILE, 1.8F, 1.0F);
        tell(Component.translatable(staggerTogether ? "boss.amemaru.veldhorn.stance_broken_together" : "boss.amemaru.veldhorn.stance_broken",
                Math.round(horn.param("weak", 1.2) * 10.0) / 10.0).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
    }

    /** 崩されなかった：前へ大きな突き上げ。第3段階は、続けてもう一度構える。 */
    private void releaseHornStance(ServerLevel level) {
        EnemyDef.Skill horn = hornSkill();
        Vec3 dir = Vec3.directionFromRotation(0.0F, chargeYaw).normalize();
        double half = horn.param("width", 3.0) / 2.0;
        for (ServerPlayer player : targets(level)) {
            Vec3 rel = player.position().subtract(position());
            double along = rel.x * dir.x + rel.z * dir.z;
            double side = Math.abs(rel.x * dir.z - rel.z * dir.x);
            if (along >= -0.5 && along <= horn.range() + 0.5 && side <= half + 0.4 && Math.abs(rel.y) < 3.0) {
                if (EnemyCombat.strike(this, player, horn.power(), null)) {
                    player.push(dir.x * 0.5, horn.param("lift", 1.0), dir.z * 0.5);
                    player.hurtMarked = true;
                }
            }
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ATTACK, SoundSource.HOSTILE, 1.8F, 0.5F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.8F, 0.8F);
        for (int i = 1; i <= 8; i++) {
            double d = horn.range() * i / 8.0;
            level.sendParticles(ParticleTypes.CRIT, getX() + dir.x * d, getY() + 0.4, getZ() + dir.z * d, 5, 0.5, 0.6, 0.5, 0.2);
        }
        impactFx("horn_stance");  // 当たった瞬間の演出（11月27日の決まり）
        clearTelegraph();
        hornReleases++;
        startCooldown("horn_stance", cooldown(horn));
        action = Action.RECOVER;
        timer = 10;
        if (phase() >= 3 && !hornChained) {
            hornChained = true;
            hornChainPending = true;
        } else {
            hornChained = false;
        }
    }

    private void tickStaggered(ServerLevel level) {
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        if (timer % 8 == 0) {
            level.sendParticles(ParticleTypes.CRIT, getX(), getY() + getBbHeight() + 0.3, getZ(), 5, 0.5, 0.1, 0.5, 0.05);
        }
        if (--timer <= 0) {
            action = Action.NONE;
            staggerTogether = false;
            clearBusy();
        }
    }

    /** 自動テスト：角の構えの途中か・よろめいているか・止めた数・打った数。 */
    public boolean hornStancing() {
        return action == Action.HORN_STANCE;
    }

    public boolean staggered() {
        return action == Action.STAGGERED;
    }

    public int hornBreaks() {
        return hornBreaks;
    }

    public int hornReleases() {
        return hornReleases;
    }

    // ---- 群れ走り（11月30日：大技をボスの形に。広間を横切る群れの帯）

    private void startStampede(ServerLevel level, EnemyDef.Skill stampede) {
        action = Action.STAMPEDE;
        getNavigation().stop();
        int windup = Math.max(40, stampede.windupTicks()) + (alone() ? ticks(stampede.param("alone_extra", 1.0)) : 0);
        timer = windup;
        setBusy(windup + SWEEP_TICKS + 30);
        playAction("skill_stampede");
        setCast("stampede", windup);
        cue(level, Cue.AREA);
        line("boss.amemaru.veldhorn.line.stampede");
        tipOnce("stampede");
        BossRoom room = room();
        Vec3 center = room != null ? room.arenaCenter() : position();
        double radius = room != null ? Math.max(8.0, room.def().arenaRadius() - 5.5) : stampede.range();
        float yaw = (float) (random.nextInt(4) * 90.0 + (random.nextDouble() - 0.5) * 40.0);
        lanes.clear();
        lanes.addAll(lanes(new Vec3(center.x, getY(), center.z), yaw, radius, stampede.param("lane", 5.0), stampede.param("gap", 4.0),
                random.nextDouble()));
        for (Lane lane : lanes) {
            GroundMarker.placeLane(level, lane.start(), yaw, (float) lane.length(), (float) (lane.half() * 2.0), windup);
        }
        stampedeCooldown = cooldown(stampede);
    }

    /**
     * 広間（真ん中 {@code center}・半径 {@code radius}）を {@code yaw} の向きに横切る帯（幅 {@code width}、間 {@code gap}）。
     * {@code shift}（0〜1）で、帯の並びを横にずらす（毎回違う所が安全になる）。
     */
    public static List<Lane> lanes(Vec3 center, float yaw, double radius, double width, double gap, double shift) {
        List<Lane> list = new ArrayList<>();
        Vec3 dir = Vec3.directionFromRotation(0.0F, yaw).normalize();
        Vec3 side = new Vec3(-dir.z, 0.0, dir.x);
        double period = width + gap;
        for (double off = -radius + shift * period; off <= radius; off += period) {
            double mid = off + width / 2.0;
            if (Math.abs(mid) > radius - 1.0) {
                continue;
            }
            double chord = Math.sqrt(Math.max(0.0, radius * radius - mid * mid)) + 2.0;
            Vec3 start = center.add(side.scale(mid)).subtract(dir.scale(chord));
            list.add(new Lane(start, dir, chord * 2.0, width / 2.0));
        }
        return list;
    }

    /** その所が帯の上か（高さが3より離れていれば当たらない）。 */
    public static boolean inLane(Lane lane, Vec3 point) {
        Vec3 rel = point.subtract(lane.start());
        double along = rel.x * lane.dir().x + rel.z * lane.dir().z;
        double side = Math.abs(rel.x * lane.dir().z - rel.z * lane.dir().x);
        return along >= -0.5 && along <= lane.length() + 0.5 && side <= lane.half() + 0.4 && Math.abs(rel.y) < 3.0;
    }

    /** 帯の上の、群れの来る方（上流）に立石があり、その陰にいるか（立石から10ブロックまで）。 */
    public static boolean laneShelters(Lane lane, Vec3 stone, Vec3 point) {
        Vec3 rs = stone.subtract(lane.start());
        Vec3 rp = point.subtract(lane.start());
        double stoneAlong = rs.x * lane.dir().x + rs.z * lane.dir().z;
        double pointAlong = rp.x * lane.dir().x + rp.z * lane.dir().z;
        double stoneSide = rs.x * lane.dir().z - rs.z * lane.dir().x;
        double pointSide = rp.x * lane.dir().z - rp.z * lane.dir().x;
        return stoneAlong < pointAlong && pointAlong - stoneAlong <= 10.0 && Math.abs(stoneSide - pointSide) <= 1.5;
    }

    private void tickStampede(ServerLevel level) {
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        if (timer % 5 == 0) {
            BlockParticleOption dirt = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState());
            for (Lane lane : lanes) {
                level.sendParticles(dirt, lane.start().x, lane.start().y + 0.3, lane.start().z, 6, 1.2, 0.2, 1.2, 0.1);
                level.sendParticles(ParticleTypes.CLOUD, lane.start().x, lane.start().y + 0.5, lane.start().z, 3, 1.0, 0.3, 1.0, 0.02);
            }
        }
        if (timer % 10 == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_STEP, SoundSource.HOSTILE, 2.0F, 0.6F);
        }
        if (--timer > 0) {
            return;
        }
        // 走りだす：群れの先頭が、帯の上を手前から奥へ（1秒）
        hit.clear();
        sweepTicks = SWEEP_TICKS;
        action = Action.RECOVER;
        timer = SWEEP_TICKS + 10;
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2.0F, 0.8F);
    }

    /** 群れの先頭が通った所の人を打つ（立石の陰にいる人は無事）。 */
    private void tickSweepHerd(ServerLevel level) {
        if (sweepTicks <= 0 || lanes.isEmpty()) {
            return;
        }
        EnemyDef.Skill stampede = stampedeSkill();
        double before = 1.0 - sweepTicks / (double) SWEEP_TICKS;
        sweepTicks--;
        double now = 1.0 - sweepTicks / (double) SWEEP_TICKS;
        BlockParticleOption dirt = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COARSE_DIRT.defaultBlockState());
        List<ServerPlayer> players = targets(level);
        for (Lane lane : lanes) {
            Vec3 front = lane.start().add(lane.dir().scale(lane.length() * now));
            level.sendParticles(ParticleTypes.CLOUD, front.x, front.y + 0.6, front.z, 6, lane.half() * 0.6, 0.4, lane.half() * 0.6, 0.05);
            level.sendParticles(dirt, front.x, front.y + 0.3, front.z, 10, lane.half() * 0.6, 0.2, lane.half() * 0.6, 0.15);
            for (ServerPlayer player : players) {
                if (hit.contains(player.getUUID()) || !inLane(lane, player.position())) {
                    continue;
                }
                Vec3 rel = player.position().subtract(lane.start());
                double along = (rel.x * lane.dir().x + rel.z * lane.dir().z) / Math.max(1.0, lane.length());
                if (along < before - 0.05 || along > now + 0.02) {
                    continue;
                }
                boolean safe = false;
                for (Stone stone : stones) {
                    if (stone.standing() && laneShelters(lane, stone.center(), player.position())) {
                        safe = true;
                        break;
                    }
                }
                hit.add(player.getUUID());
                if (safe) {
                    player.displayClientMessage(Component.translatable("boss.amemaru.veldhorn.sheltered_herd").withStyle(ChatFormatting.AQUA),
                            true);
                    continue;
                }
                if (EnemyCombat.strike(this, player, stampede.power(), null)) {
                    double push = stampede.param("push", 1.2);
                    player.push(lane.dir().x * push, stampede.param("lift", 0.5), lane.dir().z * push);
                    player.hurtMarked = true;
                }
            }
        }
        if (sweepTicks % 4 == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.HORSE_GALLOP, SoundSource.HOSTILE, 2.0F, 0.7F);
        }
        if (sweepTicks == 0) {
            lanes.clear();
            hit.clear();
        }
    }

    /** 自動テスト：今の群れ走りの帯。 */
    public List<Lane> lanesNow() {
        return List.copyOf(lanes);
    }

    // ---- 立石（11月30日。広間の環境：突進を当てる・大地の咆哮と群れ走りの陰）

    /** 立石の数（参加の人数で4〜6本）。 */
    public static int stoneCount(EnemyDef.Skill stones, int players) {
        if (players >= (int) Math.round(stones.param("many", 5.0))) {
            return (int) Math.round(stones.param("count_many", 6.0));
        }
        if (players >= (int) Math.round(stones.param("mid", 3.0))) {
            return (int) Math.round(stones.param("count_mid", 5.0));
        }
        return (int) Math.round(stones.param("count", 4.0));
    }

    /** 立石の向き（度。0＝東、90＝南の門。門の前の道をふさがないように）。 */
    public static double[] stoneAngles(int count) {
        return switch (count) {
            case 5 -> new double[]{54, 126, 198, 270, 342};
            case 6 -> new double[]{0, 60, 120, 180, 240, 300};
            default -> new double[]{45, 135, 225, 315};
        };
    }

    /** 立石を立てる（前に戻しそこねた立石が残っていれば、先に片づける）。立てた数。 */
    public int placeStones(ServerLevel level, Vec3 center, int count) {
        restoreStones(level);
        double radius = stonesSkill().range();
        for (int n = 4; n <= 6; n++) {
            for (double angle : stoneAngles(n)) {
                clearLeftover(level, stoneBase(center, radius, angle));
            }
        }
        for (double angle : stoneAngles(count)) {
            Stone stone = new Stone(stoneBase(center, radius, angle), this);
            if (raise(level, stone)) {
                stones.add(stone);
            }
        }
        if (!stones.isEmpty()) {
            level.playSound(null, center.x, center.y, center.z, SoundEvents.GRINDSTONE_USE, SoundSource.HOSTILE, 1.6F, 0.5F);
        }
        return stones.size();
    }

    private static BlockPos stoneBase(Vec3 center, double radius, double angle) {
        double x = center.x + Math.cos(Math.toRadians(angle)) * radius;
        double z = center.z + Math.sin(Math.toRadians(angle)) * radius;
        return BlockPos.containing(Math.floor(x) - 1.0 + 0.5, center.y, Math.floor(z) - 1.0 + 0.5);
    }

    /** 立石のブロック（下から：苔むした石レンガ2段・苔むした丸石・上に苔のじゅうたん）。 */
    private static BlockState stoneBlock(int layer, int dx, int dz) {
        return switch (layer) {
            case 0 -> Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
            case 1 -> (dx + dz) % 2 == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.MOSSY_COBBLESTONE.defaultBlockState();
            case 2 -> Blocks.MOSSY_COBBLESTONE.defaultBlockState();
            default -> Blocks.MOSS_CARPET.defaultBlockState();
        };
    }

    private static boolean ours(BlockState state) {
        return state.is(Blocks.MOSSY_STONE_BRICKS) || state.is(Blocks.MOSSY_COBBLESTONE) || state.is(Blocks.MOSS_CARPET);
    }

    /** 前に戻しそこねた立石（サーバーが戦いの途中で止まったなど）を片づける。上から（下から消すと、苔のじゅうたんが落ちて品物になる）。 */
    private static void clearLeftover(ServerLevel level, BlockPos base) {
        for (int layer = 3; layer >= 0; layer--) {
            for (int dx = 0; dx <= 1; dx++) {
                for (int dz = 0; dz <= 1; dz++) {
                    BlockPos pos = base.offset(dx, layer, dz);
                    if (level.isLoaded(pos) && ours(level.getBlockState(pos))) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }
    }

    private static boolean raise(ServerLevel level, Stone stone) {
        for (int dx = 0; dx <= 1; dx++) {
            for (int dz = 0; dz <= 1; dz++) {
                BlockPos floor = stone.base().offset(dx, -1, dz);
                if (!level.isLoaded(floor) || level.getBlockState(floor).isAir()) {
                    return false;
                }
            }
        }
        for (int layer = 0; layer <= 3; layer++) {
            for (int dx = 0; dx <= 1; dx++) {
                for (int dz = 0; dz <= 1; dz++) {
                    if (layer == 3 && (dx + dz) % 2 == 1) {
                        continue;
                    }
                    stone.blocks.place(level, stone.base().offset(dx, layer, dz), stoneBlock(layer, dx, dz));
                }
            }
        }
        Vec3 c = stone.center();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MOSSY_STONE_BRICKS.defaultBlockState()), c.x, c.y + 0.5, c.z,
                20, 0.8, 0.4, 0.8, 0.1);
        return stone.standing();
    }

    @Nullable
    private Stone stoneNear(Vec3 at, double reach) {
        Stone best = null;
        double bestSqr = reach * reach;
        for (Stone stone : stones) {
            if (!stone.standing()) {
                continue;
            }
            double dx = stone.center().x - at.x;
            double dz = stone.center().z - at.z;
            double d = dx * dx + dz * dz;
            if (d <= bestSqr) {
                best = stone;
                bestSqr = d;
            }
        }
        return best;
    }

    /** 立石を砕く（突進が当たった）。 */
    private void breakStone(ServerLevel level, Stone stone) {
        Vec3 c = stone.center();
        stone.blocks.restore(level);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MOSSY_COBBLESTONE.defaultBlockState()), c.x, c.y + 1.2, c.z,
                60, 1.0, 0.8, 1.0, 0.25);
        level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 1.0, c.z, 2, 0.6, 0.4, 0.6, 0.0);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 2.0F, 0.6F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.2F, 0.4F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_STUNNED, SoundSource.HOSTILE, 2.0F, 0.7F);
        tell(Component.translatable("boss.amemaru.veldhorn.stone_broken").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
    }

    /** 自動テスト：突進を当てたことにして、いちばん近い立石を砕く。砕けたら true。 */
    public boolean breakStoneNear(Vec3 at, double reach) {
        Stone stone = stoneNear(at, reach);
        if (stone == null || !(level() instanceof ServerLevel level)) {
            return false;
        }
        breakStone(level, stone);
        return true;
    }

    /** 立っている立石（自動テスト）。 */
    public List<Stone> stones() {
        List<Stone> list = new ArrayList<>();
        for (Stone stone : stones) {
            if (stone.standing()) {
                list.add(stone);
            }
        }
        return list;
    }

    /** {@code from} から {@code to} への衝撃を、立っている立石がさえぎるか（立石の陰）。 */
    public boolean sheltered(Vec3 from, Vec3 to, double reach) {
        for (Stone stone : stones) {
            if (stone.standing() && shelters(stone.center(), from, to, reach)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 立石（真ん中 {@code stone}）が、{@code from} から {@code to} への間にあり、{@code to} が立石の陰（立石から
     * {@code reach} ブロックまで、横に1.6ブロックまで）か。
     */
    public static boolean shelters(Vec3 stone, Vec3 from, Vec3 to, double reach) {
        double dx = to.x - from.x;
        double dz = to.z - from.z;
        double lenSqr = dx * dx + dz * dz;
        if (lenSqr < 1.0) {
            return false;
        }
        double t = ((stone.x - from.x) * dx + (stone.z - from.z) * dz) / lenSqr;
        if (t <= 0.0 || t >= 1.0) {
            return false;
        }
        double px = from.x + dx * t - stone.x;
        double pz = from.z + dz * t - stone.z;
        double behind = Math.sqrt(lenSqr) * (1.0 - t);
        return px * px + pz * pz <= 1.6 * 1.6 && behind <= reach;
    }

    // ---- 光る裂け目（11月30日：大地裂きを止められなかったとき。第3段階の戦場が狭くなる）

    private void splitGround(ServerLevel level, EnemyDef.Skill earth) {
        BossRoom room = room();
        Vec3 center = room != null ? room.arenaCenter() : position();
        double limit = room != null ? Math.max(6.0, room.def().arenaRadius() - 7.0) : earth.param("split_length", 20.0);
        int lines = (int) Math.round(earth.param("split_lines", 4.0));
        double length = earth.param("split_length", 20.0);
        double base = random.nextDouble() * 360.0;
        BlockState glow = Blocks.VERDANT_FROGLIGHT.defaultBlockState();
        int floorY = Mth.floor(getY()) - 1;
        for (int i = 0; i < lines; i++) {
            double angle = Math.toRadians(base + i * 360.0 / lines + (random.nextDouble() - 0.5) * 30.0);
            double wobble = random.nextDouble() * Math.PI * 2.0;
            for (double d = 3.0; d <= length; d += 0.5) {
                double bend = Math.sin(d * 0.35 + wobble) * 0.8;
                double x = getX() + Math.cos(angle) * d - Math.sin(angle) * bend;
                double z = getZ() + Math.sin(angle) * d + Math.cos(angle) * bend;
                if (Math.hypot(x - center.x, z - center.z) > limit) {
                    break;
                }
                BlockPos pos = BlockPos.containing(x, floorY, z);
                if (crackCells.contains(pos)) {
                    continue;
                }
                if (cracks.replace(level, pos, glow)) {
                    crackCells.add(pos);
                }
            }
        }
        tipOnce("earth_split");
        line("boss.amemaru.veldhorn.line.earth_split_done");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BASALT_BREAK, SoundSource.HOSTILE, 1.4F, 0.5F);
    }

    /** 裂け目の上に立っている人を、1秒ごとに打つ。ときどき光の粒。 */
    private void tickCracks(ServerLevel level) {
        if (crackCells.isEmpty()) {
            return;
        }
        if (tickCount % 12 == 0) {
            int n = 0;
            for (BlockPos pos : crackCells) {
                if ((pos.getX() * 31 + pos.getZ() * 17 + tickCount) % 7 == 0) {
                    level.sendParticles(ParticleTypes.GLOW, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 1, 0.2, 0.1, 0.2, 0.02);
                    if (++n >= 24) {
                        break;
                    }
                }
            }
        }
        if (tickCount % 20 != 0) {
            return;
        }
        double power = earthRoarSkill().param("split_power", 0.5);
        long now = level.getGameTime();
        for (ServerPlayer player : targets(level)) {
            if (!onCrack(player.position())) {
                continue;
            }
            if (EnemyCombat.strike(this, player, power, null)) {
                player.hurtMarked = true;
            }
            Long last = crackWarned.get(player.getUUID());
            if (last == null || now - last > 60) {
                crackWarned.put(player.getUUID(), now);
                player.displayClientMessage(Component.translatable("boss.amemaru.veldhorn.crack_hurt").withStyle(ChatFormatting.RED), true);
            }
        }
    }

    /** その足もとが、光る裂け目か。 */
    public boolean onCrack(Vec3 feet) {
        return crackCells.contains(BlockPos.containing(feet.x, feet.y - 0.5, feet.z));
    }

    /** 光る裂け目の数（自動テスト）。 */
    public int crackCount() {
        return crackCells.size();
    }

    /** 自動テスト：大地裂きを止められなかったことにして、広間を裂く。 */
    public void splitGroundForTest() {
        if (level() instanceof ServerLevel level) {
            splitGround(level, earthRoarSkill());
        }
    }

    /**
     * 自動テスト：立石と裂け目を、戻さずに忘れる（区画が閉じて、ボスが戻さずに消えたときの再現。そのあとは
     * {@link TempBlocks#sweep} が塔の記録から戻す）。
     */
    public void dropArenaForTest() {
        for (Stone stone : stones) {
            stone.blocks.abandonForTest();
        }
        stones.clear();
        cracks.abandonForTest();
        crackCells.clear();
    }

    /** 立石と裂け目を戻す（戦いをはじめからにした・倒れた・消えた）。 */
    public void restoreArena(ServerLevel level) {
        restoreStones(level);
        cracks.restore(level);
        crackCells.clear();
        crackWarned.clear();
    }

    private void restoreStones(ServerLevel level) {
        for (Stone stone : stones) {
            stone.blocks.restore(level);
        }
        stones.clear();
    }

    // ---- 様子の一行（HPの帯の下）

    private void refreshStatus() {
        if (action == Action.EARTH_ROAR) {
            return;
        }
        if (action == Action.HORN_STANCE) {
            double needed = stanceNeeded();
            int left = needed <= 0 ? 0 : (int) Math.ceil(Math.max(0.0, needed - stanceDamage()) / needed * 100.0);
            setStatus("horn_stance:" + left, (timer + 19) / 20);
        } else if (action == Action.STAGGERED) {
            setStatus("open_stance", (timer + 19) / 20);
        } else if (weakTicks > 0) {
            setStatus("open_horn", (weakTicks + 19) / 20);
        } else if (action == Action.STUNNED && stoneStun) {
            setStatus("open_stone", (timer + 19) / 20);
        } else if (guarded) {
            setStatus("fur_guard", 0);
        } else {
            setStatus("", 0);
        }
    }

    // ---- 受けるダメージ

    /** 構えの間に受けたダメージを数える（止めるのに要る量へ）。 */
    @Override
    public void onDamagedBy(@Nullable net.minecraft.world.entity.Entity attacker, double amount) {
        super.onDamagedBy(attacker, amount);
        if (action == Action.EARTH_ROAR && attacker instanceof ServerPlayer) {
            roarDamage += Math.max(0.0, amount);
        }
    }

    /**
     * 受けるダメージの倍率：角が折れて弱っている（11月25日）・角の構えを崩されてよろめいている・背の苔石（後ろから）・
     * 毛皮の守り（若い長がそばにいる）。11月30日。
     */
    @Override
    public double damageTakenMultiplier(@Nullable net.minecraft.world.entity.Entity attacker) {
        double multiplier = 1.0;
        if (weakTicks > 0) {
            multiplier *= earthRoarSkill().param("weak", 1.5);
        }
        if (action == Action.STAGGERED) {
            multiplier *= hornSkill().param("weak", 1.2);
        }
        EnemyDef def = def();
        if (attacker != null && def != null && behind(attacker.position(), def.behavior("back_angle", 60.0))) {
            multiplier *= def.behavior("back_bonus", 1.15);
        }
        if (guarded) {
            multiplier *= callSkill().param("guard", 0.7);
        }
        return multiplier;
    }

    /** 自動テスト：大地の咆哮の構えの間か・止めるのに要る量・受けた量・弱っている残り。 */
    public boolean earthRoaring() {
        return action == Action.EARTH_ROAR;
    }

    public double earthRoarNeeded() {
        return roarNeeded;
    }

    public int weakTicks() {
        return weakTicks;
    }

    /** 呼んだツノモフを消す（戦いをはじめからにするとき）。 */
    public void discardSummoned() {
        if (level() instanceof ServerLevel level) {
            for (UUID id : summoned) {
                net.minecraft.world.entity.Entity entity = level.getEntity(id);
                if (entity instanceof AmemaruMob mob && mob.isAlive()) {
                    mob.discard();
                }
            }
        }
        summoned.clear();
        bellwethers.clear();
        guarded = false;
    }

    // ---------------------------------------------------------------- 管理者

    @Override
    public List<String> skillNames() {
        return SKILLS;
    }

    /** 管理者：技を出させる（戦いの間だけ。間合いや待ち時間は見ない）。出せたら true。 */
    @Override
    public boolean forceSkill(String name) {
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return false;
        }
        BossRoom room = room();
        if (room != null && !room.fighting()) {
            return false;
        }
        List<ServerPlayer> players = targets(level);
        // 大地の咆哮・大地裂き・群れ走り・角の構えは、狙う人がいなくても出す（部屋の外で試すとき・自動テスト）
        boolean anywhere = name.equals("earth_roar") || name.equals("earth_split") || name.equals("stampede")
                || name.equals("horn_stance");
        if (!SKILLS.contains(name) || players.isEmpty() && !anywhere) {
            return false;
        }
        ServerPlayer top = topThreat();
        if (top == null || !players.contains(top)) {
            top = players.isEmpty() ? null : players.get(0);
        }
        clearTelegraph();
        clearBusy();
        endStance();
        action = Action.NONE;
        timer = 0;
        switch (name) {
            case "sweep" -> {
                faceTowards(top.position());
                startSweep(sweepSkill());
            }
            case "upthrust" -> {
                faceTowards(top.position());
                startUpthrust(upthrustSkill());
            }
            case "kick" -> {
                faceTowards(position().add(position().subtract(top.position())));
                startKick(kickSkill());
            }
            case "charge" -> {
                chargesLeft = 1;
                startCharge(top, chargeSkill());
            }
            case "stomp" -> startStomp(stompSkill());
            case "leap" -> startLeap(level, top, leapSkill());
            case "roots" -> startRoots(level, rootsSkill());
            case "earth_roar" -> startEarthRoar(level, earthRoarSkill(), false);
            case "earth_split" -> startEarthRoar(level, earthRoarSkill(), true);
            case "horn_stance" -> {
                if (top != null) {
                    faceTowards(top.position());
                }
                startHornStance(level, hornSkill());
            }
            case "stampede" -> startStampede(level, stampedeSkill());
            // 管理者の角笛は、いつでも若い長も呼ぶ（確かめ用）
            default -> startRoar(level, true);
        }
        return true;
    }

    @Override
    public void die(net.minecraft.world.damagesource.DamageSource source) {
        unbindAll();
        if (level() instanceof ServerLevel level) {
            restoreArena(level);
        }
        super.die(source);
        discardSummoned();
    }

    @Override
    public void remove(RemovalReason reason) {
        // 11月30日：立石と裂け目を戻す（3階の青銅の堤と同じ）
        if (level() instanceof ServerLevel level) {
            restoreArena(level);
        }
        super.remove(reason);
    }

    /** 突進の向きの線の長さ（予兆の帯の長さを、壁で切らない）。 */
    @Nullable
    public Vec3 chargeDirection() {
        return action == Action.CHARGE_WINDUP || action == Action.CHARGING ? chargeDir : null;
    }

    static float wrap(float yaw) {
        return Mth.wrapDegrees(yaw);
    }
}
