package jp.amemaru.lostconnection.enemy.boss;

import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.combat.PlayerColdService;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.throne.ForgottenAttendant;
import jp.amemaru.lostconnection.entity.GroundMarker;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.StoryTextS2C;
import jp.amemaru.lostconnection.party.Party;
import jp.amemaru.lostconnection.party.PartyService;
import jp.amemaru.lostconnection.player.DownHandler;
import jp.amemaru.lostconnection.tower.BossRoom;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.SoloTest;
import jp.amemaru.lostconnection.tower.throne.MemoryLampService;
import jp.amemaru.lostconnection.tower.throne.ThroneService;
import jp.amemaru.lostconnection.tower.throne.WarmthService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 10階のボス、忘却の女王（Phase 0-A 10章。章ボス・レイド最大18人。11月30日。11月30日の基準 docs/boss_standard.md で作った）。
 * 古代ノルヴァス王国の王族の記憶を取り込んだ存在【確定】。女王本人ではなく、女王の顔をした「忘れることを強いる力」【補完】。
 * 氷の玉座から立ちあがり、長いドレスのすそを引いて、玉座の間をすべるように動く。冠は記憶の結晶（中に小さな人影）。
 *
 * <p>技の役割（数値は定義の {@code skills}。すべて【補完】）：</p>
 * <ul>
 *   <li>通常攻撃 {@code fan}：氷の扇（敵視の一番高い人へ、前の扇。受け流しで消せる）</li>
 *   <li>強攻撃 {@code lance}：予兆つきの氷槍（何人かへ向けて、床に長い帯。帯の上の氷像は割れる＝ボスの技で仕掛けを解く）</li>
 *   <li>範囲攻撃 {@code blizzard}：吹雪（部屋じゅうに3度。仲間のそば・温もりの灯の台のそばでは半分で、凍えない＝寄り合う）</li>
 *   <li>行動を縛る {@code mark}：忘却の刻印（ロスト状態「忘却」：スキル枠をひとつ忘れる。仲間のそばでしゃがんで3秒・ヒーラーのほどく技・
 *       時間で解ける）</li>
 *   <li>全員を狙う技 {@code roll}：雪の名簿（パーティごとに、ひとりの名を消そうとする。<b>そのパーティにだけ</b>知らせが出る。
 *       5秒のうちに、同じパーティの仲間がそばへ行けば守れる。パーティに入っていない人は、だれがそばに来てもよい）。
 *       ほかに、一斉の印・大技（{@code volley}・{@code nova}）と、レイドの分かち合い（{@code share}：女王の裁き）</li>
 *   <li>条件で出る技 {@code shards}：記憶の欠片（女王から遠く離れ続ける人の足もとへ降る）</li>
 *   <li>ボスの状態が変わる技 {@code prayer}：冠の祈り（崩せる構え。崩すと膝をつき攻めどき。崩せないと冠が輝き、次の吹雪が強く、
 *       HPが少し戻る）</li>
 *   <li>ギミック攻撃・判断を求める技 {@code freeze}（第2段階から）：凍らせてあげる。何人かを氷像にする（放っておくと砕けてダウン）。
 *       温もりの灯の台から灯を運んで溶かす（運ぶ人は遅い＝護衛）か、女王の氷槍の帯へ誘って割らせる（速いが、割れた人は傷つく）。
 *       溶かした氷像は女王の冠にひびを入れ（第3段階で冠が砕けたとき、もっと弱る）、砕けた氷像は「全忘却」を重くする
 *       （記憶の灯がともるのに1秒ずつ長くかかる）＝前の段階での選び方が、後に残る</li>
 *   <li>段階の変わり目（雪解けの刻）：ダウンしていた人がみな起き、氷像は溶ける（レイドの決まり：段階の変わり目で立て直せる）</li>
 *   <li>ギミック攻撃（第3段階）{@code oblivion}：全忘却。女王は玉座へ戻って唱える。参加者みなの画面が白くなり、名前とパーティの欄が
 *       消える。玉座の前の4つの記憶の灯に立つ（違うパーティの人と一緒なら2秒・同じパーティだけなら5秒・ひとりなら8秒でともる）。
 *       ともった灯の輪の中の人は耐えられ、外の人は大きく受けて、全忘却が長びく（しくじったときの一撃）。灯が人数に足りるだけともり、
 *       4分の3の人が耐えると、冠が砕けて女王は弱る（受けるダメージが増え、技の間が長い）。砕けるまで、全忘却をくり返す</li>
 *   <li>侍従を呼ぶ {@code attendants}：忘却の侍従（人数で数が増える）</li>
 *   <li>22章：9階の女王の書簡3通が玉座へ届くと、女王の手が止まる（一度だけ。{@link #onLettersDelivered}）</li>
 * </ul>
 */
public class ForgottenQueen extends AmemaruBoss {
    public static final List<String> SKILLS = List.of("fan", "lance", "blizzard", "mark", "roll", "shards", "prayer", "freeze", "oblivion",
            "attendants");
    public static final ResourceLocation ATTENDANT_VARIANT = jp.amemaru.lostconnection.AmemaruMod.id("forgotten_queen_attendant");
    /** 冠の様子（0：ある・1：輝いている・2：砕けた）。 */
    private static final EntityDataAccessor<Byte> DATA_CROWN = SynchedEntityData.defineId(ForgottenQueen.class, EntityDataSerializers.BYTE);
    private static final DustParticleOptions AURORA_GREEN = new DustParticleOptions(new Vector3f(0.45F, 1.0F, 0.75F), 1.5F);
    private static final DustParticleOptions AURORA_VIOLET = new DustParticleOptions(new Vector3f(0.75F, 0.55F, 1.0F), 1.5F);
    private static final DustParticleOptions WHITE = new DustParticleOptions(new Vector3f(0.97F, 0.98F, 1.0F), 2.0F);
    private static final String LAMPS = "lamps";
    private static final String BRAZIERS = "braziers";
    private static final String ADDS = "adds";
    private static final String THRONE = "throne";
    /** いま戦っている女王（書簡が届いたとき、手を止めるため）。 */
    private static WeakReference<ForgottenQueen> active = new WeakReference<>(null);

    private enum Action { NONE, FAN, LANCE, BLIZZARD, MARK, ROLL, PRAYER, FREEZE, OBLIVION, SUMMON, OPEN, RECOVER }

    private Action action = Action.NONE;
    private int timer;
    private float lockedYaw;
    private final List<Vec3[]> lanes = new ArrayList<>();
    private final List<UUID> marked = new ArrayList<>();
    /** 雪の名簿：消されそうな人 → その人を守れる人（パーティの仲間。空ならだれでも）。 */
    private final Map<UUID, Set<UUID>> roll = new LinkedHashMap<>();
    /** 記憶の欠片：遠くにいる時間（tick）と、降らせる所。 */
    private final Map<UUID, Integer> far = new HashMap<>();
    private final List<Vec3> shardSpots = new ArrayList<>();
    private int shardTimer = -1;
    private int blizzardPulses;
    /** 冠が輝いている（次の吹雪が強い）。 */
    private boolean crownGlow;
    /** 冠が砕けた（第3段階の全忘却をしのいだ）。 */
    private boolean crownBroken;
    /** 第2段階の選び方：溶かした・割った・砕けた氷像の数。 */
    private int thawed;
    private int broken;
    private int shattered;
    private final Set<UUID> statues = new LinkedHashSet<>();
    private final Set<UUID> adds = new LinkedHashSet<>();
    /** 全忘却：灯ごとの、ともしかけの進みと、ともった灯。 */
    private final int[] lampProgress = new int[4];
    private final boolean[] lampLit = new boolean[4];
    private boolean lettersFaltered;
    private int openTicks;
    private final Set<String> tips = new HashSet<>();

    public ForgottenQueen(EntityType<? extends ForgottenQueen> type, Level level) {
        super(type, level, BossEvent.BossBarColor.WHITE);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_CROWN, (byte) 0);
    }

    @Override
    public String assetName() {
        return "forgotten_queen";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_fan", "skill_lance", "skill_blizzard", "skill_mark", "skill_roll", "skill_prayer", "skill_freeze",
                "skill_oblivion", "skill_summon", "skill_falter", "skill_open"};
    }

    @Override
    protected boolean acting() {
        return action != Action.NONE;
    }

    /** 全員を狙う技は、全忘却・攻めどき・段階の変わり目の間は出さない。 */
    @Override
    protected boolean partyAttackAllowed() {
        return action != Action.OBLIVION && action != Action.OPEN && action != Action.FREEZE;
    }

    @Override
    protected void onPartyHit(ServerPlayer player, String skill) {
        PlayerColdService.chill(player, 1, 80);
    }

    @Override
    protected int phaseFor(double ratio) {
        if (ratio <= 0.25) {
            return 3;
        }
        return ratio <= 0.6 ? 2 : 1;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    /** 冠の見た目（クライアントの、モデルの部品の出し入れ）。 */
    @Override
    public Map<String, Boolean> boneToggles() {
        int crown = entityData.get(DATA_CROWN);
        return Map.of("crown", crown != 2, "crown_glow", crown == 1, "crown_broken", crown == 2);
    }

    private void setCrown(int state) {
        entityData.set(DATA_CROWN, (byte) state);
    }

    // ---------------------------------------------------------------- 数値

    private EnemyDef.Skill skill(String name, double power, double windup, double cooldown, double range) {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(power, windup, cooldown, range, Map.of()) : def.skill(name, power, windup, cooldown, range);
    }

    private EnemyDef.Skill fanSkill() {
        return skill("fan", 1.2, 1.0, 4.0, 7.0);
    }

    private EnemyDef.Skill lanceSkill() {
        return skill("lance", 1.6, 1.8, 11.0, 30.0);
    }

    private EnemyDef.Skill blizzardSkill() {
        return skill("blizzard", 0.55, 2.2, 26.0, 0.0);
    }

    private EnemyDef.Skill markSkill() {
        return skill("mark", 0.0, 1.2, 20.0, 40.0);
    }

    private EnemyDef.Skill rollSkill() {
        return skill("roll", 1.2, 5.0, 38.0, 4.0);
    }

    private EnemyDef.Skill shardsSkill() {
        return skill("shards", 1.0, 1.5, 0.0, 26.0);
    }

    private EnemyDef.Skill prayerSkill() {
        return skill("prayer", 0.0, 4.0, 34.0, 0.0);
    }

    private EnemyDef.Skill freezeSkill() {
        return skill("freeze", 0.0, 2.5, 40.0, 0.0);
    }

    private EnemyDef.Skill oblivionSkill() {
        return skill("oblivion", 2.6, 10.0, 60.0, 4.0);
    }

    private EnemyDef.Skill attendantsSkill() {
        return skill("attendants", 0.0, 1.5, 45.0, 0.0);
    }

    private int cooldown(EnemyDef.Skill skill) {
        double scale = crownBroken ? skill("weakened", 0.0, 0.0, 0.0, 0.0).param("pace", 1.15) : phase() >= 2 ? 0.92 : 1.0;
        return (int) Math.round(skill.cooldownTicks() * scale * pace());
    }

    private int first(EnemyDef.Skill skill, double fallback) {
        return (int) Math.round(skill.param("first", fallback) * 20.0);
    }

    // ---------------------------------------------------------------- 場所と人

    private List<Vec3> marks(String name) {
        BossRoom room = room();
        if (room == null) {
            return List.of();
        }
        FloorDef def = room.floor();
        List<Vec3> list = new ArrayList<>();
        for (BlockPos p : def.features().bossMarks(name)) {
            list.add(Vec3.atBottomCenterOf(def.world(p)));
        }
        return list;
    }

    private List<ServerPlayer> targets(ServerLevel level) {
        List<ServerPlayer> list = new ArrayList<>();
        BossRoom room = room();
        if (room == null) {
            for (ServerPlayer player : level.players()) {
                if (player.distanceTo(this) < 60 && !player.isCreative() && !player.isSpectator()) {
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

    /** 参加者の数（倒れている人も入れる。人数で技の的が増える）。 */
    private int headcount() {
        BossRoom room = room();
        return room == null ? 1 : Math.max(1, room.participants().size());
    }

    private boolean alone() {
        return SoloTest.on() || headcount() <= 1;
    }

    private void tipOnce(String key) {
        if (tips.add(key)) {
            tip("boss.amemaru.forgotten_queen.tip." + key);
        }
    }

    // ---------------------------------------------------------------- 戦いの始まり・終わり

    @Override
    public void onFightStarted(ServerLevel level, List<ServerPlayer> participants) {
        active = new WeakReference<>(this);
        clearFight(level);
        startCooldown("lance", first(lanceSkill(), 8.0));
        startCooldown("blizzard", first(blizzardSkill(), 16.0));
        startCooldown("mark", first(markSkill(), 12.0));
        startCooldown("roll", first(rollSkill(), 24.0));
        startCooldown("prayer", first(prayerSkill(), 30.0));
        startCooldown("attendants", first(attendantsSkill(), 20.0));
        line("boss.amemaru.forgotten_queen.line.start");
        tipOnce("start");
    }

    @Override
    protected void onPhaseChanged(ServerLevel level, int from, int to) {
        if (to <= from) {
            return;
        }
        thawTime(level);
        if (to == 2) {
            line("boss.amemaru.forgotten_queen.line.phase2");
            startCooldown("freeze", first(freezeSkill(), 4.0));
            tipOnce("freeze");
        } else if (to >= 3) {
            line("boss.amemaru.forgotten_queen.line.phase3");
            startCooldown("oblivion", 30);
            tipOnce("oblivion");
        }
    }

    /** 雪解けの刻（段階の変わり目）：倒れていた人がみな起き、氷像は溶ける。 */
    private void thawTime(ServerLevel level) {
        BossRoom room = room();
        if (room != null) {
            for (ServerPlayer player : room.participants()) {
                if (BossRoom.isDown(player)) {
                    jp.amemaru.lostconnection.job.HealService.revive(player, oblivionSkill().param("revive_hp", 30.0), null);
                }
                if (WarmthService.encased(player)) {
                    WarmthService.release(player);
                }
            }
        }
        statues.clear();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 2.0F, 0.5F);
        level.sendParticles(AURORA_GREEN, getX(), getY() + 4.0, getZ(), 80, 8.0, 3.0, 8.0, 0.0);
        tipOnce("thaw_time");
    }

    private void clearFight(ServerLevel level) {
        action = Action.NONE;
        timer = 0;
        lanes.clear();
        marked.clear();
        roll.clear();
        far.clear();
        shardSpots.clear();
        shardTimer = -1;
        blizzardPulses = 0;
        crownGlow = false;
        crownBroken = false;
        thawed = 0;
        broken = 0;
        shattered = 0;
        statues.clear();
        lettersFaltered = false;
        openTicks = 0;
        tips.clear();
        java.util.Arrays.fill(lampProgress, 0);
        java.util.Arrays.fill(lampLit, false);
        setCrown(0);
        discardAdds(level, false);
        litArenaLamps(level, false);
        setStatus("", 0);
    }

    @Override
    public void resetFight() {
        super.resetFight();
        clearTelegraph();
        if (level() instanceof ServerLevel level) {
            clearFight(level);
            WarmthService.releaseAll(level.getServer());
        }
        endStance();
    }

    @Override
    public void onVictory(ServerLevel level, List<ServerPlayer> winners, boolean first) {
        discardAdds(level, true);
        litArenaLamps(level, true);
        WarmthService.releaseAll(level.getServer());
        for (ServerPlayer player : winners) {
            LostService.clear(player);
        }
        line("boss.amemaru.forgotten_queen.line.defeat");
        ThroneService.onQueenBeaten(level, winners);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (active.get() == this) {
            active = new WeakReference<>(null);
        }
        if (level() instanceof ServerLevel level) {
            discardAdds(level, false);
        }
        super.remove(reason);
    }

    /** 受けるダメージ：攻めどき（祈りを崩した・書簡）と、冠が砕けたあと。 */
    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        double scale = 1.0;
        if (openTicks > 0) {
            scale *= prayerSkill().param("open_taken", 1.3);
        }
        if (crownBroken) {
            EnemyDef.Skill weak = skill("weakened", 0.0, 0.0, 0.0, 0.0);
            scale *= weak.param("taken", 1.25) + weak.param("per_thaw", 0.05) * Math.min(3, thawed);
        }
        return scale;
    }

    // ---------------------------------------------------------------- 22章：書簡が玉座に届いた

    /** 9階の女王の書簡が3通そろって玉座に届いた（{@link ThroneService}）。いま戦っていれば、女王の手が止まる（一度だけ）。 */
    public static void onLettersDelivered(ServerPlayer player) {
        ForgottenQueen queen = active.get();
        if (queen == null || !queen.isAlive() || queen.room() == null || !queen.room().fighting() || queen.lettersFaltered
                || !(queen.level() instanceof ServerLevel level)) {
            return;
        }
        queen.lettersFaltered = true;
        queen.line("boss.amemaru.forgotten_queen.line.letters");
        queen.open(level, (int) Math.round(queen.prayerSkill().param("letters_seconds", 4.0) * 20.0), "open_letters");
    }

    // ---------------------------------------------------------------- 毎 tick

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive() || isRemoved()) {
            if (level().isClientSide() && isAlive()) {
                clientFx();
            }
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
        if (tickCount % 8 == 0) {
            level.sendParticles(tickCount % 16 == 0 ? AURORA_GREEN : AURORA_VIOLET, getX(), getY() + getBbHeight() * 0.85, getZ(), 2,
                    1.6, 0.8, 1.6, 0.0);
        }
        if (openTicks > 0 && --openTicks == 0 && action == Action.OPEN) {
            action = Action.RECOVER;
            timer = 10;
            setStatus("", 0);
        }
        tickStatues(level);
        tickShards(level);
        tickRoll(level);
        switch (action) {
            case NONE -> choose(level);
            case FAN -> tickFan(level);
            case LANCE -> tickLance(level);
            case BLIZZARD -> tickBlizzard(level);
            case MARK -> tickMark(level);
            case ROLL -> tickRollCast();
            case PRAYER -> tickPrayer(level);
            case FREEZE -> tickFreeze(level);
            case OBLIVION -> tickOblivion(level);
            case SUMMON -> tickSummon(level);
            case OPEN -> {
                if (openTicks <= 0) {
                    action = Action.NONE;
                }
            }
            case RECOVER -> {
                if (--timer <= 0) {
                    action = Action.NONE;
                }
            }
        }
    }

    private void clientFx() {
        if (random.nextInt(3) == 0) {
            // ドレスのすそから、雪と記憶の欠片
            level().addParticle(ParticleTypes.SNOWFLAKE, getRandomX(1.2), getY() + random.nextDouble() * 1.5, getRandomZ(1.2), 0.0, -0.01, 0.0);
        }
        if (entityData.get(DATA_CROWN) == 1 && random.nextInt(2) == 0) {
            level().addParticle(ParticleTypes.END_ROD, getX(), getY() + getBbHeight() * 0.97, getZ(), (random.nextDouble() - 0.5) * 0.1, 0.08,
                    (random.nextDouble() - 0.5) * 0.1);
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
        // 第3段階：冠が砕けるまで、全忘却をくり返す（しくじったときの一撃）
        if (phase() >= 3 && !crownBroken && ready("oblivion")) {
            startOblivion(level, players);
            return;
        }
        if (phase() >= 2 && ready("freeze") && statues.isEmpty()) {
            startFreeze(level, players);
            return;
        }
        if (ready("attendants") && aliveAdds(level) < addCount()) {
            startSummon(level);
            return;
        }
        ServerPlayer top = topThreat();
        if (top == null || !players.contains(top)) {
            top = players.get(random.nextInt(players.size()));
        }
        double distance = top.distanceTo(this) - getBbWidth() / 2.0;
        List<Action> options = new ArrayList<>();
        if (ready("fan") && distance <= fanSkill().range()) {
            options.add(Action.FAN);
            options.add(Action.FAN);
        }
        if (ready("lance")) {
            options.add(Action.LANCE);
        }
        if (ready("blizzard")) {
            options.add(Action.BLIZZARD);
        }
        if (ready("mark")) {
            options.add(Action.MARK);
        }
        if (ready("roll") && headcount() >= 2) {
            options.add(Action.ROLL);
        }
        if (ready("prayer") && !crownBroken) {
            options.add(Action.PRAYER);
        }
        if (options.isEmpty()) {
            if (distance > fanSkill().range() - 1.0) {
                getNavigation().moveTo(top, crownBroken ? 0.9 : 1.0);
            }
            return;
        }
        getNavigation().stop();
        switch (options.get(random.nextInt(options.size()))) {
            case FAN -> startFan(level, top);
            case LANCE -> startLance(level, players);
            case BLIZZARD -> startBlizzard(level);
            case MARK -> startMark(level, players);
            case ROLL -> startRoll(level);
            case PRAYER -> startPrayer(level);
            default -> {
            }
        }
    }

    // ---- 氷の扇（通常攻撃）

    private void startFan(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill fan = fanSkill();
        action = Action.FAN;
        faceTowards(target.position());
        lockedYaw = getYRot();
        timer = Math.max(1, fan.windupTicks());
        setBusy(timer + 8);
        playAction("skill_fan");
        setTelegraph(TELEGRAPH_CONE, timer, lockedYaw, (float) (fan.range() + getBbWidth() / 2.0), (float) fan.param("angle", 100.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.4F, 0.6F);
    }

    private void tickFan(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0) {
            return;
        }
        impactFx("fan");
        clearTelegraph();
        EnemyDef.Skill fan = fanSkill();
        double reach = fan.range() + getBbWidth() / 2.0 + 0.6;
        double half = fan.param("angle", 100.0) / 2.0;
        for (ServerPlayer player : targets(level)) {
            if (player.distanceTo(this) - player.getBbWidth() / 2.0 <= reach && inFront(player.position(), half)
                    && EnemyCombat.strike(this, player, fan.power(), null)) {
                PlayerColdService.chill(player, 1, 60);
            }
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.4F, 1.2F);
        startCooldown("fan", cooldown(fan));
        action = Action.RECOVER;
        timer = 6;
    }

    // ---- 予兆つきの氷槍（強攻撃。帯の上の氷像は割れる）

    private void startLance(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill lance = lanceSkill();
        action = Action.LANCE;
        timer = Math.max(10, lance.windupTicks());
        setBusy(timer + 12);
        playAction("skill_lance");
        lanes.clear();
        List<ServerPlayer> pool = new ArrayList<>(players);
        java.util.Collections.shuffle(pool, new java.util.Random(random.nextLong()));
        int count = Math.min(pool.size(), (int) Math.round(lance.param("lines", 2.0)) + headcount() / (int) Math.max(1, lance.param("per", 6.0)));
        count = Math.max(1, Math.min(count, (int) Math.round(lance.param("max_lines", 5.0))));
        // 氷像がある間は、ひとつは氷像へ向ける（割らせる答えを見せる）
        List<Vec3> aims = new ArrayList<>();
        for (UUID id : statues) {
            ServerPlayer statue = level.getServer().getPlayerList().getPlayer(id);
            if (statue != null && WarmthService.encased(statue) && aims.size() < 1) {
                aims.add(statue.position());
            }
        }
        for (int i = 0; i < pool.size() && aims.size() < count; i++) {
            aims.add(pool.get(i).position());
        }
        double width = lance.param("width", 2.6);
        float length = (float) lance.range();
        for (Vec3 aim : aims) {
            Vec3 d = aim.subtract(position()).multiply(1.0, 0.0, 1.0);
            Vec3 dir = d.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0F, getYRot()) : d.normalize();
            Vec3 start = position().add(dir.scale(getBbWidth() / 2.0));
            float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
            GroundMarker.placeLane(level, start, yaw, length, (float) width, timer);
            lanes.add(new Vec3[]{start, dir});
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.HOSTILE, 1.6F, 0.6F);
        tipOnce("lance");
    }

    private void tickLance(ServerLevel level) {
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill lance = lanceSkill();
        double half = lance.param("width", 2.6) / 2.0 + 0.3;
        Set<UUID> hit = new HashSet<>();
        for (Vec3[] lane : lanes) {
            Vec3 start = lane[0];
            Vec3 dir = lane[1];
            BossRoom room = room();
            List<ServerPlayer> everyone = room == null ? targets(level) : room.participants();
            for (ServerPlayer player : everyone) {
                Vec3 rel = player.position().subtract(start).multiply(1.0, 0.0, 1.0);
                double along = rel.dot(dir);
                double side = rel.subtract(dir.scale(along)).length();
                if (along < -0.5 || along > lance.range() + 0.5 || side > half || Math.abs(player.getY() - start.y) > 4.0) {
                    continue;
                }
                if (WarmthService.encased(player)) {
                    // 帯の上の氷像は割れる（ボスの技で仕掛けを解く）
                    WarmthService.breakFree(player, lance.param("break_damage", 0.25));
                    continue;
                }
                if (!BossRoom.isDown(player) && hit.add(player.getUUID()) && EnemyCombat.strike(this, player, lance.power(), null)) {
                    PlayerColdService.chill(player, 1, 80);
                }
            }
            for (double t = 1.0; t <= lance.range(); t += 1.5) {
                Vec3 at = start.add(dir.scale(t));
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), at.x, at.y + 0.6,
                        at.z, 3, 0.4, 0.5, 0.4, 0.05);
            }
            impactFx("lance", TELEGRAPH_LINE, start, (float) Math.toDegrees(Math.atan2(-dir.x, dir.z)), (float) lance.range(),
                    (float) lance.param("width", 2.6));
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2.0F, 0.6F);
        lanes.clear();
        startCooldown("lance", cooldown(lance));
        action = Action.RECOVER;
        timer = 10;
    }

    // ---- 吹雪（範囲攻撃。寄り合うと軽い）

    private void startBlizzard(ServerLevel level) {
        EnemyDef.Skill blizzard = blizzardSkill();
        action = Action.BLIZZARD;
        timer = Math.max(10, blizzard.windupTicks());
        blizzardPulses = (int) Math.round(blizzard.param("pulses", 3.0));
        setBusy(timer + blizzardPulses * 20 + 10);
        playAction("skill_blizzard");
        cue(level, Cue.AREA);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ELYTRA_FLYING, SoundSource.HOSTILE, 2.0F, 0.5F);
        tipOnce("blizzard");
    }

    private void tickBlizzard(ServerLevel level) {
        if (--timer > 0) {
            if (timer % 4 == 0) {
                level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 3.0, getZ(), 40, 14.0, 3.0, 14.0, 0.05);
            }
            return;
        }
        EnemyDef.Skill blizzard = blizzardSkill();
        double power = blizzard.power() * (crownGlow ? blizzard.param("glow", 1.5) : 1.0);
        List<ServerPlayer> players = targets(level);
        List<Vec3> braziers = marks(BRAZIERS);
        double huddle = blizzard.param("huddle", 4.0);
        for (ServerPlayer player : players) {
            boolean sheltered = false;
            for (ServerPlayer other : players) {
                if (other != player && other.distanceTo(player) <= huddle) {
                    sheltered = true;
                    break;
                }
            }
            for (Vec3 b : braziers) {
                if (!sheltered && b.distanceTo(player.position()) <= blizzard.param("fire", 4.0)) {
                    sheltered = true;
                }
            }
            if (WarmthService.encased(player)) {
                continue;
            }
            double scale = sheltered ? blizzard.param("sheltered", 0.5) : 1.0;
            if (EnemyCombat.strike(this, player, power * scale, null) && !sheltered) {
                PlayerColdService.chill(player, 1, 80);
            }
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 2.0, getZ(), 120, 20.0, 2.0, 20.0, 0.2);
        level.sendParticles(WHITE, getX(), getY() + 1.0, getZ(), 40, 18.0, 1.0, 18.0, 0.0);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.POWDER_SNOW_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
        if (--blizzardPulses > 0) {
            timer = 20;
            return;
        }
        crownGlow = false;
        if (entityData.get(DATA_CROWN) == 1) {
            setCrown(0);
        }
        startCooldown("blizzard", cooldown(blizzard));
        action = Action.RECOVER;
        timer = 10;
    }

    // ---- 忘却の刻印（行動を縛る）

    private void startMark(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill mark = markSkill();
        action = Action.MARK;
        timer = Math.max(10, mark.windupTicks());
        setBusy(timer + 8);
        playAction("skill_mark");
        marked.clear();
        List<ServerPlayer> pool = new ArrayList<>(players);
        java.util.Collections.shuffle(pool, new java.util.Random(random.nextLong()));
        int count = Math.min(pool.size(), 1 + headcount() / (int) Math.max(1, mark.param("per", 5.0)));
        count = Math.min(count, (int) Math.round(mark.param("max", 4.0)));
        for (int i = 0; i < count; i++) {
            ServerPlayer player = pool.get(i);
            marked.add(player.getUUID());
            level.sendParticles(WHITE, player.getX(), player.getY() + 2.6, player.getZ(), 12, 0.2, 0.2, 0.2, 0.0);
            player.displayClientMessage(Component.translatable("boss.amemaru.forgotten_queen.mark_warn").withStyle(ChatFormatting.WHITE), true);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.HOSTILE, 1.6F, 0.5F);
    }

    private void tickMark(ServerLevel level) {
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill mark = markSkill();
        int ticks = (int) Math.round(mark.param("seconds", 15.0) * 20.0);
        for (UUID id : marked) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player != null && player.isAlive() && !BossRoom.isDown(player)) {
                ForgottenAttendant.forget(player, ticks, random.nextInt(LostService.SKILL_SLOTS));
                level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.6, player.getZ(), 16, 0.3, 0.4, 0.3, 0.05);
            }
        }
        if (!marked.isEmpty()) {
            tipOnce("mark");
        }
        marked.clear();
        startCooldown("mark", cooldown(mark));
        action = Action.RECOVER;
        timer = 6;
    }

    // ---- 雪の名簿（全員を狙う技。パーティごとに、その仲間にだけ知らせる）

    private void startRoll(ServerLevel level) {
        EnemyDef.Skill rollSkill = rollSkill();
        action = Action.ROLL;
        timer = 16;
        setBusy(timer + 4);
        playAction("skill_roll");
        roll.clear();
        BossRoom room = room();
        List<ServerPlayer> players = targets(level);
        Map<UUID, List<ServerPlayer>> groups = new LinkedHashMap<>();
        for (ServerPlayer player : players) {
            Party party = PartyService.partyOf(player);
            UUID key = party != null ? party.id() : player.getUUID();
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(player);
        }
        for (List<ServerPlayer> group : groups.values()) {
            ServerPlayer called = group.get(random.nextInt(group.size()));
            Set<UUID> helpers = new HashSet<>();
            Party party = PartyService.partyOf(called);
            if (party != null && group.size() >= 2) {
                for (ServerPlayer mate : group) {
                    if (mate != called) {
                        helpers.add(mate.getUUID());
                    }
                }
            }
            roll.put(called.getUUID(), helpers);
            // そのパーティにだけ知らせる（ひとりの人には、本人と、だれでもよいことを）
            List<ServerPlayer> told = new ArrayList<>(group);
            for (ServerPlayer p : told) {
                boolean self = p == called;
                String key = helpers.isEmpty() ? (self ? "boss.amemaru.forgotten_queen.roll_self_any" : "boss.amemaru.forgotten_queen.roll_any")
                        : (self ? "boss.amemaru.forgotten_queen.roll_self" : "boss.amemaru.forgotten_queen.roll_mate");
                ModNetwork.sendTo(p, new StoryTextS2C(StoryTextS2C.Kind.SUBTITLE, "",
                        Component.translatable(key, called.getDisplayName(), (int) Math.round(rollSkill.windup())).getString(), 90));
            }
            GroundMarker.place(level, called.position(), (float) rollSkill.range(), rollSkill.windupTicks(), GroundMarker.KIND_SAFE);
        }
        rollTimer = rollSkill.windupTicks();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.HOSTILE, 2.0F, 0.5F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.4F, 0.6F);
        if (room != null) {
            tipOnce("roll");
        }
    }

    private int rollTimer = -1;

    private void tickRollCast() {
        if (--timer <= 0) {
            startCooldown("roll", cooldown(rollSkill()));
            action = Action.RECOVER;
            timer = 6;
        }
    }

    /** 名簿の時が来たら、そばに仲間がいない人の名が消える（忘却と、ひと突き）。 */
    private void tickRoll(ServerLevel level) {
        if (rollTimer < 0) {
            return;
        }
        if (rollTimer % 5 == 0) {
            for (UUID id : roll.keySet()) {
                ServerPlayer called = level.getServer().getPlayerList().getPlayer(id);
                if (called != null) {
                    level.sendParticles(ParticleTypes.SNOWFLAKE, called.getX(), called.getY() + 2.4, called.getZ(), 4, 0.3, 0.2, 0.3, 0.0);
                }
            }
        }
        if (--rollTimer > 0) {
            return;
        }
        rollTimer = -1;
        EnemyDef.Skill rollSkill = rollSkill();
        for (Map.Entry<UUID, Set<UUID>> entry : roll.entrySet()) {
            ServerPlayer called = level.getServer().getPlayerList().getPlayer(entry.getKey());
            if (called == null || !called.isAlive() || BossRoom.isDown(called)) {
                continue;
            }
            boolean remembered = false;
            BossRoom room = room();
            List<ServerPlayer> pool = room == null ? targets(level) : room.participants();
            for (ServerPlayer other : pool) {
                if (other == called || !other.isAlive() || BossRoom.isDown(other) || other.distanceTo(called) > rollSkill.range() + 0.5) {
                    continue;
                }
                if (entry.getValue().isEmpty() || entry.getValue().contains(other.getUUID())) {
                    remembered = true;
                    break;
                }
            }
            if (remembered) {
                level.sendParticles(ParticleTypes.END_ROD, called.getX(), called.getY() + 1.0, called.getZ(), 20, 0.5, 0.6, 0.5, 0.04);
                called.displayClientMessage(Component.translatable("boss.amemaru.forgotten_queen.roll_saved").withStyle(ChatFormatting.AQUA),
                        true);
            } else {
                EnemyCombat.strike(this, called, rollSkill.power(), null);
                ForgottenAttendant.forget(called, (int) Math.round(rollSkill.param("forget_seconds", 18.0) * 20.0),
                        random.nextInt(LostService.SKILL_SLOTS));
                called.displayClientMessage(Component.translatable("boss.amemaru.forgotten_queen.roll_lost").withStyle(ChatFormatting.RED),
                        false);
            }
        }
        roll.clear();
    }

    // ---- 記憶の欠片（条件で出る技：遠く離れ続ける人へ）

    private void tickShards(ServerLevel level) {
        EnemyDef.Skill shards = shardsSkill();
        if (shardTimer >= 0) {
            if (--shardTimer <= 0) {
                shardTimer = -1;
                double radius = shards.param("radius", 2.2) + 0.3;
                for (Vec3 at : shardSpots) {
                    for (ServerPlayer player : targets(level)) {
                        double dx = player.getX() - at.x;
                        double dz = player.getZ() - at.z;
                        if (dx * dx + dz * dz <= radius * radius && Math.abs(player.getY() - at.y) < 4.0) {
                            EnemyCombat.strike(this, player, shards.power(), null);
                        }
                    }
                    level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 0.5, at.z, 20, radius * 0.4, 0.4, radius * 0.4, 0.1);
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.WHITE_STAINED_GLASS.defaultBlockState()), at.x,
                            at.y + 0.6, at.z, 16, radius * 0.4, 0.4, radius * 0.4, 0.1);
                    level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.4F, 0.8F);
                }
                shardSpots.clear();
            }
            return;
        }
        if (tickCount % 10 != 0 || action == Action.OBLIVION) {
            return;
        }
        double range = shards.range();
        int need = (int) Math.round(shards.param("after", 8.0) * 20.0);
        List<ServerPlayer> farAway = new ArrayList<>();
        for (ServerPlayer player : targets(level)) {
            if (player.distanceTo(this) > range) {
                int t = far.getOrDefault(player.getUUID(), 0) + 10;
                far.put(player.getUUID(), t);
                if (t >= need) {
                    farAway.add(player);
                }
            } else {
                far.remove(player.getUUID());
            }
        }
        if (farAway.isEmpty()) {
            return;
        }
        shardTimer = Math.max(10, shards.windupTicks());
        for (ServerPlayer player : farAway) {
            far.remove(player.getUUID());
            Vec3 at = player.position();
            shardSpots.add(at);
            GroundMarker.place(level, at, (float) shards.param("radius", 2.2), shardTimer, GroundMarker.KIND_DANGER);
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 6.0, at.z, 10, 0.5, 1.0, 0.5, 0.0);
        }
        tipOnce("shards");
    }

    // ---- 冠の祈り（崩せる構え。ボスの状態が変わる）

    private void startPrayer(ServerLevel level) {
        EnemyDef.Skill prayer = prayerSkill();
        action = Action.PRAYER;
        timer = Math.max(20, prayer.windupTicks());
        setBusy(timer + 10);
        playAction("skill_prayer");
        double needed = getEnemyMaxHp() * prayer.param("break_ratio", 0.02);
        beginStance(level, timer, needed);
        setStatus("prayer", (timer + 19) / 20);
        tipOnce("prayer");
    }

    private void tickPrayer(ServerLevel level) {
        int result = tickStance();
        if (timer % 5 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + getBbHeight(), getZ(), 6, 0.6, 0.4, 0.6, 0.05);
        }
        timer--;
        if (result == STANCE_HOLD) {
            setStatus("prayer", Math.max(0, (timer + 19) / 20));
            return;
        }
        EnemyDef.Skill prayer = prayerSkill();
        startCooldown("prayer", cooldown(prayer));
        if (result == STANCE_BROKEN) {
            line("boss.amemaru.forgotten_queen.line.prayer_broken");
            open(level, (int) Math.round(prayer.param("open_seconds", 6.0) * 20.0), "open_prayer");
            return;
        }
        // 祈りが届いた：冠が輝き、次の吹雪が強い。HPが少し戻る
        crownGlow = true;
        setCrown(1);
        setEnemyHp(Math.min(getEnemyMaxHp(), getEnemyHp() + getEnemyMaxHp() * prayer.param("heal", 0.02)));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 2.0F, 1.2F);
        line("boss.amemaru.forgotten_queen.line.prayer_done");
        setStatus("", 0);
        action = Action.RECOVER;
        timer = 10;
    }

    /** 攻めどき（膝をつく）：{@code ticks} の間、動かず、受けるダメージが増える。 */
    private void open(ServerLevel level, int ticks, String status) {
        clearTelegraph();
        endStance();
        lanes.clear();
        marked.clear();
        action = Action.OPEN;
        openTicks = Math.max(20, ticks);
        setBusy(openTicks);
        getNavigation().stop();
        playAction("skill_falter");
        setStatus(status, (openTicks + 19) / 20);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2.0F, 1.4F);
        level.sendParticles(ParticleTypes.CRIT, getX(), getY() + getBbHeight() * 0.8, getZ(), 40, 1.0, 1.0, 1.0, 0.2);
    }

    // ---- 凍らせてあげる（ギミック・判断。第2段階から）

    private void startFreeze(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill freeze = freezeSkill();
        action = Action.FREEZE;
        timer = Math.max(20, freeze.windupTicks());
        setBusy(timer + 10);
        playAction("skill_freeze");
        cue(level, Cue.AREA);
        marked.clear();
        List<ServerPlayer> pool = new ArrayList<>();
        for (ServerPlayer p : players) {
            if (!WarmthService.encased(p)) {
                pool.add(p);
            }
        }
        java.util.Collections.shuffle(pool, new java.util.Random(random.nextLong()));
        // 3人（人数で増える）。ひとりで戦うときは、その人だけ（短い氷像）
        int count = alone() ? 1 : Math.min(pool.size() - 1, (int) Math.round(freeze.param("count", 3.0))
                + headcount() / (int) Math.max(1, freeze.param("per", 8.0)));
        count = Math.max(alone() ? 1 : Math.min(1, pool.size()), Math.min(count, (int) Math.round(freeze.param("max", 5.0))));
        for (int i = 0; i < Math.min(count, pool.size()); i++) {
            ServerPlayer player = pool.get(i);
            marked.add(player.getUUID());
            GroundMarker.place(level, player.position(), 1.4F, timer, GroundMarker.KIND_DANGER);
            player.displayClientMessage(Component.translatable("boss.amemaru.forgotten_queen.freeze_warn").withStyle(ChatFormatting.AQUA), true);
        }
        line("boss.amemaru.forgotten_queen.line.freeze");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.POWDER_SNOW_FALL, SoundSource.HOSTILE, 2.0F, 0.5F);
    }

    private void tickFreeze(ServerLevel level) {
        if (--timer > 0) {
            if (timer % 4 == 0) {
                for (UUID id : marked) {
                    ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
                    if (player != null) {
                        level.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1.0, player.getZ(), 6, 0.4, 0.8, 0.4, 0.02);
                    }
                }
            }
            return;
        }
        EnemyDef.Skill freeze = freezeSkill();
        boolean solo = alone();
        int ticks = (int) Math.round((solo ? freeze.param("solo_seconds", 5.0) : freeze.param("seconds", 20.0)) * 20.0);
        for (UUID id : marked) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player == null || !player.isAlive() || BossRoom.isDown(player)) {
                continue;
            }
            if (WarmthService.encase(player, ticks, !solo, freeze.param("solo_shatter", 0.25))) {
                statues.add(player.getUUID());
            }
        }
        marked.clear();
        if (!statues.isEmpty() && !solo) {
            tipOnce("statues");
        }
        startCooldown("freeze", cooldown(freeze));
        action = Action.RECOVER;
        timer = 8;
    }

    /** 氷像の終わり方を数える（溶けた・割れた・砕けた）。 */
    private void tickStatues(ServerLevel level) {
        if (statues.isEmpty()) {
            return;
        }
        statues.removeIf(id -> {
            WarmthService.End end = WarmthService.consumeEnd(id);
            if (end == null) {
                return false;
            }
            switch (end) {
                case THAWED -> {
                    thawed++;
                    level.sendParticles(AURORA_GREEN, getX(), getY() + getBbHeight() * 0.95, getZ(), 20, 0.6, 0.3, 0.6, 0.0);
                    level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 1.4F, 1.6F);
                    tipOnce("thawed");
                }
                case BROKEN -> broken++;
                case SHATTERED -> shattered++;
                default -> {
                }
            }
            return true;
        });
    }

    // ---- 全忘却（第3段階のギミック）

    private void startOblivion(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill oblivion = oblivionSkill();
        action = Action.OBLIVION;
        // 玉座へ戻って唱える
        List<Vec3> throne = marks(THRONE);
        if (!throne.isEmpty()) {
            Vec3 at = throne.get(0);
            level.sendParticles(WHITE, getX(), getY() + 2.0, getZ(), 40, 1.0, 2.0, 1.0, 0.0);
            moveTo(at.x, at.y, at.z + 3.0, 0.0F, 0.0F);
            level.sendParticles(WHITE, at.x, at.y + 2.0, at.z + 3.0, 40, 1.0, 2.0, 1.0, 0.0);
        }
        timer = Math.max(60, oblivion.windupTicks());
        setBusy(timer + 20);
        getNavigation().stop();
        playAction("skill_oblivion");
        cue(level, Cue.AREA);
        java.util.Arrays.fill(lampProgress, 0);
        java.util.Arrays.fill(lampLit, false);
        setStatus("oblivion", (timer + 19) / 20);
        BossRoom room = room();
        List<ServerPlayer> everyone = room == null ? players : room.participants();
        for (ServerPlayer player : everyone) {
            LostService.inflictTotalOblivion(player, timer + 40);
        }
        line("boss.amemaru.forgotten_queen.line.oblivion");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 2.0F, 1.4F);
        tipOnce("lamps");
    }

    /** 全忘却に要る、ともった灯の数（人数で増える。4まで）。 */
    private int lampsNeeded() {
        return lampsNeeded(headcount());
    }

    /** 全忘却に要る、ともった灯の数（参加者の数から。2人で1つ・3〜4人で2つ……4つまで）。 */
    public static int lampsNeeded(int headcount) {
        return Math.max(1, Math.min(4, (Math.max(1, headcount) + 1) / 2));
    }

    /** 全忘却をしのいだか：灯が要る数だけともり、灯の輪の中の人が {@code ratio} 以上。 */
    public static boolean oblivionHeld(int lit, int needed, int safe, int total, double ratio) {
        return total > 0 && lit >= needed && safe >= Math.ceil(total * ratio);
    }

    private void tickOblivion(ServerLevel level) {
        EnemyDef.Skill oblivion = oblivionSkill();
        List<Vec3> lamps = marks(LAMPS);
        FloorFeatures.LampHold hold = holdRule();
        double extra = Math.min(oblivion.param("shatter_max", 3.0), shattered) * oblivion.param("per_shatter", 1.0);
        double radius = oblivion.range();
        List<ServerPlayer> players = targets(level);
        for (int i = 0; i < Math.min(4, lamps.size()); i++) {
            Vec3 at = lamps.get(i);
            if (lampLit[i]) {
                if (timer % 10 == 0) {
                    level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1.4, at.z, 6, radius * 0.4, 0.4, radius * 0.4, 0.02);
                }
                continue;
            }
            List<ServerPlayer> near = MemoryLampService.near(level, at, radius, players);
            MemoryLampService.Mode mode = MemoryLampService.mode(near, SoloTest.standIns(level, at, radius, 3.0));
            if (mode == MemoryLampService.Mode.NONE) {
                lampProgress[i] = 0;
                continue;
            }
            lampProgress[i]++;
            int need = (int) Math.round((MemoryLampService.holdSeconds(hold, mode) + extra) * 20.0);
            if (lampProgress[i] % 5 == 0) {
                level.sendParticles(ParticleTypes.ENCHANT, at.x, at.y + 1.2, at.z, mode == MemoryLampService.Mode.MIXED ? 8 : 3, 1.2, 0.6, 1.2,
                        0.6);
                int filled = Math.min(5, lampProgress[i] * 5 / Math.max(1, need));
                for (ServerPlayer p : near) {
                    p.displayClientMessage(Component.translatable("boss.amemaru.forgotten_queen.lamp_holding",
                            Component.literal("■".repeat(filled) + "□".repeat(5 - filled)),
                            Component.translatable("message.amemaru.lamp.mode." + mode.name().toLowerCase(java.util.Locale.ROOT),
                                    String.format(java.util.Locale.ROOT, "%.0f", MemoryLampService.holdSeconds(hold, mode) + extra)))
                            .withStyle(ChatFormatting.AQUA), true);
                }
            }
            if (lampProgress[i] >= need) {
                lampLit[i] = true;
                BlockPos block = BlockPos.containing(at);
                MemoryLampService.setLit(level, block, true);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.8F, 1.2F);
                level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1.2, at.z, 40, 0.8, 1.2, 0.8, 0.06);
            }
        }
        if (timer % 20 == 0) {
            setStatus("oblivion", Math.max(0, timer / 20));
        }
        if (--timer > 0) {
            return;
        }
        // 全忘却：ともった灯の輪の外の人は、大きく受けて、全忘却が長びく
        int lit = 0;
        for (boolean b : lampLit) {
            lit += b ? 1 : 0;
        }
        int safe = 0;
        int total = 0;
        for (ServerPlayer player : players) {
            total++;
            boolean inside = false;
            for (int i = 0; i < Math.min(4, lamps.size()); i++) {
                if (lampLit[i] && lamps.get(i).distanceTo(player.position()) <= radius + 0.5) {
                    inside = true;
                    break;
                }
            }
            if (inside) {
                safe++;
                continue;
            }
            EnemyCombat.strike(this, player, oblivion.power(), null);
            LostService.inflictTotalOblivion(player, (int) Math.round(oblivion.param("fail_seconds", 12.0) * 20.0));
        }
        level.sendParticles(WHITE, getX(), getY() + 2.0, getZ(), 200, 24.0, 4.0, 24.0, 0.0);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 2.0F, 1.4F);
        boolean success = oblivionHeld(lit, lampsNeeded(), safe, total, oblivion.param("success_ratio", 0.75));
        for (ServerPlayer player : players) {
            if (success) {
                // 耐えた人の全忘却は、すぐに晴れる
                if (LostService.totalOblivion(player)) {
                    player.removeEffect(jp.amemaru.lostconnection.core.registry.ModEffects.LOST_OBLIVION.get());
                }
            }
        }
        litArenaLamps(level, false);
        startCooldown("oblivion", cooldown(oblivion));
        setStatus("", 0);
        if (success) {
            breakCrown(level);
        } else {
            line("boss.amemaru.forgotten_queen.line.oblivion_fail");
            action = Action.RECOVER;
            timer = 20;
        }
    }

    private FloorFeatures.LampHold holdRule() {
        BossRoom room = room();
        FloorFeatures.MemoryLamps lamps = room == null ? null : room.floor().features().memoryLamps();
        return lamps == null ? new FloorFeatures.LampHold(2.0, 5.0, 8.0) : lamps.hold();
    }

    /** 冠が砕ける（全忘却をしのいだ）：女王は弱る。 */
    private void breakCrown(ServerLevel level) {
        crownBroken = true;
        crownGlow = false;
        setCrown(2);
        line("boss.amemaru.forgotten_queen.line.crown");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 2.0F, 0.6F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.AMETHYST_BLOCK.defaultBlockState()), getX(),
                getY() + getBbHeight() * 0.95, getZ(), 80, 1.0, 0.6, 1.0, 0.2);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + getBbHeight() * 0.95, getZ(), 60, 1.2, 1.0, 1.2, 0.15);
        tipOnce("crown");
        open(level, (int) Math.round(oblivionSkill().param("crown_open", 8.0) * 20.0), "open_crown");
    }

    private void litArenaLamps(ServerLevel level, boolean lit) {
        for (Vec3 at : marks(LAMPS)) {
            MemoryLampService.setLit(level, BlockPos.containing(at), lit);
        }
    }

    // ---- 侍従を呼ぶ

    private int addCount() {
        EnemyDef.Skill skill = attendantsSkill();
        return Math.min((int) Math.round(skill.param("max", 4.0)),
                (int) Math.round(skill.param("count", 1.0)) + headcount() / (int) Math.max(1, skill.param("per", 6.0)));
    }

    private int aliveAdds(ServerLevel level) {
        adds.removeIf(id -> {
            Entity e = level.getEntity(id);
            return e == null || !e.isAlive();
        });
        return adds.size();
    }

    private void startSummon(ServerLevel level) {
        EnemyDef.Skill skill = attendantsSkill();
        action = Action.SUMMON;
        timer = Math.max(10, skill.windupTicks());
        setBusy(timer + 8);
        playAction("skill_summon");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.6F, 0.6F);
    }

    private void tickSummon(ServerLevel level) {
        if (--timer > 0) {
            return;
        }
        summonAdds(level, addCount() - aliveAdds(level));
        startCooldown("attendants", cooldown(attendantsSkill()));
        action = Action.RECOVER;
        timer = 8;
    }

    /** 侍従を呼ぶ（管理者・自動テストからも）。呼んだ数。 */
    public int summonAdds(ServerLevel level, int count) {
        List<Vec3> spots = new ArrayList<>(marks(ADDS));
        java.util.Collections.shuffle(spots, new java.util.Random(random.nextLong()));
        List<ServerPlayer> players = targets(level);
        int made = 0;
        for (int i = 0; i < count; i++) {
            ForgottenAttendant mob = ModEntities.FORGOTTEN_ATTENDANT.get().create(level);
            if (mob == null) {
                continue;
            }
            Vec3 at = i < spots.size() ? spots.get(i) : position().add(Math.cos(i) * 8.0, 0.0, Math.sin(i) * 8.0);
            mob.setVariant(ATTENDANT_VARIANT);
            mob.moveTo(at.x, at.y, at.z, random.nextFloat() * 360.0F, 0.0F);
            mob.setHome(BlockPos.containing(at));
            mob.setTransient(true);
            level.addFreshEntity(mob);
            if (!players.isEmpty()) {
                mob.addThreat(players.get(random.nextInt(players.size())), 1.0);
            }
            adds.add(mob.getUUID());
            level.sendParticles(WHITE, at.x, at.y + 1.0, at.z, 20, 0.4, 0.8, 0.4, 0.0);
            made++;
        }
        if (made > 0) {
            line("boss.amemaru.forgotten_queen.line.attendants");
            tipOnce("attendants");
        }
        return made;
    }

    private void discardAdds(ServerLevel level, boolean shatter) {
        for (UUID id : adds) {
            Entity entity = level.getEntity(id);
            if (entity != null) {
                if (shatter) {
                    level.sendParticles(WHITE, entity.getX(), entity.getY() + 1.0, entity.getZ(), 20, 0.4, 0.8, 0.4, 0.0);
                }
                entity.discard();
            }
        }
        adds.clear();
    }

    // ---------------------------------------------------------------- 管理者・自動テスト

    @Override
    public List<String> skillNames() {
        return SKILLS;
    }

    @Override
    public boolean forceSkill(String name) {
        if (!(level() instanceof ServerLevel level) || room() == null || !room().fighting()) {
            return false;
        }
        List<ServerPlayer> players = targets(level);
        if (players.isEmpty()) {
            return false;
        }
        clearTelegraph();
        endStance();
        action = Action.NONE;
        clearBusy();
        ServerPlayer top = topThreat() != null && players.contains(topThreat()) ? topThreat() : players.get(0);
        switch (name) {
            case "fan" -> startFan(level, top);
            case "lance" -> startLance(level, players);
            case "blizzard" -> startBlizzard(level);
            case "mark" -> startMark(level, players);
            case "roll" -> startRoll(level);
            case "shards" -> {
                for (ServerPlayer p : players) {
                    far.put(p.getUUID(), (int) Math.round(shardsSkill().param("after", 8.0) * 20.0));
                }
                return true;
            }
            case "prayer" -> startPrayer(level);
            case "freeze" -> startFreeze(level, players);
            case "oblivion" -> startOblivion(level, players);
            case "attendants" -> startSummon(level);
            case "crown" -> breakCrown(level);
            default -> {
                return false;
            }
        }
        return true;
    }

    /** 自動テスト：全忘却の灯を、その場でともす（灯の番号）。 */
    public void testLightLamp(int index) {
        if (index >= 0 && index < lampLit.length) {
            lampLit[index] = true;
        }
    }

    /** 自動テスト：今の技の時をすぐに来させる。 */
    public void testFinishAction() {
        if (timer > 1) {
            timer = 1;
        }
    }

    public boolean crownBroken() {
        return crownBroken;
    }

    public boolean crownGlowing() {
        return crownGlow;
    }

    public int thawedCount() {
        return thawed;
    }

    public int brokenCount() {
        return broken;
    }

    public int shatteredCount() {
        return shattered;
    }

    public boolean opened() {
        return action == Action.OPEN;
    }

    public String actionName() {
        return action.name().toLowerCase(java.util.Locale.ROOT);
    }

    public Set<UUID> statues() {
        return statues;
    }

    public int lampsNeededForTest() {
        return lampsNeeded();
    }

    /** 自動テスト：冠を砕く（全忘却をしのいだときと同じ）。 */
    public void testBreakCrown() {
        if (level() instanceof ServerLevel level) {
            breakCrown(level);
        }
    }

    /** 自動テスト：溶かした氷像の数を決める（弱ったあとの受けるダメージ）。 */
    public void testSetThawed(int count) {
        thawed = Math.max(0, count);
    }

    /** 自動テスト：氷像の終わり方をすぐに数える。 */
    public void testTickStatues() {
        if (level() instanceof ServerLevel level) {
            tickStatues(level);
        }
    }
}
