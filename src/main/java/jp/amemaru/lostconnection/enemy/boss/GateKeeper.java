package jp.amemaru.lostconnection.enemy.boss;

import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.throne.BuffEater;
import jp.amemaru.lostconnection.entity.GroundMarker;
import jp.amemaru.lostconnection.tower.BossRoom;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.SoloTest;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 守護領域の四門の、門の番人（12月7日。19階のボス。Phase 0-A 9章の19階「守護領域の四門。断絶・忘却・静寂・零化の4つの門の番人を、
 * 4つの隊が5分以内に倒す」・3章のNULLの力の表）【補完】。守護領域の核（{@link GateCore}）が、戦いのはじめに4つの門の間へ呼ぶ。
 *
 * <p>どの番人も、ふつうの技4つ（門の打ち・門の一閃・環の波・門の波動）と、門ごとの技3つ（特殊・縛る・門のギミック）を持つ。
 * 第2段階（HP 50%から）で門のギミックが加わり、技の間が短くなる。HPが0になると、番人は膝をつき（打てない）、その門の結界が開く。
 * 最初の門が開いてから決まった秒のうちに4つの門が開けば、四門突破（核が受けもつ）。間に合わなければ、番人は立ち上がる（HPはもとに戻る）。
 *
 * <ul>
 *   <li>断絶の門番（{@link #KIND_SEVER}）：断ちの線（いちばん遠い人へ長い線。「断線」）・断ちの糸（ふたりを結ぶ。離れていると「孤立」）・
 *       断絶の門（結び杭に、決まった数の人が立てば止まる。止まらなければ全断絶）</li>
 *   <li>忘却の門番（{@link #KIND_OBLIVION}）：忘却の霧（円の中の人のスキルの枠をひとつ「忘却」）・名の消失（「名奪い」と縫い止め。
 *       仲間がそばでしゃがむとほどける）・忘却の門（四色の印のひとつが光る。覚えて、その印の上へ）</li>
 *   <li>静寂の門番（{@link #KIND_SILENCE}）：静寂の鐘（円の中の人を「静寂」の強さ1）・音のない刃（音も床の印もない、まわりの円）・
 *       静寂の門（長い祈り。鳴らない鐘を鳴らすか、構えを崩すと止まる。止まらなければ完全な静寂）</li>
 *   <li>零化の門番（{@link #KIND_NULL}）：零の場（足もとから広がる円。強化を消し「届かぬ手」）・零への秒読み（印の人のまわりで弾ける）・
 *       零化の門（力の台と守りの台。多くの人が乗った台で、しばらくの受けるダメージが変わる）</li>
 * </ul>
 */
public class GateKeeper extends AmemaruBoss {
    public static final int KIND_SEVER = 0;
    public static final int KIND_OBLIVION = 1;
    public static final int KIND_SILENCE = 2;
    public static final int KIND_NULL = 3;
    public static final String[] GATE_IDS = {"sever", "oblivion", "silence", "null"};
    public static final List<String> SKILLS = List.of("strike", "slash", "wave", "volley", "special", "bind", "gate");
    private static final EntityDataAccessor<Boolean> DATA_FALLEN = SynchedEntityData.defineId(GateKeeper.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions[] DUST = {
            new DustParticleOptions(new Vector3f(1.0F, 0.3F, 0.26F), 1.4F),
            new DustParticleOptions(new Vector3f(0.95F, 0.97F, 1.0F), 1.4F),
            new DustParticleOptions(new Vector3f(0.55F, 0.66F, 0.95F), 1.4F),
            new DustParticleOptions(new Vector3f(0.35F, 0.35F, 0.4F), 1.4F)};
    private static final String[] SIGIL_COLORS = {"red", "blue", "yellow", "lime"};

    enum Action { NONE, STRIKE, SLASH, WAVE, VOLLEY, SPECIAL, BIND, GATE, STAGGER, RECOVER }

    private final int kind;
    @Nullable
    private UUID coreId;
    @Nullable
    private List<ServerPlayer> testTargets;
    private Action action = Action.NONE;
    private int timer;
    private Vec3 aim = Vec3.ZERO;
    private final List<Vec3> marks = new ArrayList<>();
    private final List<UUID> marked = new ArrayList<>();
    /** 門のギミックの答え（忘却の門：光った印。零化の門：決まった台）。 */
    private int answer = -1;
    private final Set<Integer> rung = new HashSet<>();
    /** 断ちの糸：結ばれたふたり（ひとりなら、番人と結ばれる）。 */
    @Nullable
    private UUID tieA;
    @Nullable
    private UUID tieB;
    private int tieTicks;
    /** 零化の門の決めごとの残り（tick）と、それで変わった攻めの倍率。 */
    private int choiceTicks;
    private double choiceTaken = 1.0;
    private boolean finishing;
    private final Set<String> tips = new HashSet<>();
    /** 自動テスト：門の間（まん中・半径・印）。null なら階の定義から。 */
    @Nullable
    private Vec3 testCenter;
    private double testRadius;
    @Nullable
    private Map<String, List<Vec3>> testMarks;

    public GateKeeper(EntityType<? extends GateKeeper> type, Level level) {
        super(type, level, colorOf(type));
        this.kind = kindOf(type);
    }

    private static BossEvent.BossBarColor colorOf(EntityType<?> type) {
        return switch (kindOf(type)) {
            case KIND_SEVER -> BossEvent.BossBarColor.RED;
            case KIND_OBLIVION -> BossEvent.BossBarColor.WHITE;
            case KIND_SILENCE -> BossEvent.BossBarColor.BLUE;
            default -> BossEvent.BossBarColor.PURPLE;
        };
    }

    /** エンティティの種類から、門（{@link #KIND_SEVER} など）。 */
    public static int kindOf(EntityType<?> type) {
        net.minecraft.resources.ResourceLocation id = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(type);
        String path = id == null ? "" : id.getPath();
        return switch (path) {
            // 12月7日：20階の NULL の投影体（{@link jp.amemaru.lostconnection.enemy.finale.NullProjection}）も同じ並び
            case "oblivion_keeper", "oblivion_projection" -> KIND_OBLIVION;
            case "silence_keeper", "silence_projection" -> KIND_SILENCE;
            case "null_keeper", "zero_projection" -> KIND_NULL;
            default -> KIND_SEVER;
        };
    }

    /** その門の番人のエンティティの種類。 */
    public static EntityType<GateKeeper> typeOf(int kind) {
        return switch (kind) {
            case KIND_OBLIVION -> ModEntities.OBLIVION_KEEPER.get();
            case KIND_SILENCE -> ModEntities.SILENCE_KEEPER.get();
            case KIND_NULL -> ModEntities.NULL_KEEPER.get();
            default -> ModEntities.SEVER_KEEPER.get();
        };
    }

    public int kind() {
        return kind;
    }

    public String gateId() {
        return GATE_IDS[kind];
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_FALLEN, false);
    }

    @Override
    public String assetName() {
        return GATE_IDS[kind] + "_keeper";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_strike", "skill_slash", "skill_wave", "skill_volley", "skill_special", "skill_bind", "skill_gate",
                "fallen", "rise", "stunned"};
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    @Override
    protected double defaultScale(EnemyDef def) {
        // 門の間（半径22）に合わせる（部屋の広さ＝守護領域全体では大きくしない）。12月9日：後半のボスとして19階の分だけ大きく
        return BOSS_SCALE * 1.1 * lateFloorFactor(19);
    }

    @Override
    public Map<String, Boolean> boneToggles() {
        return Map.of("open_ring", fallen());
    }

    @Override
    protected int phaseFor(double ratio) {
        return ratio > 0.5 ? 1 : 2;
    }

    // ---------------------------------------------------------------- 核・門の間

    /** 核とつなぐ（核が呼んだとき）。 */
    public void setCore(@Nullable GateCore core) {
        this.coreId = core == null ? null : core.getUUID();
    }

    @Nullable
    public GateCore core() {
        if (coreId == null || !(level() instanceof ServerLevel level)) {
            return null;
        }
        return level.getEntity(coreId) instanceof GateCore c && c.isAlive() && !c.isRemoved() ? c : null;
    }

    @Override
    protected boolean companionOf(BossRoom room) {
        GateCore core = core();
        return core != null && room.owns(core);
    }

    /** 戦っているか（核の部屋が戦いの間・自動テストの人がいる）。 */
    public boolean fighting() {
        BossRoom room = room();
        return room != null && room.fighting() || room == null && testTargets != null;
    }

    @Nullable
    private FloorDef floorDef() {
        return level() instanceof ServerLevel level ? FloorDefs.floorAt(level, position()) : null;
    }

    @Nullable
    private FloorFeatures.Gate gateDef() {
        FloorDef def = floorDef();
        FloorFeatures.Core core = def == null ? null : def.features().core();
        return core == null ? null : core.gate(gateId());
    }

    /**
     * 12月7日：門の間を、階の定義の {@code core.gates} の外から決める（20階の NULL の投影体は、環の足場。世界の位置）。null なら
     * 階の定義の門の間。
     */
    @Nullable
    protected Vec3 chamberCenterOverride() {
        return null;
    }

    /** 12月7日：門の間の半径を外から決める（0 以下なら階の定義の門の間）。 */
    protected double chamberRadiusOverride() {
        return -1.0;
    }

    /** 門の間のまん中（世界の位置。門の間がなければ、今いる所）。 */
    public Vec3 chamberCenter() {
        if (testCenter != null) {
            return testCenter;
        }
        Vec3 over = chamberCenterOverride();
        if (over != null) {
            return over;
        }
        FloorDef def = floorDef();
        FloorFeatures.Gate gate = gateDef();
        return gate == null || def == null ? position() : def.originVec().add(gate.center());
    }

    public double chamberRadius() {
        if (testCenter != null) {
            return testRadius;
        }
        double over = chamberRadiusOverride();
        if (over > 0.0) {
            return over;
        }
        FloorFeatures.Gate gate = gateDef();
        return gate == null ? 22.0 : gate.radius();
    }

    /** 門の間の印（{@code boss_marks} の knots・sigils・bells・pedestals。世界の位置）。 */
    private List<Vec3> chamberMarks(String key) {
        if (testMarks != null) {
            return new ArrayList<>(testMarks.getOrDefault(key, List.of()));
        }
        FloorDef def = floorDef();
        List<Vec3> out = new ArrayList<>();
        if (def == null) {
            return out;
        }
        for (BlockPos p : def.features().bossMarks(key)) {
            out.add(Vec3.atBottomCenterOf(def.world(p)));
        }
        return out;
    }

    // ---------------------------------------------------------------- 人

    /** 戦っている人（門の間の中の人。自動テストでは決めた人）。 */
    public List<ServerPlayer> targets(ServerLevel level) {
        List<ServerPlayer> list = new ArrayList<>();
        if (testTargets != null) {
            for (ServerPlayer player : testTargets) {
                if (player.isAlive() && !player.isRemoved() && !player.isSpectator()) {
                    list.add(player);
                }
            }
            return list;
        }
        Vec3 c = chamberCenter();
        double r = chamberRadius() + 2.5;
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && !player.isCreative() && !BossRoom.isDown(player)
                    && Math.hypot(player.getX() - c.x, player.getZ() - c.z) <= r && Math.abs(player.getY() - c.y) < 12.0) {
                list.add(player);
            }
        }
        return list;
    }

    protected boolean alone() {
        if (testTargets != null) {
            return testTargets.size() <= 1;
        }
        if (SoloTest.on()) {
            return true;
        }
        return level() instanceof ServerLevel level && targets(level).size() <= 1;
    }

    /** 自動テストの、戦っている人が決まっているか（{@link #testTargets}）。 */
    protected boolean testing() {
        return testTargets != null;
    }

    /** 自動テスト：部屋のないときに、戦っている人とみなす人たち（null で戻す）。 */
    public void testTargets(@Nullable List<ServerPlayer> players) {
        testTargets = players == null ? null : List.copyOf(players);
    }

    /** 自動テスト：階の外で、門の間（まん中・半径）と、門のギミックの印（knots・sigils・bells・pedestals）を決める。 */
    public void testChamber(Vec3 center, double radius, Map<String, List<Vec3>> marks) {
        testCenter = center;
        testRadius = radius;
        testMarks = Map.copyOf(marks);
    }

    private void tipOnce(String key) {
        if (tips.add(key) && level() instanceof ServerLevel level) {
            for (ServerPlayer p : targets(level)) {
                jp.amemaru.lostconnection.network.ModNetwork.sendTo(p, new jp.amemaru.lostconnection.network.s2c.StoryTextS2C(
                        jp.amemaru.lostconnection.network.s2c.StoryTextS2C.Kind.TIP, "",
                        Component.translatable(keyBase() + "tip." + key).getString(), 100));
            }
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

    private void strike(ServerLevel level, ServerPlayer p, double power) {
        EnemyCombat.strike(this, p, power * choicePower(), null);
    }

    /** 零化の門の決めごとで変わった、番人の攻めの倍率（力＝みなが多く受ける・守り＝少なく受ける）。 */
    private double choicePower() {
        if (choiceTicks <= 0 || kind != KIND_NULL) {
            return 1.0;
        }
        EnemyDef.Skill g = skill("gate", 2.2, 8.0, 40.0, 3.0);
        return answer == 0 ? g.param("power_dealt", 1.3) : g.param("guard_dealt", 0.7);
    }

    // ---------------------------------------------------------------- 膝をつく・立ち上がる

    /** 膝をついているか（門が開いている）。 */
    public boolean fallen() {
        return entityData.get(DATA_FALLEN);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (fallen() && !level().isClientSide()) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public double damageTakenMultiplier(@Nullable net.minecraft.world.entity.Entity attacker) {
        double m = 1.0;
        if (action == Action.STAGGER) {
            m *= skill("slash", 1.6, 1.6, 10.0, 18.0).param("stagger_taken", 1.3);
        }
        if (choiceTicks > 0 && kind == KIND_NULL) {
            EnemyDef.Skill g = skill("gate", 0.0, 8.0, 40.0, 3.0);
            m *= answer == 0 ? g.param("power_taken", 1.5) : g.param("guard_taken", 0.8);
        }
        return m;
    }

    /**
     * 知らせ・手がかりの言語キーの頭（{@code boss.amemaru.gate_keeper.}）。12月7日：20階の NULL の投影体は、門でなく環の言葉
     * （{@code boss.amemaru.null_projection.}）。
     */
    protected String keyBase() {
        return "boss.amemaru.gate_keeper.";
    }

    /**
     * 断絶の門の結び杭・静寂の門の鳴らない鐘で、要る数（ひとりなら1・ふだんは2）。12月7日：20階の投影体は、環にいる人が多いほど
     * 多い（{@link jp.amemaru.lostconnection.enemy.finale.NullProjection}）。
     */
    protected int gateNeed() {
        return alone() ? 1 : 2;
    }

    /** HPが0になったとき、膝をつく（門が開く）か。12月7日：20階の投影体は膝をつかず、ほどける（ふつうに倒れる）。 */
    protected boolean fallsOnDeath() {
        return true;
    }

    @Override
    public void die(DamageSource source) {
        if (finishing || !fallsOnDeath() || !(level() instanceof ServerLevel level) || isRemoved()) {
            setRoom(null);
            super.die(source);
            return;
        }
        GateCore core = core();
        if (core == null && testTargets == null) {
            setRoom(null);
            super.die(source);
            return;
        }
        fall(level);
    }

    /** 膝をつく（門が開く。核に知らせる）。自動テストからも。 */
    public void fall(ServerLevel level) {
        setHealth(getMaxHealth());
        setEnemyHp(Math.max(1.0, getEnemyMaxHp() * 0.001));
        getNavigation().stop();
        clearTelegraph();
        endStance();
        clearAction();
        entityData.set(DATA_FALLEN, true);
        playAction("fallen");
        setStatus("fallen", 0);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ARMOR_EQUIP_CHAIN, SoundSource.HOSTILE, 2.0F, 0.5F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 2.0F, 0.7F);
        level.sendParticles(DUST[kind], getX(), getY() + 1.5, getZ(), 80, 1.2, 1.4, 1.2, 0.02);
        FloorDef def = floorDef();
        if (def != null) {
            jp.amemaru.lostconnection.tower.core.CoreService.setGateOpen(level, def, gateId(), true);
        }
        GateCore core = core();
        if (core != null) {
            core.onKeeperFell(level, this);
        }
    }

    /** 立ち上がる（決まった秒のうちに四門が開かなかった。HPはもとに戻り、門は閉じ直す）。 */
    public void rise(ServerLevel level) {
        if (!fallen()) {
            return;
        }
        entityData.set(DATA_FALLEN, false);
        setEnemyHp(getEnemyMaxHp());
        playAction("rise");
        setStatus("watch", 0);
        clearAction();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 2.0F, 0.6F);
        level.sendParticles(DUST[kind], getX(), getY() + 1.5, getZ(), 60, 1.0, 1.2, 1.0, 0.02);
        FloorDef def = floorDef();
        if (def != null) {
            jp.amemaru.lostconnection.tower.core.CoreService.setGateOpen(level, def, gateId(), false);
        }
    }

    /**
     * 四門突破：番人は倒れる（倒れた知らせは出さない。部屋の勝ちは核が受けもつ）。番人を打った人それぞれに、その番人の落とし物と
     * 経験値（レアの「四門の印」も。0-A 21章「四門の番人 → 四門の印」）。
     */
    public void perish(ServerLevel level) {
        finishing = true;
        setRoom(null);
        clearParticipants();
        entityData.set(DATA_FALLEN, false);
        clearAction();
        clearTelegraph();
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.5, getZ(), 100, 1.2, 1.8, 1.2, 0.06);
        level.sendParticles(DUST[kind], getX(), getY() + 1.5, getZ(), 60, 1.0, 1.4, 1.0, 0.02);
        setEnemyHp(0.0);
        setHealth(0.0F);
        die(damageSources().generic());
    }

    private void clearAction() {
        action = Action.NONE;
        timer = 0;
        marks.clear();
        marked.clear();
        rung.clear();
        answer = kind == KIND_NULL && choiceTicks > 0 ? answer : -1;
    }

    @Override
    public void resetFight() {
        super.resetFight();
        clearAction();
        tieA = null;
        tieB = null;
        tieTicks = 0;
        choiceTicks = 0;
        answer = -1;
        entityData.set(DATA_FALLEN, false);
    }

    @Override
    protected boolean acting() {
        return action != Action.NONE && action != Action.RECOVER;
    }

    // ---------------------------------------------------------------- 毎 tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (fallen() && random.nextInt(4) == 0) {
                level().addParticle(ParticleTypes.END_ROD, getRandomX(1.2), getY() + random.nextDouble() * getBbHeight(), getRandomZ(1.2),
                        0.0, 0.03, 0.0);
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || !isAlive() || isRemoved()) {
            return;
        }
        if (fallen()) {
            getNavigation().stop();
            setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
            return;
        }
        if (!fighting()) {
            if (action != Action.NONE) {
                clearAction();
                clearTelegraph();
            }
            return;
        }
        if (choiceTicks > 0 && --choiceTicks == 0) {
            answer = -1;
        }
        tickTie(level);
        stayInChamber();
        if (tickCount % 10 == 0 && action == Action.NONE) {
            setStatus("watch", 0);
        }
        switch (action) {
            case NONE -> choose(level);
            case STRIKE -> tickStrike(level);
            case SLASH -> tickSlash(level);
            case WAVE -> tickWave(level);
            case VOLLEY -> tickVolley(level);
            case SPECIAL -> tickSpecial(level);
            case BIND -> tickBind(level);
            case GATE -> tickGate(level);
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

    /** 門の間から出ない（出たら、まん中の方へ戻る）。 */
    private void stayInChamber() {
        Vec3 c = chamberCenter();
        double d = Math.hypot(getX() - c.x, getZ() - c.z);
        if (d > chamberRadius() - 3.0 && action == Action.NONE) {
            getNavigation().moveTo(c.x, c.y, c.z, 1.0);
        }
    }

    private void choose(ServerLevel level) {
        if (isBusy() || breatheTicks() > 0) {
            return;
        }
        List<ServerPlayer> players = targets(level);
        if (players.isEmpty()) {
            getNavigation().stop();
            return;
        }
        ServerPlayer top = topThreat();
        if (top == null || !players.contains(top)) {
            top = players.get(random.nextInt(players.size()));
        }
        setTarget(top);
        if (phase() >= 2 && ready("gate")) {
            startGate(level, players);
            return;
        }
        if (ready("volley")) {
            startVolley(level, players);
            return;
        }
        if (ready("special")) {
            startSpecial(level, players, top);
            return;
        }
        if (ready("bind") && tieTicks <= 0) {
            startBind(level, players, top);
            return;
        }
        double distance = top.distanceTo(this) - getBbWidth() / 2.0;
        if (ready("wave") && distance <= skill("wave", 1.3, 1.6, 12.0, 12.0).range()) {
            startWave(level);
            return;
        }
        if (ready("slash") && distance >= 4.0) {
            startSlash(level, top);
            return;
        }
        if (distance <= skill("strike", 1.1, 0.9, 2.6, 5.0).range() && ready("strike")) {
            startStrike(level, top);
            return;
        }
        getNavigation().moveTo(top, 1.0);
    }

    // ---------------------------------------------------------------- ふつうの技

    /** 門の打ち（通常。前の扇。自動テストからも）。 */
    public boolean startStrike(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill s = skill("strike", 1.1, 0.9, 2.6, 5.0);
        getNavigation().stop();
        faceTowards(target.position());
        action = Action.STRIKE;
        timer = Math.max(10, s.windupTicks());
        playAction("skill_strike");
        setTelegraph(TELEGRAPH_CONE, timer, getYRot(), (float) (s.range() + getBbWidth() / 2.0), (float) s.param("angle", 100.0));
        return true;
    }

    private void tickStrike(ServerLevel level) {
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = skill("strike", 1.1, 0.9, 2.6, 5.0);
        impactFx("strike");
        clearTelegraph();
        for (ServerPlayer p : targets(level)) {
            if (p.distanceTo(this) - getBbWidth() / 2.0 <= s.range() && inFront(p.position(), s.param("angle", 100.0) / 2.0)) {
                strike(level, p, s.power());
            }
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.4F, 0.7F);
        startCooldown("strike", cooldown(s));
        recover(8);
    }

    /** 門の一閃（強。長い線。崩せる構え。自動テストからも）。 */
    public boolean startSlash(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill s = skill("slash", 1.6, 1.6, 10.0, 18.0);
        getNavigation().stop();
        faceTowards(target.position());
        Vec3 d = target.position().subtract(position());
        aim = new Vec3(d.x, 0.0, d.z).lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0F, getYRot()) : new Vec3(d.x, 0.0, d.z).normalize();
        action = Action.SLASH;
        timer = Math.max(16, s.windupTicks());
        playAction("skill_slash");
        setTelegraph(TELEGRAPH_LINE, timer, getYRot(), (float) s.range(), (float) s.param("width", 3.0));
        beginStance(level, timer, getEnemyMaxHp() * s.param("break", 0.06));
        return true;
    }

    private void tickSlash(ServerLevel level) {
        getNavigation().stop();
        int stance = tickStance();
        EnemyDef.Skill s = skill("slash", 1.6, 1.6, 10.0, 18.0);
        if (stance == STANCE_BROKEN) {
            clearTelegraph();
            startCooldown("slash", cooldown(s));
            stagger(level, ticks(s.param("stagger", 3.0)));
            announce(keyBase() + "broken", ChatFormatting.AQUA, (int) Math.round(s.param("stagger", 3.0)));
            return;
        }
        if (stance == STANCE_HOLD) {
            return;
        }
        impactFx("slash");
        clearTelegraph();
        double half = s.param("width", 3.0) / 2.0 + 0.4;
        for (ServerPlayer p : targets(level)) {
            Vec3 rel = p.position().subtract(position());
            double along = rel.x * aim.x + rel.z * aim.z;
            double side = Math.abs(rel.x * aim.z - rel.z * aim.x);
            if (along >= -0.5 && along <= s.range() + 0.5 && side <= half) {
                strike(level, p, s.power());
            }
        }
        for (int k = 1; k < (int) s.range(); k += 2) {
            Vec3 p = position().add(aim.scale(k));
            level.sendParticles(DUST[kind], p.x, p.y + 1.0, p.z, 3, 0.3, 0.3, 0.3, 0.0);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_THROW, SoundSource.HOSTILE, 1.6F, 0.6F);
        startCooldown("slash", cooldown(s));
        recover(14);
    }

    private void stagger(ServerLevel level, int t) {
        action = Action.STAGGER;
        timer = t;
        endStance();
        playAction("stunned");
        setStatus("open_stagger", (t + 19) / 20);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.4F, 0.6F);
    }

    /** 環の波（範囲。まわりの輪の内がわか外へ。自動テストからも）。 */
    public boolean startWave(ServerLevel level) {
        EnemyDef.Skill s = skill("wave", 1.3, 1.6, 12.0, 12.0);
        getNavigation().stop();
        action = Action.WAVE;
        timer = Math.max(16, s.windupTicks());
        playAction("skill_wave");
        setTelegraph(TELEGRAPH_CIRCLE, timer, getYRot(), (float) (s.range() + getBbWidth() / 2.0), (float) s.param("inner", 5.0));
        cue(level, Cue.AREA);
        return true;
    }

    private void tickWave(ServerLevel level) {
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = skill("wave", 1.3, 1.6, 12.0, 12.0);
        impactFx("wave");
        clearTelegraph();
        double inner = s.param("inner", 5.0);
        for (ServerPlayer p : targets(level)) {
            double d = p.distanceTo(this) - getBbWidth() / 2.0;
            if (d >= inner && d <= s.range()) {
                strike(level, p, s.power());
            }
        }
        level.sendParticles(DUST[kind], getX(), getY() + 0.3, getZ(), 120, s.range() * 0.5, 0.2, s.range() * 0.5, 0.02);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.2F, 0.8F);
        startCooldown("wave", cooldown(s));
        recover(12);
    }

    /** 門の波動（全員を狙う技：門の間の人みなの足もとに円。自動テストからも）。 */
    public boolean startVolley(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill s = skill("volley", 1.2, 2.0, 22.0, 2.6);
        action = Action.VOLLEY;
        timer = Math.max(20, s.windupTicks());
        marks.clear();
        for (ServerPlayer p : players) {
            Vec3 at = p.position();
            marks.add(at);
            GroundMarker.place(level, at, (float) s.range(), timer, GroundMarker.KIND_DANGER, whiteGround());
        }
        playAction("skill_volley");
        cue(level, Cue.AREA);
        announce(keyBase() + "volley", ChatFormatting.RED);
        return true;
    }

    private void tickVolley(ServerLevel level) {
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = skill("volley", 1.2, 2.0, 22.0, 2.6);
        for (ServerPlayer p : targets(level)) {
            for (Vec3 m : marks) {
                if (Math.hypot(p.getX() - m.x, p.getZ() - m.z) <= s.range()) {
                    strike(level, p, s.power());
                    break;
                }
            }
        }
        for (Vec3 m : marks) {
            level.sendParticles(DUST[kind], m.x, m.y + 0.3, m.z, 30, s.range() * 0.5, 0.2, s.range() * 0.5, 0.02);
        }
        marks.clear();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.0F, 1.1F);
        startCooldown("volley", cooldown(s));
        recover(10);
    }

    private void recover(int t) {
        action = Action.RECOVER;
        timer = t;
    }

    /** 技のはじめの間（核が呼んだとき。呼ばれてすぐに大きな技を出さない）。 */
    public void armCooldowns() {
        startCooldown("slash", ticks(skill("slash", 1.6, 1.6, 10.0, 18.0).param("first", 6.0)));
        startCooldown("wave", ticks(skill("wave", 1.3, 1.6, 12.0, 12.0).param("first", 9.0)));
        startCooldown("volley", ticks(skill("volley", 1.2, 2.0, 22.0, 2.6).param("first", 16.0)));
        startCooldown("special", ticks(skill("special", 1.2, 1.5, 14.0, 26.0).param("first", 8.0)));
        startCooldown("bind", ticks(skill("bind", 1.0, 1.2, 18.0, 10.0).param("first", 12.0)));
        startCooldown("gate", ticks(skill("gate", 2.2, 8.0, 40.0, 3.0).param("first", 4.0)));
    }

    // ---------------------------------------------------------------- 門ごとの特殊な技

    /** 門ごとの特殊な技（断ちの線・忘却の霧・静寂の鐘・零の場。自動テストからも）。 */
    public boolean startSpecial(ServerLevel level, List<ServerPlayer> players, ServerPlayer top) {
        EnemyDef.Skill s = skill("special", 1.2, 1.5, 14.0, 26.0);
        getNavigation().stop();
        action = Action.SPECIAL;
        timer = Math.max(16, s.windupTicks());
        marks.clear();
        marked.clear();
        playAction("skill_special");
        switch (kind) {
            case KIND_SEVER -> {
                ServerPlayer far = top;
                for (ServerPlayer p : players) {
                    if (p.distanceTo(this) > far.distanceTo(this)) {
                        far = p;
                    }
                }
                faceTowards(far.position());
                Vec3 d = far.position().subtract(position());
                aim = new Vec3(d.x, 0.0, d.z).lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0F, getYRot())
                        : new Vec3(d.x, 0.0, d.z).normalize();
                setTelegraph(TELEGRAPH_LINE, timer, getYRot(), (float) s.range(), (float) s.param("width", 2.5));
            }
            case KIND_OBLIVION -> {
                Vec3 at = top.position();
                marks.add(at);
                GroundMarker.place(level, at, (float) s.param("radius", 4.0), timer, GroundMarker.KIND_DANGER, whiteGround());
            }
            case KIND_SILENCE -> {
                int count = players.size() >= 3 ? 2 : 1;
                List<ServerPlayer> pool = new ArrayList<>(players);
                for (int i = 0; i < count && !pool.isEmpty(); i++) {
                    ServerPlayer p = i == 0 && pool.contains(top) ? top : pool.get(random.nextInt(pool.size()));
                    pool.remove(p);
                    marks.add(p.position());
                    GroundMarker.place(level, p.position(), (float) s.param("radius", 3.5), timer, GroundMarker.KIND_DANGER, whiteGround());
                }
            }
            default -> setTelegraph(TELEGRAPH_CIRCLE, timer, getYRot(), (float) (s.param("radius", 7.0) + getBbWidth() / 2.0));
        }
        return true;
    }

    private void tickSpecial(ServerLevel level) {
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = skill("special", 1.2, 1.5, 14.0, 26.0);
        impactFx("special");
        clearTelegraph();
        switch (kind) {
            case KIND_SEVER -> {
                double half = s.param("width", 2.5) / 2.0 + 0.4;
                for (ServerPlayer p : targets(level)) {
                    Vec3 rel = p.position().subtract(position());
                    double along = rel.x * aim.x + rel.z * aim.z;
                    double side = Math.abs(rel.x * aim.z - rel.z * aim.x);
                    if (along >= -0.5 && along <= s.range() + 0.5 && side <= half) {
                        strike(level, p, s.power());
                        LostService.inflict(p, ModEffects.LOST_SEVER.get(), ticks(s.param("seconds", 8.0)));
                    }
                }
                for (int k = 1; k < (int) s.range(); k += 2) {
                    Vec3 p = position().add(aim.scale(k));
                    level.sendParticles(DUST[kind], p.x, p.y + 1.0, p.z, 2, 0.2, 0.2, 0.2, 0.0);
                }
                tipOnce("cutline");
            }
            case KIND_OBLIVION -> {
                double r = s.param("radius", 4.0);
                for (Vec3 m : marks) {
                    for (ServerPlayer p : targets(level)) {
                        if (Math.hypot(p.getX() - m.x, p.getZ() - m.z) <= r) {
                            strike(level, p, s.power() * 0.6);
                            LostService.inflictOblivion(p, p.getRandom().nextInt(LostService.SKILL_SLOTS), ticks(s.param("seconds", 10.0)));
                        }
                    }
                    level.sendParticles(ParticleTypes.WHITE_ASH, m.x, m.y + 0.5, m.z, 60, r * 0.5, 0.4, r * 0.5, 0.01);
                }
                tipOnce("fog");
            }
            case KIND_SILENCE -> {
                double r = s.param("radius", 3.5);
                for (Vec3 m : marks) {
                    for (ServerPlayer p : targets(level)) {
                        if (Math.hypot(p.getX() - m.x, p.getZ() - m.z) <= r) {
                            strike(level, p, s.power() * 0.5);
                            LostService.inflict(p, ModEffects.LOST_SILENCE.get(), ticks(s.param("seconds", 8.0)), 1);
                        }
                    }
                }
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 2.0F, 0.5F);
                tipOnce("bell");
            }
            default -> {
                double r = s.param("radius", 7.0) + getBbWidth() / 2.0;
                for (ServerPlayer p : targets(level)) {
                    if (p.distanceTo(this) <= r) {
                        BuffEater.devourAll(p);
                        LostService.inflict(p, ModEffects.LOST_UNREACHED.get(), ticks(s.param("seconds", 5.0)));
                        strike(level, p, s.power() * 0.6);
                    }
                }
                level.sendParticles(DUST[kind], getX(), getY() + 0.3, getZ(), 120, r * 0.5, 0.2, r * 0.5, 0.02);
                tipOnce("zero");
            }
        }
        marks.clear();
        startCooldown("special", cooldown(s));
        recover(12);
    }

    // ---------------------------------------------------------------- 縛る技

    /** 門ごとの縛る技（断ちの糸・名の消失・音のない刃・零への秒読み。自動テストからも）。 */
    public boolean startBind(ServerLevel level, List<ServerPlayer> players, ServerPlayer top) {
        EnemyDef.Skill s = skill("bind", 1.0, 1.2, 18.0, 10.0);
        marked.clear();
        switch (kind) {
            case KIND_SEVER -> {
                // 断ちの糸：ふたりを結ぶ（ひとりなら番人と結ぶ）。すぐに結び、終わったときの距離で決まる
                tieA = top.getUUID();
                tieB = null;
                if (players.size() >= 2) {
                    List<ServerPlayer> pool = new ArrayList<>(players);
                    pool.remove(top);
                    tieB = pool.get(random.nextInt(pool.size())).getUUID();
                }
                tieTicks = ticks(s.param("seconds", 10.0));
                playAction("skill_bind");
                announce(keyBase() + "tether", ChatFormatting.YELLOW, (int) Math.round(s.param("far", 8.0)));
                tipOnce("tether");
                startCooldown("bind", cooldown(s));
                return true;
            }
            case KIND_OBLIVION -> {
                LostService.inflict(top, ModEffects.LOST_NAMELESS.get(), ticks(s.param("seconds", 10.0)));
                top.addEffect(new MobEffectInstance(ModEffects.ROOTED.get(), ticks(s.param("root", 3.0)), 0, false, true, true));
                marked.add(top.getUUID());
                action = Action.BIND;
                timer = ticks(s.param("root", 3.0));
                playAction("skill_bind");
                top.displayClientMessage(Component.translatable(keyBase() + "erased").withStyle(ChatFormatting.GRAY), true);
                tipOnce("erase");
                startCooldown("bind", cooldown(s));
                return true;
            }
            case KIND_SILENCE -> {
                // 音のない刃：音も床の印もない（体の動きだけ）。少し長めの溜め
                getNavigation().stop();
                action = Action.BIND;
                timer = Math.max(20, s.windupTicks());
                playAction("skill_bind");
                return true;
            }
            default -> {
                // 零への秒読み：ひとりに印
                marked.add(top.getUUID());
                action = Action.BIND;
                timer = ticks(s.param("seconds", 5.0));
                playAction("skill_bind");
                top.displayClientMessage(Component.translatable(keyBase() + "countdown", (int) Math.round(s.param("seconds", 5.0)))
                        .withStyle(ChatFormatting.RED), false);
                tipOnce("countdown");
                return true;
            }
        }
    }

    private void tickBind(ServerLevel level) {
        EnemyDef.Skill s = skill("bind", 1.0, 1.2, 18.0, 10.0);
        if (kind == KIND_OBLIVION) {
            // 名の消失：縫い止めは、仲間がそばでしゃがむとほどける
            for (UUID id : marked) {
                ServerPlayer bound = level.getServer().getPlayerList().getPlayer(id);
                if (bound == null || !bound.hasEffect(ModEffects.ROOTED.get())) {
                    continue;
                }
                for (ServerPlayer helper : targets(level)) {
                    if (allyFrees(bound, helper, 2.5)) {
                        bound.removeEffect(ModEffects.ROOTED.get());
                        bound.displayClientMessage(Component.translatable(keyBase() + "freed", helper.getDisplayName())
                                .withStyle(ChatFormatting.AQUA), true);
                        break;
                    }
                }
            }
            if (--timer <= 0) {
                marked.clear();
                recover(6);
            }
            return;
        }
        if (kind == KIND_NULL) {
            ServerPlayer p = marked.isEmpty() ? null : level.getServer().getPlayerList().getPlayer(marked.get(0));
            if (p != null && timer % 10 == 0) {
                level.sendParticles(DUST[kind], p.getX(), p.getY() + 2.4, p.getZ(), 8, 0.2, 0.2, 0.2, 0.0);
            }
            if (--timer > 0) {
                return;
            }
            if (p != null) {
                double r = s.param("radius", 4.0);
                for (ServerPlayer o : targets(level)) {
                    if (o.distanceTo(p) <= r) {
                        strike(level, o, s.power());
                        BuffEater.devourAll(o);
                    }
                }
                level.sendParticles(DUST[kind], p.getX(), p.getY() + 0.5, p.getZ(), 80, r * 0.5, 0.4, r * 0.5, 0.02);
                level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.4F, 0.7F);
            }
            marked.clear();
            startCooldown("bind", cooldown(s));
            recover(8);
            return;
        }
        // 静寂：音のない刃
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        double r = s.param("radius", 9.0) + getBbWidth() / 2.0;
        for (ServerPlayer p : targets(level)) {
            if (p.distanceTo(this) <= r) {
                strike(level, p, s.param("silent_power", 1.8));
            }
        }
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, getX(), getY() + 1.0, getZ(), 12, r * 0.4, 0.2, r * 0.4, 0.0);
        tipOnce("mute");
        startCooldown("bind", cooldown(s));
        recover(10);
    }

    /** 断ちの糸の1 tick（結ばれている間）。 */
    private void tickTie(ServerLevel level) {
        if (tieTicks <= 0 || kind != KIND_SEVER) {
            return;
        }
        EnemyDef.Skill s = skill("bind", 1.0, 1.2, 18.0, 10.0);
        ServerPlayer a = tieA == null ? null : level.getServer().getPlayerList().getPlayer(tieA);
        ServerPlayer b = tieB == null ? null : level.getServer().getPlayerList().getPlayer(tieB);
        Vec3 pa = a == null ? null : a.position().add(0.0, 1.2, 0.0);
        Vec3 pb = b == null ? position().add(0.0, getBbHeight() * 0.6, 0.0) : b.position().add(0.0, 1.2, 0.0);
        if (pa != null && tickCount % 5 == 0) {
            for (int i = 0; i <= 10; i++) {
                Vec3 p = pa.lerp(pb, i / 10.0);
                level.sendParticles(DUST[kind], p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.0);
            }
        }
        if (--tieTicks > 0) {
            return;
        }
        if (a != null) {
            double far = s.param("far", 8.0);
            double d = pa.distanceTo(pb);
            if (d > far) {
                strike(level, a, s.power());
                LostService.inflict(a, ModEffects.LOST_ISOLATION.get(), ticks(s.param("isolation", 10.0)));
                if (b != null) {
                    strike(level, b, s.power());
                    LostService.inflict(b, ModEffects.LOST_ISOLATION.get(), ticks(s.param("isolation", 10.0)));
                }
                announce(keyBase() + "tether_snap", ChatFormatting.RED);
            } else {
                announce(keyBase() + "tether_held", ChatFormatting.AQUA);
            }
        }
        tieA = null;
        tieB = null;
    }

    // ---------------------------------------------------------------- 門のギミック（第2段階から）

    /** 門のギミック（断絶の門・忘却の門・静寂の門・零化の門。自動テストからも）。 */
    public boolean startGate(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill s = skill("gate", 2.2, 8.0, 40.0, 3.0);
        getNavigation().stop();
        clearTelegraph();
        action = Action.GATE;
        rung.clear();
        marks.clear();
        double solo = alone() ? s.param("solo", 1.3) : 1.0;
        playAction("skill_gate");
        cue(level, Cue.AREA);
        switch (kind) {
            case KIND_SEVER -> {
                marks.addAll(chamberMarks("knots"));
                timer = ticks(s.param("seconds", 8.0) * solo);
                for (Vec3 m : marks) {
                    GroundMarker.place(level, m, (float) s.range(), timer, GroundMarker.KIND_SAFE, whiteGround());
                }
                announce(keyBase() + "gate.sever", ChatFormatting.GOLD, gateNeed());
            }
            case KIND_OBLIVION -> {
                marks.addAll(chamberMarks("sigils"));
                answer = marks.isEmpty() ? -1 : random.nextInt(marks.size());
                timer = ticks((s.param("show", 3.0) + s.param("seconds", 5.0)) * solo);
                if (answer >= 0) {
                    String color = Component.translatable(keyBase() + "sigil." + SIGIL_COLORS[answer % SIGIL_COLORS.length])
                            .getString();
                    announce(keyBase() + "gate.oblivion", ChatFormatting.GOLD, color);
                }
            }
            case KIND_SILENCE -> {
                marks.addAll(chamberMarks("bells"));
                timer = ticks(s.param("seconds", 6.0) * solo);
                beginStance(level, timer, getEnemyMaxHp() * s.param("break", 0.05));
                announce(keyBase() + "gate.silence", ChatFormatting.GOLD, gateNeed());
            }
            default -> {
                marks.addAll(chamberMarks("pedestals"));
                timer = ticks(s.param("seconds", 8.0) * solo);
                for (int i = 0; i < marks.size(); i++) {
                    GroundMarker.place(level, marks.get(i), (float) s.range(), timer, i == 0 ? GroundMarker.KIND_DANGER : GroundMarker.KIND_SHARE,
                            whiteGround());
                }
                announce(keyBase() + "gate.null", ChatFormatting.GOLD);
            }
        }
        setStatus("gate_" + gateId(), (timer + 19) / 20);
        tipOnce("gate_" + gateId());
        startCooldown("gate", cooldown(s));
        return true;
    }

    private void tickGate(ServerLevel level) {
        getNavigation().stop();
        EnemyDef.Skill s = skill("gate", 2.2, 8.0, 40.0, 3.0);
        if (tickCount % 10 == 0) {
            setStatus("gate_" + gateId(), (timer + 19) / 20);
            // 印のまわりに光（忘却の門は、はじめの決まった秒だけ、答えの印が光る）
            for (int i = 0; i < marks.size(); i++) {
                Vec3 m = marks.get(i);
                boolean show = kind != KIND_OBLIVION || (i == answer && timer > ticks(s.param("seconds", 5.0)));
                if (show) {
                    ParticleOptions p = kind == KIND_OBLIVION ? ParticleTypes.END_ROD : DUST[kind];
                    level.sendParticles(p, m.x, m.y + 1.0, m.z, kind == KIND_OBLIVION ? 30 : 8, 0.4, 1.2, 0.4, 0.02);
                }
            }
        }
        if (kind == KIND_SILENCE) {
            int stance = tickStance();
            int need = gateNeed();
            if (stance == STANCE_BROKEN || rung.size() >= need) {
                endStance();
                announce(keyBase() + "gate_stopped", ChatFormatting.AQUA);
                startCooldown("gate", cooldown(s));
                stagger(level, ticks(s.param("stagger", 4.0)));
                return;
            }
            if (stance == STANCE_HOLD) {
                return;
            }
            failGate(level, s);
            return;
        }
        if (--timer > 0) {
            return;
        }
        List<ServerPlayer> players = targets(level);
        switch (kind) {
            case KIND_SEVER -> {
                int stood = 0;
                for (Vec3 m : marks) {
                    for (ServerPlayer p : players) {
                        if (Math.hypot(p.getX() - m.x, p.getZ() - m.z) <= s.range()) {
                            stood++;
                            break;
                        }
                    }
                }
                if (stood >= gateNeed()) {
                    announce(keyBase() + "gate_stopped", ChatFormatting.AQUA);
                    stagger(level, ticks(s.param("stagger", 4.0)));
                } else {
                    failGate(level, s);
                }
            }
            case KIND_OBLIVION -> {
                Vec3 right = answer >= 0 && answer < marks.size() ? marks.get(answer) : null;
                for (ServerPlayer p : players) {
                    boolean safe = right != null && Math.hypot(p.getX() - right.x, p.getZ() - right.z) <= s.range();
                    if (!safe) {
                        strike(level, p, s.power());
                        LostService.inflictOblivion(p, p.getRandom().nextInt(LostService.SKILL_SLOTS), ticks(s.param("oblivion", 8.0)));
                    }
                }
                if (right != null) {
                    level.sendParticles(ParticleTypes.END_ROD, right.x, right.y + 0.5, right.z, 40, 1.0, 0.6, 1.0, 0.04);
                }
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.4F, 0.6F);
                recover(10);
                answer = -1;
            }
            default -> {
                int power = 0;
                int guard = 0;
                for (ServerPlayer p : players) {
                    if (marks.size() >= 2 && Math.hypot(p.getX() - marks.get(0).x, p.getZ() - marks.get(0).z) <= s.range()) {
                        power++;
                    } else if (marks.size() >= 2 && Math.hypot(p.getX() - marks.get(1).x, p.getZ() - marks.get(1).z) <= s.range()) {
                        guard++;
                    }
                }
                if (power == 0 && guard == 0) {
                    for (ServerPlayer p : players) {
                        BuffEater.devourAll(p);
                    }
                    failGate(level, s);
                    return;
                }
                answer = power >= guard ? 0 : 1;
                choiceTicks = ticks(s.param("choice_seconds", 10.0));
                announce(answer == 0 ? keyBase() + "choice_power" : keyBase() + "choice_guard", ChatFormatting.GOLD,
                        (int) Math.round(s.param("choice_seconds", 10.0)));
                recover(10);
            }
        }
        marks.clear();
    }

    /** 門のギミックをしくじった：門の間の人みなに、いちばん強い一撃（固有のギミックをしくじったときの一撃）。 */
    private void failGate(ServerLevel level, EnemyDef.Skill s) {
        endStance();
        double power = s.power() * (alone() ? s.param("solo_power", 0.75) : 1.0);
        for (ServerPlayer p : targets(level)) {
            strike(level, p, power);
            switch (kind) {
                case KIND_SEVER -> LostService.inflict(p, ModEffects.LOST_SEVER.get(), ticks(s.param("lost", 10.0)));
                case KIND_SILENCE -> LostService.inflict(p, ModEffects.LOST_SILENCE.get(), ticks(s.param("lost", 10.0)), 1);
                default -> {
                }
            }
        }
        Vec3 c = chamberCenter();
        level.sendParticles(DUST[kind], c.x, c.y + 1.0, c.z, 200, chamberRadius() * 0.5, 1.0, chamberRadius() * 0.5, 0.03);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.2F, 1.2F);
        announce(keyBase() + "gate_failed." + gateId(), ChatFormatting.RED);
        marks.clear();
        recover(16);
    }

    /** 鳴らない鐘を鳴らした（{@code CoreService.ringBell} から）。祈りの最中で、聞こえたら true。 */
    public boolean onBellRung(ServerPlayer player, int index) {
        if (kind != KIND_SILENCE || action != Action.GATE || fallen()) {
            return false;
        }
        if (rung.add(index)) {
            announce(keyBase() + "bell_rung", ChatFormatting.AQUA, player.getDisplayName(), rung.size(), gateNeed());
        }
        return true;
    }

    /** 鳴らした鐘の数（自動テスト）。 */
    public int bellsRung() {
        return rung.size();
    }

    /** 今の技（自動テスト）。 */
    public String actionName() {
        return action.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** 忘却の門の答えの印・零化の門の決まった台（自動テスト）。 */
    public int answer() {
        return answer;
    }

    /** 零化の門の決めごとが続いているか（自動テスト）。 */
    public boolean choiceActive() {
        return choiceTicks > 0;
    }

    /** 自動テスト：技の残りを縮める。 */
    public void testTimer(int ticks) {
        timer = Math.max(1, ticks);
    }

    /** 自動テスト：断ちの糸の残りを縮める。 */
    public void testTie(int ticks) {
        if (tieTicks > 0) {
            tieTicks = Math.max(1, ticks);
        }
    }

    public boolean tied() {
        return tieTicks > 0;
    }

    @Override
    public List<String> skillNames() {
        return SKILLS;
    }

    @Override
    public boolean forceSkill(String name) {
        if (!(level() instanceof ServerLevel level) || fallen() || !fighting()) {
            return false;
        }
        List<ServerPlayer> players = targets(level);
        if (players.isEmpty()) {
            return false;
        }
        ServerPlayer top = players.get(0);
        clearAction();
        clearTelegraph();
        return switch (name) {
            case "strike" -> startStrike(level, top);
            case "slash" -> startSlash(level, top);
            case "wave" -> startWave(level);
            case "volley" -> startVolley(level, players);
            case "special" -> startSpecial(level, players, top);
            case "bind" -> startBind(level, players, top);
            case "gate" -> startGate(level, players);
            default -> false;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BEACON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BEACON_DEACTIVATE;
    }
}
