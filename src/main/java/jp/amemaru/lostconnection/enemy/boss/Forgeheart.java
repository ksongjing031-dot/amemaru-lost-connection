package jp.amemaru.lostconnection.enemy.boss;

import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.entity.GroundMarker;
import jp.amemaru.lostconnection.tower.BossRoom;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.SoloTest;
import jp.amemaru.lostconnection.tower.forge.ForgeBlocks;
import jp.amemaru.lostconnection.tower.mine.HeatService;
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
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 12階「溶岩の工房」のボス、炉心の巨人フォージハート（Phase 0-A 9章の12階「炉心の巨人フォージハート。冷却材で装甲を冷やしたあと、
 * 2人が同時に核を打つ「双打」でしか割れない」）【補完】。古代の大工房が、自分の炉の火を守るために鍛えた巨人。黒鉄の体を、赤く燃える
 * 鎧（両腕と両肩）が覆い、胸の扉の奥で炉心が燃えている。右手に大きな槌。
 *
 * <p>12月1日の基準（{@code docs/boss_standard.md}。11階と同じ）で作った。技の役割：</p>
 * <ul>
 *   <li>通常攻撃 {@code hammer}（大槌。前の扇。受け流せる）・強攻撃 {@code sweep}（なぎ払い。広い扇。吹き飛ばす）・範囲攻撃
 *       {@code stomp}（踏みつけ。まわりの円。熱がたまる）・全員を狙う技 {@code slag}（溶滓の雨。みんなの足もと）</li>
 *   <li>ギミック {@code plates}：燃える鎧（両腕・両肩の4つ）が熱い間は、攻撃がほとんど通らない（熱い鎧1つごとに {@code plate_taken}
 *       減る）。冷却材のタンク（四隅）で瓶を取り、鎧に当てると、その鎧が冷える。すべて冷えると、胸の扉が開き、炉心が {@code core_seconds}
 *       秒だけ見える。<b>双打</b>：別の2人が {@code twin_window} 秒以内に、正面から炉心を打つと、炉心にひびが入る（よろめき・
 *       {@code cracked_seconds} 秒は多く受ける）。ひとりのときは、同じ人の2回でよい。閉じると、鎧はまた燃える</li>
 *   <li>しくじると一番強い一撃 {@code meltdown}（炉心の暴走）：炉心が {@code limit} 秒割れないと、炉心が暴走する（崩せる構え）。
 *       止められないと、冷却材のタンクのそばの外の人が大きく受け、熱が {@code heat} たまる</li>
 *   <li>段階の変わり目の技 {@code rhythm}（大金床の律動。第2段階から）：大金床から、拍ごとに衝撃の波が広がる（跳んでかわす）。
 *       第2段階に入ると、四隅のタンクが空になる（役割が入れ替わる）：東と西の<b>冷却の弁</b>を、それぞれ誰かが押さえ続けると、
 *       {@code valves.seconds} 秒でタンクが満ちる（ひとりのときは片方でよい）</li>
 *   <li>第3段階（炉の暴走）：北の双つの炉が燃え上がり、大金床の間が熱くなる。炉心は、開いている間に双打を {@code twin_final} 回
 *       （ふた組）受けないと割れない。炉から火の柱が出る（{@code flare}）</li>
 * </ul>
 */
public class Forgeheart extends AmemaruBoss {
    public static final List<String> SKILLS = List.of("hammer", "sweep", "stomp", "slag", "rhythm", "flare", "meltdown");
    /** 管理者・CI の写真用：鎧を1つ冷やす（cool）・すべて冷やして炉心を開く（open）・双打が決まったことにする（twin）。 */
    public static final List<String> CHECKS = List.of("cool", "open", "twin");
    /** 燃える鎧の名前（見た目のボーンの名前 {@code plate_<名前>}・燃えている光 {@code hot_<名前>}）。 */
    public static final List<String> PLATES = List.of("arm_l", "arm_r", "shoulder_l", "shoulder_r");
    private static final EntityDataAccessor<Byte> DATA_HOT = SynchedEntityData.defineId(Forgeheart.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_FLAGS = SynchedEntityData.defineId(Forgeheart.class, EntityDataSerializers.BYTE);
    private static final int FLAG_CORE = 1;
    private static final int FLAG_CRACKED = 2;
    private static final int FLAG_MELTDOWN = 4;
    private static final int FLAG_FLARE = 8;
    private static final DustParticleOptions EMBER = new DustParticleOptions(new Vector3f(1.0F, 0.42F, 0.1F), 1.7F);
    private static final DustParticleOptions STEAM = new DustParticleOptions(new Vector3f(0.85F, 0.95F, 1.0F), 1.5F);
    private static final String TANKS = "tanks";
    private static final String VALVES = "valves";
    private static final String FURNACES = "furnaces";
    private static final String ANVIL = "anvil";
    /** 冷却の弁を押さえた人（世界の場所 → [人, 最後に押さえた tick]）。 */
    private static final Map<BlockPos, Object[]> VALVE_HELD = new HashMap<>();

    private enum Action { NONE, HAMMER, SWEEP, STOMP, SLAG, RHYTHM, FLARE, MELTDOWN, STAGGER, RECOVER }

    private Action action = Action.NONE;
    private int timer;
    private float lockedYaw;
    private final List<Vec3> slagSpots = new ArrayList<>();
    /** 炉心が見えている残り（tick）・ひびの入った残り（tick）。 */
    private int coreOpen;
    private int cracked;
    /** 炉心が割れずに過ぎた tick（炉心の暴走の数え）。 */
    private int uncracked;
    /** この開きでそろった双打の数。 */
    private int twins;
    @Nullable
    private UUID lastCoreHitter;
    private long lastCoreHit;
    /** 律動：今の波の番号と、波の中の tick・当たった人。 */
    private int wave;
    private final Set<UUID> waveHit = new HashSet<>();
    /** 冷却の弁：満ちるまでの進み（tick）。 */
    private int valveProgress;
    private boolean tanksDrained;
    private final Set<String> tips = new HashSet<>();
    /** 自動テスト：冷えた鎧の数・そろった双打の数（合計）。 */
    private int cooledTotal;
    private int twinTotal;

    public Forgeheart(EntityType<? extends Forgeheart> type, Level level) {
        super(type, level, BossEvent.BossBarColor.RED);
        setPathfindingMalus(BlockPathTypes.LAVA, 0.0F);
        setPathfindingMalus(BlockPathTypes.DANGER_FIRE, 0.0F);
        setPathfindingMalus(BlockPathTypes.DAMAGE_FIRE, 0.0F);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_HOT, (byte) 0x0F);
        entityData.define(DATA_FLAGS, (byte) 0);
    }

    @Override
    public String assetName() {
        return "forgeheart";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_hammer", "skill_sweep", "skill_stomp", "skill_slag", "skill_rhythm", "skill_flare", "skill_meltdown",
                "skill_stagger", "core_open"};
    }

    @Override
    protected boolean acting() {
        return action != Action.NONE;
    }

    /** 全員を狙う技は、よろめいている間・炉心の暴走の間・律動の間は出さない。 */
    @Override
    protected boolean partyAttackAllowed() {
        return action != Action.STAGGER && action != Action.MELTDOWN && action != Action.RHYTHM && coreOpen <= 0;
    }

    @Override
    protected void onPartyHit(ServerPlayer player, String skill) {
        HeatService.addHeat(player, 8.0);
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

    // ---------------------------------------------------------------- 見た目

    @Override
    public Map<String, Boolean> boneToggles() {
        int hot = entityData.get(DATA_HOT);
        int flags = entityData.get(DATA_FLAGS);
        Map<String, Boolean> map = new HashMap<>();
        for (int i = 0; i < PLATES.size(); i++) {
            map.put("hot_" + PLATES.get(i), (hot & (1 << i)) != 0);
        }
        map.put("core_door", (flags & FLAG_CORE) == 0);
        map.put("core_crack", (flags & FLAG_CRACKED) != 0);
        map.put("core_glow", (flags & (FLAG_CORE | FLAG_MELTDOWN)) != 0);
        return map;
    }

    private void setFlag(int flag, boolean on) {
        int flags = entityData.get(DATA_FLAGS);
        int next = on ? flags | flag : flags & ~flag;
        if (next != flags) {
            entityData.set(DATA_FLAGS, (byte) next);
        }
    }

    /** 燃えている鎧の数。 */
    public int hotPlates() {
        return Integer.bitCount(entityData.get(DATA_HOT) & 0x0F);
    }

    /** 炉心が見えているか。 */
    public boolean coreOpen() {
        return coreOpen > 0;
    }

    /** 炉心にひびが入っている（多く受ける）か。 */
    public boolean cracked() {
        return cracked > 0;
    }

    public boolean meltingDown() {
        return action == Action.MELTDOWN;
    }

    /** 自動テスト：冷えた鎧の数（合計）・そろった双打（合計）・弁の進み・律動の波。 */
    public int cooledTotal() {
        return cooledTotal;
    }

    public int twinTotal() {
        return twinTotal;
    }

    public int valveProgress() {
        return valveProgress;
    }

    public boolean tanksDrained() {
        return tanksDrained;
    }

    // ---------------------------------------------------------------- 数値

    private EnemyDef.Skill skill(String name, double power, double windup, double cooldown, double range) {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(power, windup, cooldown, range, Map.of()) : def.skill(name, power, windup, cooldown, range);
    }

    private EnemyDef.Skill hammerSkill() {
        return skill("hammer", 1.2, 1.0, 3.6, 6.5);
    }

    private EnemyDef.Skill sweepSkill() {
        return skill("sweep", 1.6, 1.5, 12.0, 8.5);
    }

    private EnemyDef.Skill stompSkill() {
        return skill("stomp", 1.3, 1.4, 13.0, 7.5);
    }

    private EnemyDef.Skill slagSkill() {
        return skill("slag", 1.1, 2.0, 18.0, 40.0);
    }

    private EnemyDef.Skill rhythmSkill() {
        return skill("rhythm", 1.0, 1.6, 26.0, 26.0);
    }

    private EnemyDef.Skill flareSkill() {
        return skill("flare", 1.2, 1.4, 16.0, 30.0);
    }

    private EnemyDef.Skill platesSkill() {
        return skill("plates", 0.0, 0.0, 0.0, 0.0);
    }

    private EnemyDef.Skill meltdownSkill() {
        return skill("meltdown", 2.6, 5.0, 0.0, 0.0);
    }

    private EnemyDef.Skill valvesSkill() {
        return skill("valves", 0.0, 0.0, 0.0, 0.0);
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

    private List<BlockPos> markBlocks(String name) {
        BossRoom room = room();
        if (room == null) {
            return List.of();
        }
        FloorDef def = room.floor();
        List<BlockPos> list = new ArrayList<>();
        for (BlockPos p : def.features().bossMarks(name)) {
            list.add(def.world(p));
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
            tip("boss.amemaru.forgeheart.tip." + key);
        }
    }

    @Nullable
    private FloorDef floorDef() {
        BossRoom room = room();
        return room == null ? null : room.floor();
    }

    private void announce(String key, ChatFormatting color, Object... args) {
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
        heatAll();
        coreOpen = 0;
        cracked = 0;
        uncracked = 0;
        twins = 0;
        valveProgress = 0;
        tanksDrained = false;
        tips.clear();
        fillTanks(level, 3);
        startCooldown("slag", ticks(slagSkill().param("first", 14.0)));
        startCooldown("sweep", ticks(sweepSkill().param("first", 8.0)));
        startCooldown("rhythm", ticks(rhythmSkill().param("first", 6.0)));
        line("boss.amemaru.forgeheart.line.start");
        tipOnce("plates");
        tellFight();
    }

    /** 熱に、ボス戦の間であることを知らせる（数秒ごと。第3段階は熱さが上がる）。 */
    private void tellFight() {
        FloorDef def = floorDef();
        if (def == null) {
            return;
        }
        long now = level().getGameTime();
        HeatService.arenaActive(def.number(), now + 100);
        if (phase() >= 3) {
            HeatService.boostArena(def.number(), flareSkill().param("heat_boost", 1.8), now + 100);
        }
    }

    @Override
    protected void onPhaseChanged(ServerLevel level, int from, int to) {
        if (to <= from) {
            return;
        }
        clearTelegraph();
        endStance();
        cracked = 0;
        setFlag(FLAG_CRACKED, false);
        closeCore(level, false);
        if (to == 2) {
            line("boss.amemaru.forgeheart.line.phase2");
            tipOnce("valves");
            // 役割が入れ替わる：四隅のタンクが空になる。冷却の弁で満たす
            fillTanks(level, 0);
            tanksDrained = true;
            valveProgress = 0;
            startCooldown("rhythm", 20);
        } else {
            line("boss.amemaru.forgeheart.line.phase3");
            tipOnce("final");
            setFlag(FLAG_FLARE, true);
            startCooldown("flare", 30);
        }
        action = Action.RECOVER;
        timer = 30;
        tellFight();
    }

    @Override
    public void resetFight() {
        super.resetFight();
        clearTelegraph();
        action = Action.NONE;
        slagSpots.clear();
        heatAll();
        coreOpen = 0;
        cracked = 0;
        uncracked = 0;
        twins = 0;
        valveProgress = 0;
        tanksDrained = false;
        setFlag(FLAG_CORE | FLAG_CRACKED | FLAG_MELTDOWN | FLAG_FLARE, false);
        setStatus("", 0);
        if (level() instanceof ServerLevel level) {
            fillTanks(level, 3);
        }
    }

    @Override
    public void onVictory(ServerLevel level, List<ServerPlayer> winners, boolean first) {
        fillTanks(level, 3);
        setFlag(FLAG_FLARE, false);
        line("boss.amemaru.forgeheart.line.defeat");
    }

    /** 受けるダメージの倍率：燃える鎧（1つごとに減る）・見えている炉心・ひびの入った炉心。 */
    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        EnemyDef.Skill plates = platesSkill();
        double m = Math.max(0.1, 1.0 - plates.param("plate_taken", 0.2) * hotPlates());
        if (coreOpen > 0) {
            m = Math.max(m, plates.param("open_taken", 1.0));
        }
        if (cracked > 0) {
            m *= plates.param("cracked_taken", 1.6);
        }
        return m;
    }

    // ---------------------------------------------------------------- 燃える鎧と冷却材

    private void heatAll() {
        entityData.set(DATA_HOT, (byte) 0x0F);
    }

    /** 冷却材の瓶が割れた（まわりにボスがいれば、いちばん近い燃える鎧が冷える）。 */
    public void onCoolant(Vec3 at, @Nullable ServerPlayer thrower, boolean direct) {
        if (!(level() instanceof ServerLevel level) || coreOpen > 0 || action == Action.MELTDOWN) {
            return;
        }
        double reach = getBbWidth() / 2.0 + platesSkill().param("reach", 2.6);
        double dx = at.x - getX();
        double dz = at.z - getZ();
        if (!direct && (dx * dx + dz * dz > reach * reach || at.y < getY() - 1.0 || at.y > getY() + getBbHeight() + 1.0)) {
            return;
        }
        int index = plateToward(at);
        if (index < 0) {
            return;
        }
        coolPlate(level, index, thrower);
    }

    /** 管理者・自動テスト：鎧を1つ冷やす（燃えている順に）。冷やせたら true。 */
    public boolean testCool() {
        if (!(level() instanceof ServerLevel level) || coreOpen > 0) {
            return false;
        }
        int hot = entityData.get(DATA_HOT);
        for (int i = 0; i < PLATES.size(); i++) {
            if ((hot & (1 << i)) != 0) {
                coolPlate(level, i, null);
                return true;
            }
        }
        return false;
    }

    private void coolPlate(ServerLevel level, int index, @Nullable ServerPlayer thrower) {
        int hot = entityData.get(DATA_HOT);
        if ((hot & (1 << index)) == 0) {
            return;
        }
        hot &= ~(1 << index);
        entityData.set(DATA_HOT, (byte) hot);
        cooledTotal++;
        Vec3 at = platePos(index);
        level.sendParticles(STEAM, at.x, at.y, at.z, 24, 0.6, 0.6, 0.6, 0.02);
        level.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 16, 0.5, 0.5, 0.5, 0.04);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 2.0F, 0.6F);
        int left = Integer.bitCount(hot & 0x0F);
        announce("boss.amemaru.forgeheart.plate_cooled", ChatFormatting.AQUA, left);
        tipOnce("cooled");
        if (left == 0) {
            openCore(level);
        }
    }

    /** その点に、いちばん近い燃える鎧の番号（なければ -1）。 */
    private int plateToward(Vec3 at) {
        int hot = entityData.get(DATA_HOT);
        int best = -1;
        double bestDistance = Double.MAX_VALUE;
        for (int i = 0; i < PLATES.size(); i++) {
            if ((hot & (1 << i)) == 0) {
                continue;
            }
            double d = platePos(i).distanceToSqr(at);
            if (d < bestDistance) {
                best = i;
                bestDistance = d;
            }
        }
        return best;
    }

    /** 鎧のおよその場所（左右の腕は胴の横の低い所、肩は高い所）。 */
    private Vec3 platePos(int index) {
        double side = index % 2 == 0 ? 1.0 : -1.0;          // 左（体の左は、向きの右手側から見て +）
        double height = index < 2 ? 0.5 : 0.85;
        double yaw = Math.toRadians(getYRot());
        double w = getBbWidth() * 0.55;
        double rx = Math.cos(yaw) * side * w;
        double rz = Math.sin(yaw) * side * w;
        return new Vec3(getX() + rx, getY() + getBbHeight() * height, getZ() + rz);
    }

    /** すべての鎧が冷えた：胸の扉が開き、炉心が見える。 */
    private void openCore(ServerLevel level) {
        EnemyDef.Skill plates = platesSkill();
        coreOpen = ticks(plates.param(phase() >= 3 ? "core_seconds_final" : "core_seconds", 8.0));
        twins = 0;
        lastCoreHitter = null;
        setFlag(FLAG_CORE, true);
        clearTelegraph();
        endStance();
        action = Action.STAGGER;
        timer = Math.min(coreOpen, ticks(plates.param("open_stagger", 2.0)));
        setBusy(timer + 2);
        playAction("core_open");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_DOOR_OPEN, SoundSource.HOSTILE, 2.0F, 0.4F);
        level.sendParticles(ParticleTypes.LAVA, getX(), getY() + getBbHeight() * 0.6, getZ(), 20, 0.6, 0.6, 0.6, 0.0);
        line("boss.amemaru.forgeheart.line.core");
        tipOnce("twin");
    }

    /** 炉心が閉じる（割れたか、時が過ぎた）。鎧はまた燃える。 */
    private void closeCore(ServerLevel level, boolean announceIt) {
        if (coreOpen <= 0 && entityData.get(DATA_HOT) == 0x0F) {
            return;
        }
        coreOpen = 0;
        twins = 0;
        lastCoreHitter = null;
        setFlag(FLAG_CORE, false);
        heatAll();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.HOSTILE, 2.0F, 0.5F);
        level.sendParticles(EMBER, getX(), getY() + getBbHeight() * 0.6, getZ(), 30, getBbWidth() * 0.4, getBbHeight() * 0.3,
                getBbWidth() * 0.4, 0.0);
        if (announceIt) {
            announce("boss.amemaru.forgeheart.plates_hot", ChatFormatting.GRAY);
        }
    }

    // ---------------------------------------------------------------- 双打

    /** 炉心が見えている間に打たれた：別の人が {@code twin_window} 秒以内に続けて打てば、双打（ひとりのときは同じ人でよい）。 */
    @Override
    public void onDamagedBy(@Nullable Entity attacker, double amount) {
        super.onDamagedBy(attacker, amount);
        if (coreOpen > 0 && attacker instanceof ServerPlayer player && inFront(player.position(), platesSkill().param("core_angle", 80.0))
                && level() instanceof ServerLevel level) {
            coreHit(level, player, level.getGameTime());
        }
    }

    /** 炉心を打った（自動テストからも）。 */
    public void coreHit(ServerLevel level, ServerPlayer player, long now) {
        if (coreOpen <= 0) {
            return;
        }
        int window = ticks(platesSkill().param("twin_window", 1.0));
        boolean solo = alone();
        if (lastCoreHitter != null && now - lastCoreHit <= window && (solo || !lastCoreHitter.equals(player.getUUID()))) {
            lastCoreHitter = null;
            twin(level);
            return;
        }
        lastCoreHitter = player.getUUID();
        lastCoreHit = now;
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + getBbHeight() * 0.6, getZ(), 6, 0.3, 0.3, 0.3, 0.1);
    }

    /** 双打がそろった。 */
    private void twin(ServerLevel level) {
        twins++;
        twinTotal++;
        int need = (int) Math.round(platesSkill().param(phase() >= 3 && !alone() ? "twin_final" : "twin_need", phase() >= 3 ? 2.0 : 1.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2.0F, 0.5F + 0.2F * twins);
        level.sendParticles(ParticleTypes.FLASH, getX(), getY() + getBbHeight() * 0.6, getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        impactFx("twin", TELEGRAPH_CIRCLE, position().add(0.0, getBbHeight() * 0.6, 0.0), 0.0F, 3.0F, 0.0F);
        if (twins < need) {
            announce("boss.amemaru.forgeheart.twin_more", ChatFormatting.GOLD, twins, need);
            return;
        }
        crack(level);
    }

    /** 炉心にひびが入った：よろめき、しばらく多く受ける（鎧は冷えたまま。ひびの間が過ぎると、扉が閉じて鎧はまた燃える）。 */
    private void crack(ServerLevel level) {
        EnemyDef.Skill plates = platesSkill();
        uncracked = 0;
        coreOpen = 0;
        setFlag(FLAG_CORE, false);
        cracked = ticks(plates.param("cracked_seconds", 10.0));
        setFlag(FLAG_CRACKED, true);
        clearTelegraph();
        endStance();
        if (action == Action.MELTDOWN) {
            setFlag(FLAG_MELTDOWN, false);
        }
        action = Action.STAGGER;
        timer = ticks(plates.param("stagger_seconds", 4.0));
        setBusy(timer + 4);
        playAction("skill_stagger");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2.0F, 0.4F);
        level.sendParticles(ParticleTypes.LAVA, getX(), getY() + getBbHeight() * 0.6, getZ(), 30, 0.8, 0.6, 0.8, 0.0);
        line("boss.amemaru.forgeheart.line.cracked");
        tipOnce("cracked");
    }

    /** 管理者・自動テスト：すべての鎧を冷やす（炉心が開く）。開いたら true。 */
    public boolean testOpen() {
        boolean any = false;
        while (coreOpen <= 0 && testCool()) {
            any = true;
        }
        return any || coreOpen > 0;
    }

    /** 管理者・自動テスト：双打が決まったことにする（炉心が開いていれば）。 */
    public boolean testTwin() {
        if (!(level() instanceof ServerLevel level) || coreOpen <= 0) {
            return false;
        }
        twin(level);
        return true;
    }

    /** 管理者・自動テスト：炉心の暴走の数えを、すぐに満たす。 */
    public void testUncracked(int ticks) {
        uncracked = ticks;
    }

    // ---------------------------------------------------------------- 冷却の弁とタンク

    private void fillTanks(ServerLevel level, int charges) {
        for (BlockPos pos : markBlocks(TANKS)) {
            if (level.isLoaded(pos)) {
                ForgeBlocks.CoolantTank.setCharges(level, pos, charges);
            }
        }
    }

    /** 冷却の弁を押さえた（ブロックの右クリック。押さえ続けると、4 tick ごとに届く）。 */
    public static void onValve(ServerLevel level, BlockPos pos, ServerPlayer player) {
        VALVE_HELD.put(pos.immutable(), new Object[]{player.getUUID(), level.getGameTime()});
    }

    /** 弁を押さえている人（今から {@code within} tick 以内）。 */
    @Nullable
    private static UUID holder(BlockPos pos, long now, int within) {
        Object[] held = VALVE_HELD.get(pos);
        if (held == null || now - (Long) held[1] > within) {
            return null;
        }
        return (UUID) held[0];
    }

    private void tickValves(ServerLevel level) {
        if (!tanksDrained) {
            return;
        }
        List<BlockPos> valves = markBlocks(VALVES);
        if (valves.isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        Set<UUID> holders = new HashSet<>();
        int heldCount = 0;
        for (BlockPos valve : valves) {
            UUID who = holder(valve, now, 10);
            if (who != null) {
                holders.add(who);
                heldCount++;
            }
        }
        boolean enough = alone() ? heldCount >= 1 : heldCount >= valves.size() && holders.size() >= valves.size();
        if (enough) {
            valveProgress++;
            if (valveProgress % 10 == 0) {
                for (BlockPos valve : valves) {
                    level.sendParticles(ParticleTypes.SPLASH, valve.getX() + 0.5, valve.getY() + 1.0, valve.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.1);
                }
                setStatus("valves", Math.max(0, (ticks(valvesSkill().param("seconds", 4.0)) - valveProgress + 19) / 20));
            }
            if (valveProgress >= ticks(valvesSkill().param("seconds", 4.0))) {
                fillTanks(level, 3);
                tanksDrained = false;
                valveProgress = 0;
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 2.0F, 0.6F);
                announce("boss.amemaru.forgeheart.tanks_full", ChatFormatting.AQUA);
            }
        } else if (valveProgress > 0 && now % 20 == 0) {
            valveProgress = Math.max(0, valveProgress - 10);
        }
    }

    // ---------------------------------------------------------------- 毎 tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive()) {
                int flags = entityData.get(DATA_FLAGS);
                if (random.nextInt(3) == 0) {
                    level().addParticle(ParticleTypes.LARGE_SMOKE, getRandomX(0.4), getY() + getBbHeight() * 1.02, getRandomZ(0.4), 0.0, 0.06,
                            0.0);
                }
                if ((flags & (FLAG_CORE | FLAG_MELTDOWN)) != 0 && random.nextInt(2) == 0) {
                    level().addParticle(ParticleTypes.LAVA, getRandomX(0.3), getY() + getBbHeight() * 0.6, getRandomZ(0.3), 0.0, 0.05, 0.0);
                }
                if ((flags & FLAG_CRACKED) != 0) {
                    level().addParticle(ParticleTypes.ELECTRIC_SPARK, getRandomX(0.3), getY() + getBbHeight() * 0.6, getRandomZ(0.3), 0.0, 0.05,
                            0.0);
                }
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || !isAlive() || isRemoved()) {
            return;
        }
        if (tickCount % 6 == 0 && hotPlates() > 0) {
            level.sendParticles(EMBER, getX(), getY() + getBbHeight() * 0.7, getZ(), 2, getBbWidth() * 0.35, 0.6, getBbWidth() * 0.35, 0.0);
        }
        BossRoom room = room();
        if (room == null || !room.fighting()) {
            if (action != Action.NONE) {
                action = Action.NONE;
                clearTelegraph();
            }
            return;
        }
        if (tickCount % 40 == 0) {
            tellFight();
        }
        tickValves(level);
        if (coreOpen > 0 && --coreOpen == 0) {
            closeCore(level, true);
        }
        if (cracked > 0 && --cracked == 0) {
            // ひびの間が過ぎた：胸の扉が閉じ、鎧はまた燃える
            setFlag(FLAG_CRACKED, false);
            closeCore(level, true);
        }
        if (tickCount % 10 == 0 && action != Action.MELTDOWN && !(action == Action.STAGGER && status().equals("open_meltdown"))) {
            if (coreOpen > 0) {
                setStatus("open_core", (coreOpen + 19) / 20);
            } else if (cracked > 0) {
                setStatus("open_cracked", (cracked + 19) / 20);
            } else if (tanksDrained) {
                setStatus("tanks_empty", 0);
            } else {
                setStatus("plates_" + hotPlates(), 0);
            }
        }
        if (coreOpen <= 0 && cracked <= 0 && action != Action.MELTDOWN) {
            uncracked++;
        }
        switch (action) {
            case NONE -> choose(level);
            case HAMMER -> tickHammer(level);
            case SWEEP -> tickSweep(level);
            case STOMP -> tickStomp(level);
            case SLAG -> tickSlag(level);
            case RHYTHM -> tickRhythm(level);
            case FLARE -> tickFlare(level);
            case MELTDOWN -> tickMeltdown(level);
            case STAGGER, RECOVER -> {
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
        // 炉心が長く割れない：炉心の暴走（しくじったときの一撃）
        if (coreOpen <= 0 && cracked <= 0 && uncracked >= ticks(meltdownSkill().param("limit", 80.0))) {
            startMeltdown(level);
            return;
        }
        if (phase() >= 2 && ready("rhythm") && coreOpen <= 0) {
            startRhythm(level);
            return;
        }
        if (phase() >= 3 && ready("flare")) {
            startFlare(level, players);
            return;
        }
        ServerPlayer top = topThreat();
        if (top == null || !players.contains(top)) {
            top = players.get(random.nextInt(players.size()));
        }
        double distance = top.distanceTo(this) - getBbWidth() / 2.0;
        List<Action> options = new ArrayList<>();
        if (ready("hammer") && distance <= hammerSkill().range()) {
            options.add(Action.HAMMER);
            options.add(Action.HAMMER);
        }
        if (ready("sweep") && distance <= sweepSkill().range()) {
            options.add(Action.SWEEP);
        }
        if (ready("stomp") && nearCount(players, stompSkill().range()) >= 1) {
            options.add(Action.STOMP);
        }
        if (ready("slag")) {
            options.add(Action.SLAG);
        }
        if (options.isEmpty()) {
            if (distance > hammerSkill().range() - 1.0) {
                getNavigation().moveTo(top, phase() >= 3 ? 1.15 : 1.0);
            }
            return;
        }
        getNavigation().stop();
        switch (options.get(random.nextInt(options.size()))) {
            case HAMMER -> startHammer(level, top);
            case SWEEP -> startSweep(level, top);
            case STOMP -> startStomp(level);
            case SLAG -> startSlag(level, players);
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

    // ---- 大槌（前の扇）

    private void startHammer(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill hammer = hammerSkill();
        action = Action.HAMMER;
        faceTowards(target.position());
        lockedYaw = getYRot();
        timer = Math.max(1, hammer.windupTicks());
        setBusy(timer + 8);
        playAction("skill_hammer");
        setTelegraph(TELEGRAPH_CONE, timer, lockedYaw, (float) (hammer.range() + getBbWidth() / 2.0), (float) hammer.param("angle", 90.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_PLACE, SoundSource.HOSTILE, 1.6F, 0.5F);
    }

    private void tickHammer(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0) {
            return;
        }
        impactFx("hammer");
        clearTelegraph();
        EnemyDef.Skill hammer = hammerSkill();
        double half = hammer.param("angle", 90.0) / 2.0;
        for (ServerPlayer player : targets(level)) {
            if (player.distanceTo(this) - getBbWidth() / 2.0 <= hammer.range() + 0.6 && inFront(player.position(), half)
                    && Math.abs(player.getY() - getY()) < 4.0) {
                EnemyCombat.strike(this, player, hammer.power(), null);
            }
        }
        Vec3 at = position().add(Vec3.directionFromRotation(0.0F, lockedYaw).scale(getBbWidth() / 2.0 + 2.0));
        level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.2, at.z, 8, 0.8, 0.1, 0.8, 0.0);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2.0F, 0.5F);
        startCooldown("hammer", cooldown(hammer));
        action = Action.RECOVER;
        timer = 8;
    }

    // ---- なぎ払い（広い扇。吹き飛ばす）

    private void startSweep(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill sweep = sweepSkill();
        action = Action.SWEEP;
        faceTowards(target.position());
        lockedYaw = getYRot();
        timer = Math.max(1, sweep.windupTicks());
        setBusy(timer + 10);
        playAction("skill_sweep");
        setTelegraph(TELEGRAPH_CONE, timer, lockedYaw, (float) (sweep.range() + getBbWidth() / 2.0), (float) sweep.param("angle", 200.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.HOSTILE, 1.4F, 0.6F);
    }

    private void tickSweep(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0) {
            return;
        }
        impactFx("sweep");
        clearTelegraph();
        EnemyDef.Skill sweep = sweepSkill();
        double half = sweep.param("angle", 200.0) / 2.0;
        for (ServerPlayer player : targets(level)) {
            if (player.distanceTo(this) - getBbWidth() / 2.0 <= sweep.range() + 0.6 && inFront(player.position(), half)
                    && Math.abs(player.getY() - getY()) < 4.0 && EnemyCombat.strike(this, player, sweep.power(), null)) {
                Vec3 away = player.position().subtract(position()).multiply(1.0, 0.0, 1.0);
                if (away.lengthSqr() > 1.0E-4) {
                    away = away.normalize().scale(sweep.param("push", 1.2));
                    player.push(away.x, 0.45, away.z);
                    player.hurtMarked = true;
                }
            }
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 2.0F, 0.5F);
        startCooldown("sweep", cooldown(sweep));
        action = Action.RECOVER;
        timer = 12;
    }

    // ---- 踏みつけ（まわりの円）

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
            }
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACKSTONE.defaultBlockState()), getX(), getY() + 0.2, getZ(), 80,
                radius * 0.5, 0.2, radius * 0.5, 0.2);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.8F, 0.5F);
        startCooldown("stomp", cooldown(stomp));
        action = Action.RECOVER;
        timer = 10;
    }

    // ---- 溶滓の雨（みんなの足もと）

    private void startSlag(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill slag = slagSkill();
        action = Action.SLAG;
        slagSpots.clear();
        timer = Math.max(10, slag.windupTicks());
        float radius = (float) slag.param("radius", 2.6);
        for (ServerPlayer player : players) {
            Vec3 at = player.position();
            slagSpots.add(at);
            GroundMarker.place(level, at, radius, timer);
        }
        setBusy(timer + 6);
        playAction("skill_slag");
        cue(level, Cue.AREA);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.LAVA_POP, SoundSource.HOSTILE, 2.0F, 0.5F);
    }

    private void tickSlag(ServerLevel level) {
        if (timer % 6 == 0) {
            for (Vec3 at : slagSpots) {
                level.sendParticles(ParticleTypes.FALLING_LAVA, at.x, at.y + 6.0, at.z, 4, 1.0, 0.2, 1.0, 0.0);
            }
        }
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill slag = slagSkill();
        double radius = slag.param("radius", 2.6) + 0.4;
        Set<UUID> struck = new HashSet<>();
        for (Vec3 spot : slagSpots) {
            impactFx("slag", TELEGRAPH_CIRCLE, spot, 0.0F, (float) radius, 0.0F);
            for (ServerPlayer player : targets(level)) {
                double dx = player.getX() - spot.x;
                double dz = player.getZ() - spot.z;
                if (dx * dx + dz * dz <= radius * radius && Math.abs(player.getY() - spot.y) < 3.0 && struck.add(player.getUUID())
                        && EnemyCombat.strike(this, player, slag.power(), null)) {
                    HeatService.addHeat(player, slag.param("heat", 10.0));
                }
            }
            level.sendParticles(ParticleTypes.LAVA, spot.x, spot.y + 0.4, spot.z, 14, radius * 0.4, 0.2, radius * 0.4, 0.0);
            level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.LAVA_EXTINGUISH, SoundSource.HOSTILE, 1.4F, 0.6F);
        }
        slagSpots.clear();
        startCooldown("slag", cooldown(slag));
        action = Action.RECOVER;
        timer = 8;
    }

    // ---- 大金床の律動（第2段階から。大金床から、拍ごとに衝撃の波。跳んでかわす）

    private Vec3 anvil() {
        List<Vec3> list = marks(ANVIL);
        return list.isEmpty() ? position() : list.get(0);
    }

    private void startRhythm(ServerLevel level) {
        EnemyDef.Skill rhythm = rhythmSkill();
        action = Action.RHYTHM;
        wave = 0;
        waveHit.clear();
        timer = Math.max(10, rhythm.windupTicks());
        setBusy(timer + ticks(rhythm.param("beat", 0.9)) * (int) Math.round(rhythm.param("waves", 3.0)) + 30);
        getNavigation().stop();
        playAction("skill_rhythm");
        cue(level, Cue.AREA);
        Vec3 at = anvil();
        GroundMarker.place(level, at, 3.0F, timer);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_USE, SoundSource.HOSTILE, 2.0F, 0.5F);
        tipOnce("rhythm");
        announce("boss.amemaru.forgeheart.rhythm_warn", ChatFormatting.GOLD);
    }

    private void tickRhythm(ServerLevel level) {
        getNavigation().stop();
        EnemyDef.Skill rhythm = rhythmSkill();
        Vec3 at = anvil();
        if (timer > 0) {
            timer--;
            return;
        }
        int beat = Math.max(4, ticks(rhythm.param("beat", 0.9)));
        int waves = (int) Math.round(rhythm.param("waves", 3.0));
        int travel = Math.max(10, ticks(rhythm.param("travel", 1.2)));
        int t = -timer;          // 拍0からの tick
        timer--;
        if (t % beat == 0 && t / beat < waves) {
            // 波が出る：大金床を打つ音と、衝撃の輪
            level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2.4F, 0.5F + 0.1F * (t / beat));
            impactFx("rhythm", TELEGRAPH_CIRCLE, at, 0.0F, (float) rhythm.range(), 0.0F);
            level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.5, at.z, 10, 0.6, 0.2, 0.6, 0.0);
        }
        // 走っている波（それぞれの拍から travel の間、半径が 1 → range に広がる。地面にいる人に、1回ずつ当たる）
        for (int k = 0; k < waves; k++) {
            int age = t - k * beat;
            if (age < 0 || age > travel) {
                continue;
            }
            double r = 1.0 + (rhythm.range() - 1.0) * age / (double) travel;
            for (ServerPlayer player : targets(level)) {
                double d = Math.hypot(player.getX() - at.x, player.getZ() - at.z);
                String key = player.getUUID() + "#" + k;
                if (Math.abs(d - r) <= rhythm.param("band", 1.2) && player.onGround() && Math.abs(player.getY() - at.y) < 2.5
                        && waveHit.add(UUID.nameUUIDFromBytes(key.getBytes(java.nio.charset.StandardCharsets.UTF_8)))) {
                    if (EnemyCombat.strike(this, player, rhythm.power(), null)) {
                        HeatService.addHeat(player, rhythm.param("heat", 6.0));
                        player.push(0.0, 0.3, 0.0);
                        player.hurtMarked = true;
                    }
                }
            }
            if (age % 2 == 0) {
                for (int a = 0; a < 24; a++) {
                    double ang = Math.PI * 2.0 * a / 24.0;
                    level.sendParticles(ParticleTypes.FLAME, at.x + Math.cos(ang) * r, at.y + 0.2, at.z + Math.sin(ang) * r, 1, 0.1, 0.0, 0.1, 0.0);
                }
            }
        }
        if (t >= (waves - 1) * beat + travel) {
            startCooldown("rhythm", cooldown(rhythm));
            waveHit.clear();
            action = Action.RECOVER;
            timer = 10;
        }
    }

    // ---- 炉の火柱（第3段階。北の双つの炉から、みんなへ向けて火の柱が走る）

    private void startFlare(ServerLevel level, List<ServerPlayer> players) {
        EnemyDef.Skill flare = flareSkill();
        action = Action.FLARE;
        slagSpots.clear();
        timer = Math.max(10, flare.windupTicks());
        float radius = (float) flare.param("radius", 2.2);
        for (ServerPlayer player : players) {
            Vec3 at = player.position();
            slagSpots.add(at);
            GroundMarker.place(level, at, radius, timer);
        }
        for (Vec3 furnace : marks(FURNACES)) {
            level.sendParticles(ParticleTypes.FLAME, furnace.x, furnace.y + 3.0, furnace.z, 40, 1.0, 1.0, 1.0, 0.05);
            level.playSound(null, furnace.x, furnace.y, furnace.z, SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 2.0F, 0.4F);
        }
        setBusy(timer + 6);
        playAction("skill_flare");
        cue(level, Cue.AREA);
    }

    private void tickFlare(ServerLevel level) {
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill flare = flareSkill();
        double radius = flare.param("radius", 2.2) + 0.4;
        Set<UUID> struck = new HashSet<>();
        for (Vec3 spot : slagSpots) {
            impactFx("flare", TELEGRAPH_CIRCLE, spot, 0.0F, (float) radius, 0.0F);
            for (ServerPlayer player : targets(level)) {
                double dx = player.getX() - spot.x;
                double dz = player.getZ() - spot.z;
                if (dx * dx + dz * dz <= radius * radius && Math.abs(player.getY() - spot.y) < 3.0 && struck.add(player.getUUID())
                        && EnemyCombat.strike(this, player, flare.power(), null)) {
                    HeatService.addHeat(player, flare.param("heat", 14.0));
                }
            }
            for (int y = 0; y < 6; y++) {
                level.sendParticles(ParticleTypes.FLAME, spot.x, spot.y + y, spot.z, 6, 0.4, 0.2, 0.4, 0.02);
            }
        }
        slagSpots.clear();
        startCooldown("flare", cooldown(flare));
        action = Action.RECOVER;
        timer = 8;
    }

    // ---- 炉心の暴走（しくじったときの一撃。崩せる構え）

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
        for (Vec3 tank : marks(TANKS)) {
            GroundMarker.place(level, tank, (float) meltdown.param("safe_radius", 3.0), timer, GroundMarker.KIND_SAFE);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BLAZE_AMBIENT, SoundSource.HOSTILE, 2.0F, 0.4F);
        line("boss.amemaru.forgeheart.line.meltdown");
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
            stopMeltdown(level);
            return;
        }
        if (--timer > 0 && result != STANCE_DONE) {
            return;
        }
        endStance();
        EnemyDef.Skill meltdown = meltdownSkill();
        double safe = meltdown.param("safe_radius", 3.0) + 0.4;
        List<Vec3> tanks = marks(TANKS);
        for (ServerPlayer player : targets(level)) {
            boolean sheltered = false;
            for (Vec3 tank : tanks) {
                double dx = player.getX() - tank.x;
                double dz = player.getZ() - tank.z;
                if (dx * dx + dz * dz <= safe * safe && Math.abs(player.getY() - tank.y) < 3.0) {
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
        uncracked = 0;
        setStatus("", 0);
        action = Action.RECOVER;
        timer = 30;
    }

    /** 炉心の暴走が止まった（構えを崩された）：しばらく膝をつく。 */
    private void stopMeltdown(ServerLevel level) {
        setFlag(FLAG_MELTDOWN, false);
        uncracked = 0;
        clearTelegraph();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 2.0F, 0.6F);
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + getBbHeight() * 0.7, getZ(), 40, getBbWidth() * 0.4, 0.6, getBbWidth() * 0.4, 0.05);
        announce("boss.amemaru.forgeheart.meltdown_broken", ChatFormatting.GREEN);
        action = Action.STAGGER;
        timer = ticks(meltdownSkill().param("open_seconds", 5.0));
        setBusy(timer + 4);
        playAction("skill_stagger");
        setStatus("open_meltdown", (timer + 19) / 20);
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
        switch (name) {
            case "cool" -> {
                return testCool();
            }
            case "open" -> {
                return testOpen();
            }
            case "twin" -> {
                return testTwin();
            }
            default -> {
            }
        }
        clearTelegraph();
        endStance();
        action = Action.NONE;
        clearBusy();
        switch (name) {
            case "hammer" -> startHammer(level, players.get(0));
            case "sweep" -> startSweep(level, players.get(0));
            case "stomp" -> startStomp(level);
            case "slag" -> startSlag(level, players);
            case "rhythm" -> startRhythm(level);
            case "flare" -> startFlare(level, players);
            case "meltdown" -> startMeltdown(level);
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public void die(net.minecraft.world.damagesource.DamageSource source) {
        if (level() instanceof ServerLevel level) {
            fillTanks(level, 3);
        }
        super.die(source);
    }
}
