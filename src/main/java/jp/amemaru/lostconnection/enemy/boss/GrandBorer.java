package jp.amemaru.lostconnection.enemy.boss;

import jp.amemaru.lostconnection.combat.AfflictionService;
import jp.amemaru.lostconnection.combat.StatusService;
import jp.amemaru.lostconnection.core.registry.ModBlocks;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.entity.GroundMarker;
import jp.amemaru.lostconnection.network.s2c.StatusFxS2C;
import jp.amemaru.lostconnection.tower.BossRoom;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.SoloTest;
import jp.amemaru.lostconnection.tower.mine.CartTarget;
import jp.amemaru.lostconnection.tower.mine.HeatService;
import jp.amemaru.lostconnection.tower.mine.TrackService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 11階「灼熱の坑道」のボス、掘削機兵グランドボーラー（Phase 0-A 9章の11階「掘削機兵グランドボーラー。線路を切り替えてトロッコを
 * ぶつけると装甲が剥がれる。溶岩が満ちてくるフェーズ」）【補完】。古代の採掘局の、巨大な掘削機の兵。煤けた鉄の胴を黒曜石の
 * 装甲板（前・後ろ・左・右）で囲い、右腕は大きな掘削の刃、左腕は鉄の爪。背に炉と煙突、胸の奥で青い回路の炉心が光る。
 *
 * <p>11月30日の基準（{@code docs/boss_standard.md}）で作った。技の役割：</p>
 * <ul>
 *   <li>通常攻撃 {@code drill}（掘削の刃。前の扇。受け流せる）・強攻撃 {@code bore}（大掘進。長い帯）・範囲攻撃 {@code stomp}
 *       （地鳴り。まわりの円。熱がたまる）・全員を狙う技 {@code rockfall}（落盤。みんなの足もとに鉱石のかたまり）</li>
 *   <li>特殊攻撃 {@code charge}（掘進突撃。帯の上を突き進み、土手や壁にぶつかると刃が岩にかんで、しばらく止まる）</li>
 *   <li>ギミック {@code plates}：装甲板が残っている間は硬い（1枚ごとに {@code plates.plate_taken} 減る）。大空洞のまわりの線路の
 *       分かれ道を切り替え、荷車を支線へ送ってボスにぶつけると、1枚はがれる（{@link CartTarget}）。4枚はがれると炉心がむき出しに
 *       なり、よろめいて（{@code stagger_seconds}）、{@code exposed_seconds} 秒は多く受ける（攻めどき）。そのあと {@code regrow}
 *       枚が張り直される</li>
 *   <li>しくじると一番強い一撃 {@code meltdown}（炉の暴走）：装甲板が {@code limit} 秒はがれないと、炉が暴走する（崩せる構え。
 *       よろめきか大きく削るか、荷車をぶつければ止まる）。止められないと、冷たい風穴（輪の四隅）の外の人が大きく受け、熱が
 *       {@code heat} たまる</li>
 *   <li>行動を縛る攻撃 {@code grab}（鉄の爪）：ひとりの足もとに印。捕まると動けず、熱がたまる。仲間がそばでしゃがむ・ヒーラーの
 *       清め・時間でほどける</li>
 *   <li>判断を求める攻撃 {@code furnace}（炉を開く）：背中の炉が開き、うしろから受けるダメージが増える。ただし、うしろの近くにいると
 *       熱がどんどんたまる（攻めるか、離れるか）</li>
 *   <li>条件で出る技 {@code exhaust}（排熱）：うしろに居続ける人がいると、うしろへ熱い蒸気を吹く</li>
 *   <li>段階の変わり目の技 {@code flood}（溶岩が満ちる）：第2段階から、大空洞の低い床に溶岩が満ちてくる（島・土手・風穴の上は
 *       乾いている）。床の上にいると受けて熱がたまる。しばらくで引き、また満ちる（第3段階は速い）</li>
 *   <li>プレイヤーの行動で変わる技 {@code jam}（岩投げ）：第2段階から、装甲をはがした荷車の来た分かれ道の台へ岩を投げ、しばらく
 *       動かなくする（ほかの分かれ道を使う）</li>
 *   <li>第3段階（全力掘進）：荷車が2倍の数で走る。装甲は張り直され、溶岩が満ちる間が短くなる</li>
 * </ul>
 */
public class GrandBorer extends AmemaruBoss implements CartTarget {
    public static final List<String> SKILLS = List.of("drill", "bore", "stomp", "rockfall", "charge", "grab", "furnace", "exhaust",
            "meltdown", "flood", "jam");
    /** 管理者・CI の写真用：荷車がぶつかったことにする（impact：1枚。expose：残りすべて）。 */
    public static final List<String> CHECKS = List.of("impact", "expose");
    /** 装甲板の名前（見た目のボーンの名前 {@code plate_<名前>} と、受けた方向の決まり）。 */
    public static final List<String> PLATES = List.of("front", "right", "back", "left");
    private static final EntityDataAccessor<Byte> DATA_PLATES = SynchedEntityData.defineId(GrandBorer.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_FLAGS = SynchedEntityData.defineId(GrandBorer.class, EntityDataSerializers.BYTE);
    private static final int FLAG_EXPOSED = 1;
    private static final int FLAG_FURNACE = 2;
    private static final int FLAG_MELTDOWN = 4;
    private static final DustParticleOptions EMBER = new DustParticleOptions(new Vector3f(1.0F, 0.45F, 0.12F), 1.6F);
    private static final DustParticleOptions CIRCUIT = new DustParticleOptions(new Vector3f(0.35F, 0.7F, 1.0F), 1.4F);
    /** 場所の組の名前（階の定義の boss_marks）。 */
    private static final String VENTS = "vents";
    private static final String ISLANDS = "islands";
    private static final String LEVERS = "levers";
    private static final String IMPACTS = "impacts";
    private static final String ARENA_FLOOR = "arena_floor";

    private enum Action { NONE, DRILL, BORE, STOMP, ROCKFALL, CHARGE, CHARGING, GRAB, FURNACE, EXHAUST, MELTDOWN, JAM, STAGGER, RECOVER }

    private Action action = Action.NONE;
    private int timer;
    private float lockedYaw;
    @Nullable
    private Vec3 lineDir;
    private final List<Vec3> rockSpots = new ArrayList<>();
    @Nullable
    private Vec3 grabAt;
    @Nullable
    private Vec3 chargeStart;
    private double chargeTraveled;
    private final Set<UUID> chargeHit = new HashSet<>();
    /** 鉄の爪に捕まっている人（→ 残りの tick）。 */
    private final Map<ServerPlayer, Integer> held = new LinkedHashMap<>();
    /** 装甲板がはがれずに過ぎた tick（炉の暴走の数え）。 */
    private int unstripped;
    /** 炉心がむき出しの残り（tick）。 */
    private int exposed;
    /** 炉が開いている残り（tick）。 */
    private int furnaceOpen;
    /** うしろに居続けている人（→ tick）。 */
    private final Map<UUID, Integer> behind = new HashMap<>();
    /** 溶岩：次に満ちるまで（tick）・満ちている残り（tick）。 */
    private int floodClock;
    private int flooding;
    private int floodRise;
    /** 溶岩の床（満ちる順に。まん中から遠い所から）。 */
    private final List<TempBlocks> floodBands = new ArrayList<>();
    private List<List<BlockPos>> floodPlan = List.of();
    /** 岩を投げる分かれ道（装甲をはがした荷車の来た所）。 */
    @Nullable
    private String jamJunction;
    @Nullable
    private String lastImpact;
    /** 岩を投げている分かれ道（投げる前）。 */
    @Nullable
    private String jamTarget;
    private final Set<String> tips = new HashSet<>();
    /** 自動テスト：荷車がぶつかった回数。 */
    private int impacts;

    public GrandBorer(EntityType<? extends GrandBorer> type, Level level) {
        super(type, level, BossEvent.BossBarColor.RED);
        setPathfindingMalus(BlockPathTypes.LAVA, 0.0F);
        setPathfindingMalus(BlockPathTypes.DANGER_FIRE, 0.0F);
        setPathfindingMalus(BlockPathTypes.DAMAGE_FIRE, 0.0F);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_PLATES, (byte) 0x0F);
        entityData.define(DATA_FLAGS, (byte) 0);
    }

    @Override
    public String assetName() {
        return "grand_borer";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_drill", "skill_bore", "skill_stomp", "skill_rockfall", "skill_charge", "skill_grab", "skill_furnace",
                "skill_exhaust", "skill_meltdown", "skill_jam", "skill_stagger", "skill_flood"};
    }

    @Override
    protected boolean acting() {
        return action != Action.NONE;
    }

    /** 全員を狙う技は、よろめいている間・炉の暴走の間は出さない。 */
    @Override
    protected boolean partyAttackAllowed() {
        return action != Action.STAGGER && action != Action.MELTDOWN && flooding <= 0;
    }

    /** 全員を狙う技が当たると、熱がたまる。 */
    @Override
    protected void onPartyHit(ServerPlayer player, String skill) {
        HeatService.addHeat(player, 8.0);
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

    @Override
    public boolean fireImmune() {
        return true;
    }

    // ---------------------------------------------------------------- 見た目

    @Override
    public Map<String, Boolean> boneToggles() {
        int plates = entityData.get(DATA_PLATES);
        int flags = entityData.get(DATA_FLAGS);
        Map<String, Boolean> map = new HashMap<>();
        for (int i = 0; i < PLATES.size(); i++) {
            map.put("plate_" + PLATES.get(i), (plates & (1 << i)) != 0);
        }
        map.put("core_glow", (flags & FLAG_EXPOSED) != 0);
        map.put("furnace_open", (flags & (FLAG_FURNACE | FLAG_MELTDOWN)) != 0);
        return map;
    }

    private void setFlag(int flag, boolean on) {
        int flags = entityData.get(DATA_FLAGS);
        int next = on ? flags | flag : flags & ~flag;
        if (next != flags) {
            entityData.set(DATA_FLAGS, (byte) next);
        }
    }

    /** 残っている装甲板の数。 */
    public int plates() {
        return Integer.bitCount(entityData.get(DATA_PLATES) & 0x0F);
    }

    /** 炉心がむき出しか。 */
    public boolean exposed() {
        return exposed > 0;
    }

    /** 炉が開いているか。 */
    public boolean furnaceOpen() {
        return furnaceOpen > 0;
    }

    /** 溶岩が満ちているか（満ちかけを含む）。 */
    public boolean flooding() {
        return flooding > 0 || floodRise > 0;
    }

    /** 炉の暴走の構えの間か。 */
    public boolean meltingDown() {
        return action == Action.MELTDOWN;
    }

    /** 鉄の爪に捕まっている人の数。 */
    public int heldCount() {
        return held.size();
    }

    /** 荷車がぶつかった回数（自動テスト）。 */
    public int impacts() {
        return impacts;
    }

    // ---------------------------------------------------------------- 数値

    private EnemyDef.Skill skill(String name, double power, double windup, double cooldown, double range) {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(power, windup, cooldown, range, Map.of()) : def.skill(name, power, windup, cooldown, range);
    }

    private EnemyDef.Skill drillSkill() {
        return skill("drill", 1.2, 1.0, 3.5, 6.5);
    }

    private EnemyDef.Skill boreSkill() {
        return skill("bore", 1.7, 1.6, 11.0, 18.0);
    }

    private EnemyDef.Skill stompSkill() {
        return skill("stomp", 1.3, 1.4, 13.0, 7.5);
    }

    private EnemyDef.Skill rockfallSkill() {
        return skill("rockfall", 1.1, 2.0, 18.0, 40.0);
    }

    private EnemyDef.Skill chargeSkill() {
        return skill("charge", 1.8, 1.8, 20.0, 26.0);
    }

    private EnemyDef.Skill grabSkill() {
        return skill("grab", 0.4, 1.2, 24.0, 10.0);
    }

    private EnemyDef.Skill furnaceSkill() {
        return skill("furnace", 0.0, 1.0, 34.0, 9.0);
    }

    private EnemyDef.Skill exhaustSkill() {
        return skill("exhaust", 1.3, 1.2, 14.0, 7.0);
    }

    private EnemyDef.Skill platesSkill() {
        return skill("plates", 0.0, 0.0, 0.0, 0.0);
    }

    private EnemyDef.Skill meltdownSkill() {
        return skill("meltdown", 2.6, 5.0, 0.0, 0.0);
    }

    private EnemyDef.Skill floodSkill() {
        return skill("flood", 0.3, 3.0, 50.0, 0.0);
    }

    private EnemyDef.Skill jamSkill() {
        return skill("jam", 0.0, 1.5, 0.0, 40.0);
    }

    private int ticks(double seconds) {
        return (int) Math.round(seconds * 20.0);
    }

    private int cooldown(EnemyDef.Skill skill) {
        double scale = phase() >= 3 ? 0.8 : phase() == 2 ? 0.9 : 1.0;
        return (int) Math.round(skill.cooldownTicks() * scale * pace());
    }

    // ---------------------------------------------------------------- 場所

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
                if (player.distanceTo(this) < 40 && !player.isCreative() && !player.isSpectator()) {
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

    private boolean alone() {
        BossRoom room = room();
        return SoloTest.on() || room == null || SoloTest.aloneInFight(room.participants());
    }

    private void tipOnce(String key) {
        if (tips.add(key)) {
            tip("boss.amemaru.grand_borer.tip." + key);
        }
    }

    @Nullable
    private FloorDef floorDef() {
        BossRoom room = room();
        return room == null ? null : room.floor();
    }

    // ---------------------------------------------------------------- 戦いの始まり・終わり

    @Override
    public void onFightStarted(ServerLevel level, List<ServerPlayer> participants) {
        resetPlates(PLATES.size());
        unstripped = 0;
        exposed = 0;
        furnaceOpen = 0;
        floodClock = 0;
        tips.clear();
        startCooldown("rockfall", ticks(rockfallSkill().param("first", 14.0)));
        startCooldown("grab", ticks(grabSkill().param("first", 20.0)));
        startCooldown("furnace", ticks(furnaceSkill().param("first", 26.0)));
        startCooldown("charge", ticks(chargeSkill().param("first", 10.0)));
        line("boss.amemaru.grand_borer.line.start");
        tipOnce("plates");
        tellFight();
    }

    /** 線路と熱に、ボス戦の間であることを知らせる（数秒ごと）。 */
    private void tellFight() {
        FloorDef def = floorDef();
        if (def == null) {
            return;
        }
        long now = level().getGameTime();
        double pace = phase() >= 3 ? platesSkill().param("final_pace", 0.5) : 1.0;
        TrackService.bossFight(def.number(), now + 100, pace);
        HeatService.arenaActive(def.number(), now + 100);
    }

    @Override
    protected void onPhaseChanged(ServerLevel level, int from, int to) {
        if (to <= from) {
            return;
        }
        clearTelegraph();
        endStance();
        resetPlates(PLATES.size());
        exposed = 0;
        setFlag(FLAG_EXPOSED, false);
        if (to == 2) {
            line("boss.amemaru.grand_borer.line.phase2");
            tipOnce("flood");
        } else {
            line("boss.amemaru.grand_borer.line.phase3");
            tipOnce("final");
        }
        // 段階の変わり目：溶岩が満ちる
        startFlood(level);
        action = Action.RECOVER;
        timer = 30;
        tellFight();
    }

    @Override
    public void resetFight() {
        super.resetFight();
        clearTelegraph();
        action = Action.NONE;
        lineDir = null;
        rockSpots.clear();
        grabAt = null;
        releaseAll();
        endFlood();
        resetPlates(PLATES.size());
        unstripped = 0;
        exposed = 0;
        furnaceOpen = 0;
        behind.clear();
        jamJunction = null;
        lastImpact = null;
        setFlag(FLAG_EXPOSED | FLAG_FURNACE | FLAG_MELTDOWN, false);
        setStatus("", 0);
        if (level() instanceof ServerLevel level) {
            FloorDef def = floorDef();
            if (def != null) {
                TrackService.bossEnded(level.getServer(), def.number());
            }
        }
    }

    @Override
    public void onVictory(ServerLevel level, List<ServerPlayer> winners, boolean first) {
        releaseAll();
        endFlood();
        FloorDef def = floorDef();
        if (def != null) {
            TrackService.bossEnded(level.getServer(), def.number());
        }
        line("boss.amemaru.grand_borer.line.defeat");
    }

    /** 受けるダメージの倍率：装甲板（1枚ごとに減る）・むき出しの炉心・開いた炉（うしろから）。 */
    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        EnemyDef.Skill plates = platesSkill();
        double m = Math.max(0.1, 1.0 - plates.param("plate_taken", 0.15) * plates());
        if (exposed > 0) {
            m *= plates.param("exposed_taken", 1.6);
        }
        if (furnaceOpen > 0 && attacker != null && !inFront(attacker.position(), 180.0 - furnaceSkill().param("angle", 120.0) / 2.0)) {
            m *= furnaceSkill().param("behind_taken", 1.6);
        }
        return m;
    }

    // ---------------------------------------------------------------- 装甲板と荷車

    private void resetPlates(int count) {
        int bits = 0;
        for (int i = 0; i < Math.min(count, PLATES.size()); i++) {
            bits |= 1 << i;
        }
        entityData.set(DATA_PLATES, (byte) bits);
    }

    /** 荷車が {@code at} にぶつかった：まわり {@code radius} にいれば、装甲板が1枚はがれる。 */
    @Override
    public boolean onCartImpact(ServerLevel level, Vec3 at, double radius) {
        BossRoom room = room();
        if (!isAlive() || room == null || !room.fighting()) {
            return false;
        }
        AABB box = getBoundingBox();
        double dx = Math.max(Math.max(box.minX - at.x, 0.0), at.x - box.maxX);
        double dz = Math.max(Math.max(box.minZ - at.z, 0.0), at.z - box.maxZ);
        if (dx * dx + dz * dz > radius * radius) {
            return false;
        }
        return stripPlate(level, at);
    }

    /** 荷車がぶつかった（ぶつかる所の判定のあと。自動テストは直に呼ぶ）：{@code at} の方の装甲板が1枚はがれる。 */
    public boolean stripPlate(ServerLevel level, Vec3 at) {
        impacts++;
        lastImpact = nearestImpact(at);
        // 当たった向きの板（なければ残っている板のどれか）
        int bits = entityData.get(DATA_PLATES);
        int side = sideToward(at);
        if ((bits & (1 << side)) == 0) {
            for (int i = 0; i < PLATES.size(); i++) {
                if ((bits & (1 << i)) != 0) {
                    side = i;
                    break;
                }
            }
        }
        double damage = getEnemyMaxHp() * platesSkill().param("impact_damage", 0.015);
        applyCustomDamage(damage);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OBSIDIAN.defaultBlockState()), getX(), getY() + getBbHeight() * 0.5,
                getZ(), 60, getBbWidth() * 0.4, getBbHeight() * 0.3, getBbWidth() * 0.4, 0.25);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_DESTROY, SoundSource.HOSTILE, 2.0F, 0.6F);
        boolean stripped = (bits & (1 << side)) != 0;
        if (stripped) {
            bits &= ~(1 << side);
            entityData.set(DATA_PLATES, (byte) bits);
            unstripped = 0;
            announce("boss.amemaru.grand_borer.plate_off", ChatFormatting.GOLD, Integer.bitCount(bits & 0x0F));
            tipOnce("stripped");
            if (phase() >= 2 && lastImpact != null) {
                jamJunction = lastImpact;
            }
        }
        if (action == Action.MELTDOWN) {
            // 炉の暴走の構えの間に、荷車がぶつかった：止まる（はがす板が残っていなくても）
            endStance();
            stopMeltdown(level, true);
        }
        if (stripped && (bits & 0x0F) == 0) {
            expose(level);
        }
        return true;
    }

    /** {@code at} の方を向いている板（0：前・1：右・2：後ろ・3：左）。 */
    private int sideToward(Vec3 at) {
        double dx = at.x - getX();
        double dz = at.z - getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        float rel = Mth.wrapDegrees(yaw - getYRot());
        if (Math.abs(rel) <= 45.0F) {
            return 0;
        }
        if (Math.abs(rel) >= 135.0F) {
            return 2;
        }
        return rel > 0 ? 3 : 1;
    }

    /** 一番近い「ぶつかる所」の分かれ道の名前（{@code ring_n} など）。 */
    @Nullable
    private String nearestImpact(Vec3 at) {
        FloorDef def = floorDef();
        if (def == null || def.features().tracks() == null) {
            return null;
        }
        String best = null;
        double bestDistance = Double.MAX_VALUE;
        for (FloorFeatures.TrackLine line : def.features().tracks().lines()) {
            if (!line.boss()) {
                continue;
            }
            for (FloorFeatures.TrackSegment seg : line.segments()) {
                FloorFeatures.TrackEnd end = line.end(seg.next());
                if (end == null || !end.impact()) {
                    continue;
                }
                double d = Vec3.atBottomCenterOf(def.world(end.pos())).distanceToSqr(at);
                if (d < bestDistance) {
                    bestDistance = d;
                    // 支線の入り口の分かれ道（その支線へ切り替える分かれ道）
                    for (FloorFeatures.TrackJunction j : line.junctions()) {
                        if (j.switched().equals(seg.id())) {
                            best = j.id();
                        }
                    }
                }
            }
        }
        return best;
    }

    /** 4枚はがれた：炉心がむき出しになり、よろめく。 */
    private void expose(ServerLevel level) {
        EnemyDef.Skill plates = platesSkill();
        exposed = ticks(plates.param("exposed_seconds", 14.0));
        setFlag(FLAG_EXPOSED, true);
        clearTelegraph();
        endStance();
        if (action == Action.CHARGING || action == Action.GRAB || action == Action.MELTDOWN) {
            releaseAll();
        }
        action = Action.STAGGER;
        timer = ticks(plates.param("stagger_seconds", 3.5));
        setBusy(timer + 4);
        getNavigation().stop();
        playAction("skill_stagger");
        line("boss.amemaru.grand_borer.line.exposed");
        level.sendParticles(CIRCUIT, getX(), getY() + getBbHeight() * 0.55, getZ(), 40, getBbWidth() * 0.3, getBbHeight() * 0.2,
                getBbWidth() * 0.3, 0.0);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 2.0F, 0.5F);
        tipOnce("exposed");
    }

    /** 管理者・自動テスト：荷車がぶつかったことにする（ボスの正面に）。 */
    public boolean testImpact() {
        return level() instanceof ServerLevel level && stripPlate(level, position().add(Vec3.directionFromRotation(0.0F, getYRot()).scale(4.0)));
    }

    // ---------------------------------------------------------------- 毎 tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive()) {
                int flags = entityData.get(DATA_FLAGS);
                if (random.nextInt(3) == 0) {
                    level().addParticle(ParticleTypes.LARGE_SMOKE, getX() - Math.sin(Math.toRadians(-getYRot())) * -getBbWidth() * 0.35,
                            getY() + getBbHeight() * 1.02, getZ() - Math.cos(Math.toRadians(-getYRot())) * -getBbWidth() * 0.35, 0.0, 0.06, 0.0);
                }
                if ((flags & FLAG_EXPOSED) != 0 && random.nextInt(2) == 0) {
                    level().addParticle(ParticleTypes.ELECTRIC_SPARK, getRandomX(0.4), getY() + getBbHeight() * 0.55, getRandomZ(0.4), 0.0,
                            0.05, 0.0);
                }
                if ((flags & (FLAG_FURNACE | FLAG_MELTDOWN)) != 0) {
                    level().addParticle(ParticleTypes.FLAME, getRandomX(0.5), getY() + getBbHeight() * 0.6, getRandomZ(0.5), 0.0, 0.05, 0.0);
                }
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || !isAlive() || isRemoved()) {
            return;
        }
        if (tickCount % 6 == 0) {
            level.sendParticles(EMBER, getX(), getY() + getBbHeight() * 0.7, getZ(), 2, getBbWidth() * 0.3, 0.5, getBbWidth() * 0.3, 0.0);
        }
        BossRoom room = room();
        if (room == null || !room.fighting()) {
            if (action != Action.NONE) {
                action = Action.NONE;
                clearTelegraph();
            }
            if (!floodBands.isEmpty()) {
                endFlood();
            }
            return;
        }
        if (tickCount % 40 == 0) {
            tellFight();
        }
        tickHeld(level, targets(level));
        tickFlood(level);
        tickBehind(level);
        if (exposed > 0 && --exposed == 0) {
            regrow(level);
        }
        if (tickCount % 10 == 0 && action != Action.MELTDOWN && !(action == Action.STAGGER && status().equals("open_meltdown"))) {
            if (exposed > 0) {
                setStatus("open_core", (exposed + 19) / 20);
            } else if (furnaceOpen > 0) {
                setStatus("furnace", (furnaceOpen + 19) / 20);
            } else {
                setStatus("plates_" + plates(), 0);
            }
        }
        if (furnaceOpen > 0) {
            tickFurnace(level);
        }
        // 装甲板がはがれずに過ぎる（炉の暴走の数え）
        if (plates() > 0 && exposed <= 0 && action != Action.MELTDOWN) {
            unstripped++;
        }
        switch (action) {
            case NONE -> choose(level);
            case DRILL -> tickDrill(level);
            case BORE -> tickBore(level);
            case STOMP -> tickStomp(level);
            case ROCKFALL -> tickRockfall(level);
            case CHARGE -> tickChargeWindup(level);
            case CHARGING -> tickCharging(level);
            case GRAB -> tickGrab(level);
            case FURNACE -> tickFurnaceWindup(level);
            case EXHAUST -> tickExhaust(level);
            case MELTDOWN -> tickMeltdown(level);
            case JAM -> tickJam(level);
            case STAGGER, RECOVER -> {
                getNavigation().stop();
                if (--timer <= 0) {
                    action = Action.NONE;
                }
            }
        }
    }

    /** むき出しの時が終わった：装甲板が張り直される。 */
    private void regrow(ServerLevel level) {
        setFlag(FLAG_EXPOSED, false);
        int count = (int) Math.round(platesSkill().param(phase() >= 3 ? "regrow_final" : "regrow", 2.0));
        resetPlates(count);
        unstripped = 0;
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ARMOR_EQUIP_NETHERITE, SoundSource.HOSTILE, 2.0F, 0.5F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OBSIDIAN.defaultBlockState()), getX(), getY() + getBbHeight() * 0.5,
                getZ(), 30, getBbWidth() * 0.4, getBbHeight() * 0.3, getBbWidth() * 0.4, 0.05);
        announce("boss.amemaru.grand_borer.plates_back", ChatFormatting.GRAY, count);
    }

    private void announce(String key, ChatFormatting color, Object... args) {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        for (ServerPlayer player : targets(level)) {
            player.displayClientMessage(Component.translatable(key, args).withStyle(color), true);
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
        // 装甲板が長くはがれない：炉の暴走（しくじったときの一撃）
        if (plates() > 0 && exposed <= 0 && unstripped >= ticks(meltdownSkill().param("limit", 75.0))) {
            startMeltdown(level);
            return;
        }
        // 第2段階から：装甲をはがした荷車の分かれ道へ岩を投げる
        if (phase() >= 2 && jamJunction != null && ready("jam")) {
            startJam(level);
            return;
        }
        // うしろに居続ける人：排熱
        ServerPlayer lingering = lingeringBehind();
        if (lingering != null && ready("exhaust")) {
            startExhaust(level);
            return;
        }
        ServerPlayer top = topThreat();
        if (top == null || !players.contains(top)) {
            top = players.get(random.nextInt(players.size()));
        }
        double distance = top.distanceTo(this) - getBbWidth() / 2.0;
        List<Action> options = new ArrayList<>();
        if (ready("drill") && distance <= drillSkill().range()) {
            options.add(Action.DRILL);
            options.add(Action.DRILL);
        }
        if (ready("stomp") && nearCount(players, stompSkill().range()) >= 1) {
            options.add(Action.STOMP);
        }
        if (ready("bore") && distance <= boreSkill().range()) {
            options.add(Action.BORE);
        }
        if (ready("rockfall")) {
            options.add(Action.ROCKFALL);
        }
        if (ready("charge") && distance >= chargeSkill().param("min_range", 8.0) && distance <= chargeSkill().range()) {
            options.add(Action.CHARGE);
        }
        if (ready("grab") && held.isEmpty()) {
            options.add(Action.GRAB);
        }
        if (ready("furnace") && furnaceOpen <= 0) {
            options.add(Action.FURNACE);
        }
        if (options.isEmpty()) {
            if (distance > drillSkill().range() - 1.0) {
                getNavigation().moveTo(top, phase() >= 3 ? 1.2 : 1.0);
            }
            return;
        }
        getNavigation().stop();
        switch (options.get(random.nextInt(options.size()))) {
            case DRILL -> startDrill(level, top);
            case STOMP -> startStomp(level);
            case BORE -> startBore(level, top);
            case ROCKFALL -> startRockfall(level, players);
            case CHARGE -> startCharge(level, top);
            case GRAB -> startGrab(level, players);
            case FURNACE -> startFurnace(level);
            default -> {
            }
        }
    }

    private int nearCount(List<ServerPlayer> players, double range) {
        int n = 0;
        for (ServerPlayer p : players) {
            if (p.distanceTo(this) - getBbWidth() / 2.0 <= range) {
                n++;
            }
        }
        return n;
    }

    // ---- 掘削の刃（前の扇）

    private void startDrill(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill drill = drillSkill();
        action = Action.DRILL;
        faceTowards(target.position());
        lockedYaw = getYRot();
        timer = Math.max(1, drill.windupTicks());
        setBusy(timer + 8);
        playAction("skill_drill");
        setTelegraph(TELEGRAPH_CONE, timer, lockedYaw, (float) (drill.range() + getBbWidth() / 2.0), (float) drill.param("angle", 90.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PISTON_EXTEND, SoundSource.HOSTILE, 1.6F, 0.5F);
    }

    private void tickDrill(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0) {
            return;
        }
        impactFx("drill");
        clearTelegraph();
        EnemyDef.Skill drill = drillSkill();
        double half = drill.param("angle", 90.0) / 2.0;
        for (ServerPlayer player : targets(level)) {
            if (player.distanceTo(this) - getBbWidth() / 2.0 <= drill.range() + 0.6 && inFront(player.position(), half)
                    && Math.abs(player.getY() - getY()) < 4.0) {
                EnemyCombat.strike(this, player, drill.power(), null);
            }
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GRINDSTONE_USE, SoundSource.HOSTILE, 2.0F, 0.6F);
        startCooldown("drill", cooldown(drill));
        action = Action.RECOVER;
        timer = 8;
    }

    // ---- 大掘進（長い帯）

    private void startBore(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill bore = boreSkill();
        action = Action.BORE;
        faceTowards(target.position());
        lockedYaw = getYRot();
        lineDir = Vec3.directionFromRotation(0.0F, lockedYaw);
        timer = Math.max(1, bore.windupTicks());
        setBusy(timer + 10);
        playAction("skill_bore");
        setTelegraph(TELEGRAPH_LINE, timer, lockedYaw, (float) bore.range(), (float) bore.param("width", 3.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 1.4F, 0.6F);
    }

    private void tickBore(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0 || lineDir == null) {
            return;
        }
        impactFx("bore");
        clearTelegraph();
        EnemyDef.Skill bore = boreSkill();
        double half = bore.param("width", 3.0) / 2.0 + 0.4;
        for (ServerPlayer player : targets(level)) {
            Vec3 rel = player.position().subtract(position()).multiply(1.0, 0.0, 1.0);
            double along = rel.dot(lineDir);
            double side = rel.subtract(lineDir.scale(along)).length();
            if (along >= -0.5 && along <= bore.range() + 0.6 && side <= half && Math.abs(player.getY() - getY()) < 4.0
                    && EnemyCombat.strike(this, player, bore.power(), null)) {
                HeatService.addHeat(player, bore.param("heat", 6.0));
            }
        }
        BlockParticleOption rock = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACKSTONE.defaultBlockState());
        for (double t = 1.0; t <= bore.range(); t += 1.0) {
            Vec3 at = position().add(lineDir.scale(t));
            level.sendParticles(rock, at.x, at.y + 0.6, at.z, 3, 0.4, 0.3, 0.4, 0.1);
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.4, at.z, 1, 0.3, 0.1, 0.3, 0.01);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.4F, 0.6F);
        lineDir = null;
        startCooldown("bore", cooldown(bore));
        action = Action.RECOVER;
        timer = 12;
    }

    // ---- 地鳴り（まわりの円）

    private void startStomp(ServerLevel level) {
        EnemyDef.Skill stomp = stompSkill();
        action = Action.STOMP;
        timer = Math.max(1, stomp.windupTicks());
        setBusy(timer + 10);
        playAction("skill_stomp");
        setTelegraph(TELEGRAPH_CIRCLE, timer, getYRot(), (float) (stomp.range() + getBbWidth() / 2.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.4F, 0.5F);
    }

    private void tickStomp(ServerLevel level) {
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        impactFx("stomp");
        clearTelegraph();
        EnemyDef.Skill stomp = stompSkill();
        double radius = stomp.range() + getBbWidth() / 2.0 + 0.4;
        for (ServerPlayer player : targets(level)) {
            double dx = player.getX() - getX();
            double dz = player.getZ() - getZ();
            if (dx * dx + dz * dz <= radius * radius && Math.abs(player.getY() - getY()) < 3.0
                    && EnemyCombat.strike(this, player, stomp.power(), null)) {
                HeatService.addHeat(player, stomp.param("heat", 8.0));
                Vec3 away = new Vec3(dx, 0.0, dz);
                if (away.lengthSqr() > 1.0E-4) {
                    away = away.normalize().scale(stomp.param("push", 0.9));
                    player.push(away.x, 0.5, away.z);
                    player.hurtMarked = true;
                }
            }
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BASALT.defaultBlockState()), getX(), getY() + 0.2, getZ(), 80,
                radius * 0.5, 0.2, radius * 0.5, 0.2);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.8F, 0.5F);
        startCooldown("stomp", cooldown(stomp));
        action = Action.RECOVER;
        timer = 10;
    }

    // ---- 落盤（みんなの足もと）

    private void startRockfall(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill rockfall = rockfallSkill();
        action = Action.ROCKFALL;
        rockSpots.clear();
        timer = Math.max(10, rockfall.windupTicks());
        float radius = (float) rockfall.param("radius", 2.6);
        for (ServerPlayer player : players) {
            Vec3 at = player.position();
            rockSpots.add(at);
            GroundMarker.place(level, at, radius, timer);
        }
        setBusy(timer + 6);
        playAction("skill_rockfall");
        cue(level, Cue.AREA);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_PLACE, SoundSource.HOSTILE, 1.6F, 0.4F);
    }

    private void tickRockfall(ServerLevel level) {
        if (timer % 6 == 0) {
            for (Vec3 at : rockSpots) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.BASALT.defaultBlockState()), at.x, at.y + 6.0,
                        at.z, 4, 1.0, 0.2, 1.0, 0.0);
            }
        }
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill rockfall = rockfallSkill();
        double radius = rockfall.param("radius", 2.6) + 0.4;
        Set<UUID> struck = new HashSet<>();
        BlockParticleOption ore = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.RAW_COPPER_BLOCK.defaultBlockState());
        for (Vec3 spot : rockSpots) {
            impactFx("rockfall", TELEGRAPH_CIRCLE, spot, 0.0F, (float) radius, 0.0F);
            for (ServerPlayer player : targets(level)) {
                double dx = player.getX() - spot.x;
                double dz = player.getZ() - spot.z;
                if (dx * dx + dz * dz <= radius * radius && Math.abs(player.getY() - spot.y) < 3.0 && struck.add(player.getUUID())) {
                    EnemyCombat.strike(this, player, rockfall.power(), null);
                }
            }
            level.sendParticles(ore, spot.x, spot.y + 0.6, spot.z, 30, radius * 0.4, 0.4, radius * 0.4, 0.15);
            level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.DRIPSTONE_BLOCK_BREAK, SoundSource.HOSTILE, 1.6F, 0.6F);
        }
        rockSpots.clear();
        startCooldown("rockfall", cooldown(rockfall));
        action = Action.RECOVER;
        timer = 8;
    }

    // ---- 掘進突撃（帯の上を突き進む）

    private void startCharge(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill charge = chargeSkill();
        action = Action.CHARGE;
        faceTowards(target.position());
        lockedYaw = getYRot();
        lineDir = Vec3.directionFromRotation(0.0F, lockedYaw);
        timer = Math.max(1, charge.windupTicks());
        setBusy(timer + 60);
        playAction("skill_charge");
        setTelegraph(TELEGRAPH_LINE, timer, lockedYaw, (float) charge.range(), (float) charge.param("width", 3.4));
        cue(level, Cue.AREA);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.6F, 0.6F);
    }

    private void tickChargeWindup(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        clearTelegraph();
        action = Action.CHARGING;
        chargeStart = position();
        chargeTraveled = 0.0;
        chargeHit.clear();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PISTON_EXTEND, SoundSource.HOSTILE, 2.0F, 0.4F);
    }

    private void tickCharging(ServerLevel level) {
        EnemyDef.Skill charge = chargeSkill();
        if (lineDir == null) {
            action = Action.NONE;
            return;
        }
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        double step = charge.param("speed", 0.7);
        Vec3 move = lineDir.scale(step);
        AABB next = getBoundingBox().move(move.x, 0.0, move.z);
        boolean blocked = !level.noCollision(this, next.deflate(0.05)) && !level.noCollision(this, next.move(0.0, 1.05, 0.0).deflate(0.05));
        if (!blocked) {
            AABB up = next.move(0.0, 1.0, 0.0);
            if (!level.noCollision(this, next.deflate(0.05)) && level.noCollision(this, up.deflate(0.05))) {
                // 1段の段差なら、のぼる
                setPos(getX() + move.x, getY() + 1.0, getZ() + move.z);
            } else {
                setPos(getX() + move.x, getY(), getZ() + move.z);
            }
            chargeTraveled += step;
        }
        double half = charge.param("width", 3.4) / 2.0 + 0.4;
        for (ServerPlayer player : targets(level)) {
            if (chargeHit.contains(player.getUUID())) {
                continue;
            }
            Vec3 rel = player.position().subtract(position()).multiply(1.0, 0.0, 1.0);
            double along = rel.dot(lineDir);
            double side = rel.subtract(lineDir.scale(along)).length();
            if (Math.abs(along) <= getBbWidth() / 2.0 + 0.8 && side <= half && Math.abs(player.getY() - getY()) < 4.0) {
                chargeHit.add(player.getUUID());
                if (EnemyCombat.strike(this, player, charge.power(), null)) {
                    player.push(lineDir.x * 1.2 + (rel.x - lineDir.x * along) * 0.3, 0.5, lineDir.z * 1.2 + (rel.z - lineDir.z * along) * 0.3);
                    player.hurtMarked = true;
                }
            }
        }
        if (tickCount % 2 == 0) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACKSTONE.defaultBlockState()), getX(), getY() + 0.3, getZ(),
                    8, getBbWidth() * 0.4, 0.2, getBbWidth() * 0.4, 0.1);
        }
        if (blocked || chargeTraveled >= charge.range()) {
            lineDir = null;
            startCooldown("charge", cooldown(charge));
            if (blocked) {
                // 刃が岩にかむ：しばらく止まる（攻めどき）
                impactFx("charge", TELEGRAPH_CIRCLE, position(), 0.0F, getBbWidth(), 0.0F);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2.0F, 0.5F);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACKSTONE.defaultBlockState()), getX(),
                        getY() + getBbHeight() * 0.5, getZ(), 50, getBbWidth() * 0.5, getBbHeight() * 0.3, getBbWidth() * 0.5, 0.2);
                action = Action.STAGGER;
                timer = ticks(charge.param("stuck_seconds", 3.0));
                setBusy(timer + 4);
                playAction("skill_stagger");
                tipOnce("stuck");
            } else {
                action = Action.RECOVER;
                timer = 12;
                setBusy(timer);
            }
        }
    }

    // ---- 鉄の爪（行動を縛る）

    private void startGrab(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill grab = grabSkill();
        ServerPlayer target = null;
        double best = Double.MAX_VALUE;
        for (ServerPlayer player : players) {
            double d = player.distanceTo(this);
            if (d <= grab.range() + getBbWidth() / 2.0 && d < best) {
                best = d;
                target = player;
            }
        }
        if (target == null) {
            startCooldown("grab", 40);
            return;
        }
        action = Action.GRAB;
        grabAt = target.position();
        faceTowards(grabAt);
        lockedYaw = getYRot();
        timer = Math.max(1, grab.windupTicks());
        setBusy(timer + 10);
        playAction("skill_grab");
        GroundMarker.place(level, grabAt, (float) grab.param("radius", 2.0), timer, GroundMarker.KIND_DANGER);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 1.6F, 0.5F);
        target.displayClientMessage(Component.translatable("boss.amemaru.grand_borer.grab_warn").withStyle(ChatFormatting.RED), true);
    }

    private void tickGrab(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0 || grabAt == null) {
            return;
        }
        EnemyDef.Skill grab = grabSkill();
        double radius = grab.param("radius", 2.0) + 0.4;
        impactFx("grab", TELEGRAPH_CIRCLE, grabAt, 0.0F, (float) radius, 0.0F);
        for (ServerPlayer player : targets(level)) {
            double dx = player.getX() - grabAt.x;
            double dz = player.getZ() - grabAt.z;
            if (dx * dx + dz * dz <= radius * radius && Math.abs(player.getY() - grabAt.y) < 3.0
                    && EnemyCombat.strike(this, player, grab.power(), null)) {
                hold(player, ticks(grab.param(alone() ? "solo_seconds" : "seconds", alone() ? 2.5 : 6.0)));
                break;
            }
        }
        level.playSound(null, grabAt.x, grabAt.y, grabAt.z, SoundEvents.CHAIN_HIT, SoundSource.HOSTILE, 1.6F, 0.5F);
        grabAt = null;
        startCooldown("grab", cooldown(grab));
        action = Action.RECOVER;
        timer = 10;
    }

    /** 鉄の爪で捕まえる（{@code ticks} の間、動けない）。 */
    public void hold(ServerPlayer player, int ticks) {
        AfflictionService.root(player, ticks, this);
        held.put(player, ticks);
        player.displayClientMessage(Component.translatable("boss.amemaru.grand_borer.held").withStyle(ChatFormatting.RED), true);
        tipOnce("grab");
    }

    /**
     * 捕まった人を数える。時間が来た・清めでほどけた人は外し、そばで仲間がしゃがんでいれば、爪をこじ開ける。捕まっている間は、
     * 少しずつ受けて、熱がたまる。{@code helpers}：手を貸せる人。
     */
    public void tickHeld(ServerLevel level, List<ServerPlayer> helpers) {
        if (held.isEmpty()) {
            return;
        }
        EnemyDef.Skill grab = grabSkill();
        double range = grab.param("free_range", 2.4);
        Iterator<Map.Entry<ServerPlayer, Integer>> it = held.entrySet().iterator();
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
                if (allyFrees(player, other, range)) {
                    helper = other;
                    break;
                }
            }
            if (helper != null) {
                player.removeEffect(ModEffects.ROOTED.get());
                StatusService.sync(player, StatusFxS2C.Event.CLEANSED);
                level.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1.0, player.getZ(), 12, 0.5, 0.5, 0.5, 0.1);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.2F, 1.2F);
                player.displayClientMessage(Component.translatable("boss.amemaru.grand_borer.freed", helper.getDisplayName())
                        .withStyle(ChatFormatting.GREEN), true);
                helper.displayClientMessage(Component.translatable("boss.amemaru.grand_borer.freed_other", player.getDisplayName())
                        .withStyle(ChatFormatting.GREEN), true);
                it.remove();
                continue;
            }
            if (left % 20 == 0) {
                EnemyCombat.strike(this, player, grab.param("tick_power", 0.12), null);
                HeatService.addHeat(player, grab.param("heat", 4.0));
                level.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 1.0, player.getZ(), 6, 0.3, 0.4, 0.3, 0.02);
            }
        }
    }

    private void releaseAll() {
        for (ServerPlayer player : held.keySet()) {
            if (player.isAlive() && !player.isRemoved()) {
                player.removeEffect(ModEffects.ROOTED.get());
                StatusService.sync(player, StatusFxS2C.Event.NONE);
            }
        }
        held.clear();
    }

    // ---- 炉を開く（判断を求める）

    private void startFurnace(ServerLevel level) {
        EnemyDef.Skill furnace = furnaceSkill();
        action = Action.FURNACE;
        timer = Math.max(1, furnace.windupTicks());
        setBusy(timer + 6);
        playAction("skill_furnace");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.HOSTILE, 2.0F, 0.6F);
    }

    private void tickFurnaceWindup(ServerLevel level) {
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill furnace = furnaceSkill();
        furnaceOpen = ticks(furnace.param("seconds", 8.0));
        setFlag(FLAG_FURNACE, true);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 2.0F, 0.5F);
        tipOnce("furnace");
        startCooldown("furnace", cooldown(furnace));
        action = Action.RECOVER;
        timer = 6;
    }

    private void tickFurnace(ServerLevel level) {
        EnemyDef.Skill furnace = furnaceSkill();
        if (--furnaceOpen <= 0) {
            setFlag(FLAG_FURNACE, false);
            return;
        }
        if (furnaceOpen % 10 == 0) {
            double range = furnace.range() + getBbWidth() / 2.0;
            double half = 180.0 - furnace.param("angle", 120.0) / 2.0;
            for (ServerPlayer player : targets(level)) {
                if (player.distanceTo(this) <= range && !inFront(player.position(), half)) {
                    HeatService.addHeat(player, furnace.param("heat", 10.0) / 2.0);
                }
            }
            Vec3 back = Vec3.directionFromRotation(0.0F, getYRot()).scale(-getBbWidth() * 0.5);
            level.sendParticles(ParticleTypes.FLAME, getX() + back.x, getY() + getBbHeight() * 0.6, getZ() + back.z, 10, 0.6, 0.6, 0.6, 0.05);
        }
    }

    // ---- 排熱（条件：うしろに居続ける人）

    private void tickBehind(ServerLevel level) {
        if (tickCount % 10 != 0) {
            return;
        }
        EnemyDef.Skill exhaust = exhaustSkill();
        double range = exhaust.range() + getBbWidth() / 2.0;
        double half = 180.0 - exhaust.param("angle", 100.0) / 2.0;
        Set<UUID> seen = new HashSet<>();
        for (ServerPlayer player : targets(level)) {
            if (player.distanceTo(this) <= range && !inFront(player.position(), half)) {
                behind.merge(player.getUUID(), 10, Integer::sum);
                seen.add(player.getUUID());
            }
        }
        behind.keySet().retainAll(seen);
    }

    @Nullable
    private ServerPlayer lingeringBehind() {
        if (!(level() instanceof ServerLevel level)) {
            return null;
        }
        int limit = ticks(exhaustSkill().param("linger", 6.0));
        for (ServerPlayer player : targets(level)) {
            if (behind.getOrDefault(player.getUUID(), 0) >= limit) {
                return player;
            }
        }
        return null;
    }

    private void startExhaust(ServerLevel level) {
        EnemyDef.Skill exhaust = exhaustSkill();
        action = Action.EXHAUST;
        lockedYaw = getYRot();
        timer = Math.max(1, exhaust.windupTicks());
        setBusy(timer + 8);
        playAction("skill_exhaust");
        setTelegraph(TELEGRAPH_CONE, timer, Mth.wrapDegrees(lockedYaw + 180.0F), (float) (exhaust.range() + getBbWidth() / 2.0),
                (float) exhaust.param("angle", 100.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 1.8F, 0.5F);
        tipOnce("exhaust");
    }

    private void tickExhaust(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0) {
            return;
        }
        impactFx("exhaust");
        clearTelegraph();
        EnemyDef.Skill exhaust = exhaustSkill();
        double range = exhaust.range() + getBbWidth() / 2.0 + 0.6;
        double half = 180.0 - exhaust.param("angle", 100.0) / 2.0;
        for (ServerPlayer player : targets(level)) {
            if (player.distanceTo(this) <= range && !inFront(player.position(), half) && Math.abs(player.getY() - getY()) < 4.0
                    && EnemyCombat.strike(this, player, exhaust.power(), null)) {
                HeatService.addHeat(player, exhaust.param("heat", 20.0));
            }
        }
        Vec3 back = Vec3.directionFromRotation(0.0F, lockedYaw).scale(-1.0);
        for (double t = 1.0; t <= range; t += 1.0) {
            Vec3 at = position().add(back.scale(t));
            level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 1.0, at.z, 3, 0.4 + t * 0.1, 0.3, 0.4 + t * 0.1, 0.02);
        }
        behind.clear();
        startCooldown("exhaust", cooldown(exhaust));
        action = Action.RECOVER;
        timer = 8;
    }

    // ---- 炉の暴走（しくじったときの一撃）

    private void startMeltdown(ServerLevel level) {
        EnemyDef.Skill meltdown = meltdownSkill();
        action = Action.MELTDOWN;
        timer = Math.max(20, meltdown.windupTicks());
        setBusy(timer + 20);
        getNavigation().stop();
        playAction("skill_meltdown");
        setFlag(FLAG_MELTDOWN, true);
        cue(level, Cue.AREA);
        beginStance(level, timer, getEnemyMaxHp() * meltdown.param("break_ratio", 0.02));
        for (Vec3 vent : marks(VENTS)) {
            GroundMarker.place(level, vent, (float) meltdown.param("safe_radius", 3.0), timer, GroundMarker.KIND_SAFE);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BLAZE_AMBIENT, SoundSource.HOSTILE, 2.0F, 0.4F);
        line("boss.amemaru.grand_borer.line.meltdown");
        tipOnce("meltdown");
    }

    private void tickMeltdown(ServerLevel level) {
        getNavigation().stop();
        setStatus("meltdown", (timer + 19) / 20);
        if (timer % 8 == 0) {
            level.sendParticles(ParticleTypes.LAVA, getX(), getY() + getBbHeight() * 0.8, getZ(), 6, getBbWidth() * 0.3, 0.3, getBbWidth() * 0.3,
                    0.0);
        }
        int result = tickStance();
        if (result == STANCE_BROKEN) {
            stopMeltdown(level, false);
            return;
        }
        if (--timer > 0 && result != STANCE_DONE) {
            return;
        }
        endStance();
        EnemyDef.Skill meltdown = meltdownSkill();
        double safe = meltdown.param("safe_radius", 3.0) + 0.4;
        List<Vec3> vents = marks(VENTS);
        for (ServerPlayer player : targets(level)) {
            boolean sheltered = false;
            for (Vec3 vent : vents) {
                double dx = player.getX() - vent.x;
                double dz = player.getZ() - vent.z;
                if (dx * dx + dz * dz <= safe * safe && Math.abs(player.getY() - vent.y) < 3.0) {
                    sheltered = true;
                }
            }
            if (!sheltered && EnemyCombat.strike(this, player, meltdown.power(), null)) {
                HeatService.addHeat(player, meltdown.param("heat", 50.0));
            }
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1.0, getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.0, getZ(), 120, 12.0, 1.0, 12.0, 0.1);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 3.0F, 0.5F);
        setFlag(FLAG_MELTDOWN, false);
        unstripped = 0;
        setStatus("", 0);
        action = Action.RECOVER;
        timer = 30;
    }

    /** 炉の暴走が止まった（構えを崩された・荷車がぶつかった）：しばらく膝をつく。 */
    private void stopMeltdown(ServerLevel level, boolean byCart) {
        setFlag(FLAG_MELTDOWN, false);
        unstripped = 0;
        clearTelegraph();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 2.0F, 0.6F);
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + getBbHeight() * 0.7, getZ(), 40, getBbWidth() * 0.4, 0.6, getBbWidth() * 0.4, 0.05);
        announce(byCart ? "boss.amemaru.grand_borer.meltdown_cart" : "boss.amemaru.grand_borer.meltdown_broken", ChatFormatting.GREEN);
        if (exposed > 0) {
            return;
        }
        action = Action.STAGGER;
        timer = ticks(meltdownSkill().param("open_seconds", 5.0));
        setBusy(timer + 4);
        playAction("skill_stagger");
        setStatus("open_meltdown", (timer + 19) / 20);
    }

    /** 管理者・自動テスト：炉の暴走の数えを、すぐに満たす。 */
    public void testUnstripped(int ticks) {
        unstripped = ticks;
    }

    // ---- 溶岩が満ちる（段階の変わり目・第2段階から periodic）

    private void tickFlood(ServerLevel level) {
        EnemyDef.Skill flood = floodSkill();
        // 満ちている途中の溶岩は、どの段階でも進める（管理者のコマンドで第1段階に呼んだときも、満ちて引く）
        if (floodRise > 0) {
            floodRise--;
            riseStep(level);
            return;
        }
        if (flooding > 0) {
            flooding--;
            if (flooding % 20 == 0) {
                burnFloor(level, flood);
            }
            if (flooding % 4 == 0) {
                for (int i = 0; i < 6; i++) {
                    Vec3 at = randomFloodSpot();
                    if (at != null) {
                        level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.6, at.z, 1, 0.3, 0.0, 0.3, 0.0);
                    }
                }
            }
            if (flooding == 0) {
                recede(level);
            }
            return;
        }
        // 間を置いて満ちるのは、第2段階から
        if (phase() < 2) {
            return;
        }
        if (++floodClock >= ticks(flood.param(phase() >= 3 ? "period_final" : "period", phase() >= 3 ? 34.0 : 50.0))) {
            startFlood(level);
        }
    }

    /** 溶岩が満ちはじめる（低い床に、まん中から遠い所から）。 */
    private void startFlood(ServerLevel level) {
        if (flooding > 0 || floodRise > 0) {
            return;
        }
        EnemyDef.Skill flood = floodSkill();
        floodClock = 0;
        floodPlan = planFlood(level);
        floodBands.clear();
        floodRise = Math.max(1, ticks(flood.param("rise", 3.0)));
        flooding = ticks(flood.param(phase() >= 3 ? "seconds_final" : "seconds", phase() >= 3 ? 12.0 : 16.0));
        playAction("skill_flood");
        cue(level, Cue.AREA);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.LAVA_AMBIENT, SoundSource.HOSTILE, 3.0F, 0.5F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2.0F, 0.4F);
        announce("boss.amemaru.grand_borer.flood_warn", ChatFormatting.GOLD);
        FloorDef def = floorDef();
        if (def != null) {
            HeatService.boostArena(def.number(), flood.param("boost", 2.0), level.getGameTime() + floodRise + flooding + 20);
        }
        for (Vec3 island : marks(ISLANDS)) {
            GroundMarker.place(level, island.add(0.0, 2.0, 0.0), 4.0F, floodRise + 20, GroundMarker.KIND_SAFE);
        }
    }

    /**
     * 溶岩の満ちる床（階の定義の boss_marks の {@code arena_floor}：低い床の範囲 [x0, y, z0] と [x1, y, z1]）。島・土手・風穴など、
     * 床より高い所は満ちない。まん中から遠い順に、帯に分ける。
     */
    private List<List<BlockPos>> planFlood(ServerLevel level) {
        List<Vec3> corners = marks(ARENA_FLOOR);
        if (corners.size() < 2) {
            return List.of();
        }
        Vec3 a = corners.get(0);
        Vec3 b = corners.get(1);
        int y = (int) Math.floor(a.y) - 1;
        int x0 = (int) Math.floor(Math.min(a.x, b.x));
        int x1 = (int) Math.floor(Math.max(a.x, b.x));
        int z0 = (int) Math.floor(Math.min(a.z, b.z));
        int z1 = (int) Math.floor(Math.max(a.z, b.z));
        double cx = (x0 + x1) / 2.0 + 0.5;
        double cz = (z0 + z1) / 2.0 + 0.5;
        int bands = Math.max(1, ticks(floodSkill().param("rise", 3.0)));
        double maxR = Math.hypot(x1 - x0, z1 - z0) / 2.0 + 1.0;
        List<List<BlockPos>> plan = new ArrayList<>();
        for (int i = 0; i < bands; i++) {
            plan.add(new ArrayList<>());
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                pos.set(x, y, z);
                if (!level.isLoaded(pos)) {
                    continue;
                }
                BlockState floor = level.getBlockState(pos);
                BlockState above = level.getBlockState(pos.above());
                if (floor.isAir() || floor.hasBlockEntity() || !above.isAir() || !floor.isCollisionShapeFullBlock(level, pos)) {
                    continue;
                }
                double r = Math.hypot(x + 0.5 - cx, z + 0.5 - cz);
                int band = Mth.clamp((int) ((1.0 - r / maxR) * bands), 0, bands - 1);
                plan.get(band).add(pos.immutable());
            }
        }
        return plan;
    }

    private void riseStep(ServerLevel level) {
        int band = floodBands.size();
        if (band >= floodPlan.size()) {
            return;
        }
        TempBlocks blocks = new TempBlocks(this);
        BlockState molten = ModBlocks.MOLTEN_ROCK.get().defaultBlockState();
        for (BlockPos pos : floodPlan.get(band)) {
            blocks.replace(level, pos, molten);
        }
        floodBands.add(blocks);
        if (band % 6 == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.LAVA_POP, SoundSource.HOSTILE, 2.0F, 0.6F);
        }
    }

    @Nullable
    private Vec3 randomFloodSpot() {
        if (floodBands.isEmpty()) {
            return null;
        }
        TempBlocks band = floodBands.get(random.nextInt(floodBands.size()));
        List<BlockPos> list = band.positions();
        if (list.isEmpty()) {
            return null;
        }
        BlockPos p = list.get(random.nextInt(list.size()));
        return Vec3.atBottomCenterOf(p.above());
    }

    /** 溶けた床の上にいる人は受けて、熱がたまる（1秒ごと）。 */
    private void burnFloor(ServerLevel level, EnemyDef.Skill flood) {
        for (ServerPlayer player : targets(level)) {
            if (onMolten(level, player)) {
                EnemyCombat.strike(this, player, flood.power(), null);
                HeatService.addHeat(player, flood.param("heat", 8.0));
                player.displayClientMessage(Component.translatable("boss.amemaru.grand_borer.burning").withStyle(ChatFormatting.RED), true);
            }
        }
    }

    /** 溶けた床の上に立っているか。 */
    public static boolean onMolten(ServerLevel level, ServerPlayer player) {
        BlockPos below = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
        return player.onGround() && level.getBlockState(below).is(ModBlocks.MOLTEN_ROCK.get());
    }

    /** 溶岩が引く（まん中から外へ）。 */
    private void recede(ServerLevel level) {
        for (int i = floodBands.size() - 1; i >= 0; i--) {
            floodBands.get(i).restore(level);
        }
        floodBands.clear();
        floodPlan = List.of();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 2.0F, 0.5F);
        announce("boss.amemaru.grand_borer.flood_end", ChatFormatting.GRAY);
    }

    private void endFlood() {
        flooding = 0;
        floodRise = 0;
        if (level() instanceof ServerLevel level) {
            for (int i = floodBands.size() - 1; i >= 0; i--) {
                floodBands.get(i).restore(level);
            }
        }
        floodBands.clear();
        floodPlan = List.of();
    }

    /** 管理者・自動テスト：溶岩をすぐに満たす（満ちきるまで進める）。 */
    public boolean testFlood() {
        if (!(level() instanceof ServerLevel level)) {
            return false;
        }
        startFlood(level);
        while (floodRise > 0) {
            floodRise--;
            riseStep(level);
        }
        return !floodBands.isEmpty();
    }

    /** 管理者・自動テスト：溶岩をすぐに引かせる。 */
    public void testRecede() {
        if (level() instanceof ServerLevel level) {
            flooding = 0;
            recede(level);
        }
    }

    /** 溶けた床のブロックの数（自動テスト）。 */
    public int moltenBlocks() {
        int n = 0;
        for (TempBlocks band : floodBands) {
            n += band.size();
        }
        return n;
    }

    // ---- 岩投げ（プレイヤーの行動で変わる）

    private void startJam(ServerLevel level) {
        EnemyDef.Skill jam = jamSkill();
        FloorDef def = floorDef();
        String junction = jamJunction;
        jamJunction = null;
        if (def == null || junction == null) {
            return;
        }
        Vec3 lever = null;
        FloorFeatures.Tracks tracks = def.features().tracks();
        if (tracks != null) {
            for (FloorFeatures.TrackLine line : tracks.lines()) {
                FloorFeatures.TrackJunction j = line.junction(junction);
                if (j != null) {
                    lever = Vec3.atBottomCenterOf(def.world(j.lever()));
                }
            }
        }
        if (lever == null) {
            return;
        }
        action = Action.JAM;
        grabAt = lever;
        lineDir = null;
        faceTowards(lever);
        lockedYaw = getYRot();
        timer = Math.max(1, jam.windupTicks());
        setBusy(timer + 6);
        playAction("skill_jam");
        GroundMarker.place(level, lever, 2.0F, timer, GroundMarker.KIND_DANGER);
        jamTarget = junction;
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ATTACK, SoundSource.HOSTILE, 1.6F, 0.6F);
    }

    private void tickJam(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill jam = jamSkill();
        FloorDef def = floorDef();
        if (def != null && jamTarget != null && grabAt != null) {
            TrackService.jam(level, def, jamTarget, level.getGameTime() + ticks(jam.param("seconds", 25.0)));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BASALT.defaultBlockState()), grabAt.x, grabAt.y + 1.0,
                    grabAt.z, 40, 0.8, 0.6, 0.8, 0.2);
            level.playSound(null, grabAt.x, grabAt.y, grabAt.z, SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
            for (ServerPlayer player : targets(level)) {
                double dx = player.getX() - grabAt.x;
                double dz = player.getZ() - grabAt.z;
                if (dx * dx + dz * dz <= 2.4 * 2.4 && Math.abs(player.getY() - grabAt.y) < 3.0) {
                    EnemyCombat.strike(this, player, jam.param("hit_power", 0.8), null);
                }
            }
            tipOnce("jam");
        }
        jamTarget = null;
        grabAt = null;
        startCooldown("jam", ticks(jam.param("cooldown_seconds", 12.0)));
        action = Action.RECOVER;
        timer = 8;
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
        BossRoom room = room();
        if (room == null || !room.fighting() || !(level() instanceof ServerLevel level)) {
            return false;
        }
        List<ServerPlayer> players = targets(level);
        if (players.isEmpty()) {
            return false;
        }
        if (name.equals("impact")) {
            return testImpact();
        }
        if (name.equals("expose")) {
            boolean any = false;
            while (plates() > 0 && testImpact()) {
                any = true;
            }
            return any;
        }
        clearTelegraph();
        endStance();
        action = Action.NONE;
        clearBusy();
        switch (name) {
            case "drill" -> startDrill(level, players.get(0));
            case "bore" -> startBore(level, players.get(0));
            case "stomp" -> startStomp(level);
            case "rockfall" -> startRockfall(level, players);
            case "charge" -> startCharge(level, players.get(0));
            case "grab" -> startGrab(level, players);
            case "furnace" -> startFurnace(level);
            case "exhaust" -> startExhaust(level);
            case "meltdown" -> startMeltdown(level);
            case "flood" -> startFlood(level);
            case "jam" -> {
                jamJunction = lastImpact != null ? lastImpact : "ring_n";
                startJam(level);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public void die(net.minecraft.world.damagesource.DamageSource source) {
        releaseAll();
        endFlood();
        super.die(source);
    }

    @Override
    public void remove(RemovalReason reason) {
        releaseAll();
        endFlood();
        super.remove(reason);
    }
}
