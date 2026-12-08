package jp.amemaru.lostconnection.enemy.boss;

import jp.amemaru.lostconnection.combat.AfflictionService;
import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModBlocks;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.enemy.EnemyCombat;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.garden.WhiteBloom;
import jp.amemaru.lostconnection.entity.GroundMarker;
import jp.amemaru.lostconnection.tower.BossRoom;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.SoloTest;
import jp.amemaru.lostconnection.tower.garden.GardenBlocks;
import jp.amemaru.lostconnection.tower.garden.GardenService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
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
 * 17階のボス、庭守りの人形ハナモリ（12月6日。Phase 0-A 9章の17階「記憶の花を「剪定」して消そうとする。守るべき花を守りながら
 * 戦う」）【補完】。記憶の庭園の円庭を守る、背の高い陶器の人形。つばの広い帽子に花を挿し、大きな剪定鋏を持つ。円庭のまわりの
 * 6本の守りの花（階の定義の {@code boss_marks.flowers}。{@link GardenBlocks.GuardFlower}）を、ひとつずつ剪定しようとする。
 *
 * <ul>
 *   <li>刈りこみ（{@code snip}。通常攻撃。前の扇。受け流せる。第2段階からは二度刈る）・大刈り（{@code mow}。強攻撃。前の広い扇）・
 *       生け垣（{@code hedge}。範囲：まわりの輪〈{@code inner} から {@code range}〉。輪の内か外へ）・蔓の縛め（{@code vine}。縛る：
 *       ひとりを縫い止める。清め・仲間がそばでしゃがむ・時間でほどける）・追い鋏（{@code throw}。条件：{@code far} より遠くに
 *       {@code seconds} 秒いる人へ、鋏を投げる。行きと帰りの線）</li>
 *   <li><b>剪定</b>（{@code prune}。固有のギミック）：守りの花のそばへ跳び、花のまわりに円の印。予兆のあいだ崩せる構え（高い鈴。
 *       よろめかせるか、決まった量を削ると止まり、{@code stagger} 秒ひざをつく）。予兆が終わったとき、円の中にだれかが立っていれば、
 *       花は守られる（円の中の人で一撃を分けて受ける）。だれもいなければ、花は刈られ、白い風（{@code wither}。花のまわりの人に強い一撃・
 *       円庭の全員にロスト状態「忘却」。いちばん強い一撃）。ハナモリは少し癒え、鋏が研がれる（与えるダメージ +{@code edge}。3つまで）</li>
 *   <li>刈られた花は、そばで助け合い（回復・蘇生・連携技・結び直し・縛めをほどく）が起きると、また咲く（刈られて {@code regrow} 秒の
 *       あとから。記憶の庭園の助け合いの花と同じ答え）。咲いている守りの花のそばの人は、受けるダメージが少し減る（記憶の加護）</li>
 *   <li>第2段階（65〜30%）：花嵐（段階の変わり目。まわりの人を外へ押す）のあと、帽子の花が満開になる（状態が変わる：刈りこみが二度・
 *       技の間が短い）。二つ刈り（{@code twin}。判断：向かい合う2本の花を同時に剪定する。分かれて両方を守るか、1本を選ぶか、構えを
 *       崩すか）・白い種まき（{@code seeds}。白い花の魔物を呼ぶ。白い花が咲いている間は、剪定の予兆が短い）</li>
 *   <li>第3段階（30%〜）：帽子の花が白く枯れる。刈られた花の切り株から、白い吐息（{@code stumps}。前の段階の選び方が残る）。
 *       最後の剪定（{@code final}：残った花をすべて同時に剪定する。構えを崩すか、花ごとにだれかが立つ。花がひとつもなければ、円庭の
 *       全員に白い風）</li>
 *   <li>ひとりのときは、円と予兆が長く、二つ刈りは1本、最後の剪定は2本まで、白い風は弱い</li>
 * </ul>
 */
public class Hanamori extends AmemaruBoss implements GardenService.HelpListener {
    public static final List<String> SKILLS = List.of("snip", "mow", "hedge", "vine", "throw", "prune", "twin", "seeds", "storm", "final");
    /** 管理者のコマンドの確かめ用（守りの花をひとつ刈る・すべて咲かせ直す）。 */
    public static final List<String> CHECKS = List.of("cut", "regrow");
    /** 守りの花の場所の組の名前（階の定義の boss_marks）。 */
    public static final String FLOWERS = "flowers";
    private static final EntityDataAccessor<Byte> DATA_FLAGS = SynchedEntityData.defineId(Hanamori.class, EntityDataSerializers.BYTE);
    private static final int FLAG_CROWN = 1;
    private static final int FLAG_WITHER = 2;
    private static final DustParticleOptions PINK = new DustParticleOptions(new Vector3f(1.0F, 0.72F, 0.84F), 1.2F);
    private static final DustParticleOptions LEAF = new DustParticleOptions(new Vector3f(0.55F, 0.8F, 0.48F), 1.0F);

    private enum Action { NONE, SNIP, MOW, HEDGE, VINE, THROW, PRUNE, SEEDS, STORM, STAGGER, RECOVER }

    private Action action = Action.NONE;
    private int timer;
    private float lockedYaw;
    @Nullable
    private Vec3 aim;
    /** 二度目の刈りこみ（第2段階から）。 */
    private int followUp;
    /** 剪定している花（並びの番号）。 */
    private final List<Integer> pruning = new ArrayList<>();
    /** 剪定の種類（prune・twin・final）。 */
    private String pruneKind = "prune";
    /** 花が刈られた tick（並びの番号 → tick）。 */
    private final Map<Integer, Long> cutAt = new HashMap<>();
    /** 鋏の研ぎ（刈った数。3まで）。 */
    private int edge;
    private int cutCount;
    private int savedCount;
    private int brokenCount;
    private int regrown;
    /** 遠くにいる人の秒（人 → tick）。 */
    private final Map<UUID, Integer> farTicks = new HashMap<>();
    @Nullable
    private UUID throwTarget;
    private int nextFinal;
    private int nextStumps;
    private final Set<String> tips = new HashSet<>();
    /** 自動テストで、戦っている人とみなす人たち。 */
    @Nullable
    private List<ServerPlayer> testTargets;
    /** 自動テストで、守りの花とみなす所（世界の位置）。 */
    @Nullable
    private List<BlockPos> testFlowers;
    private boolean listening;

    public Hanamori(EntityType<? extends Hanamori> type, Level level) {
        super(type, level, BossEvent.BossBarColor.PINK);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_FLAGS, (byte) 0);
    }

    @Override
    public String assetName() {
        return "hanamori";
    }

    @Override
    protected String[] actionNames() {
        return new String[]{"skill_snip", "skill_mow", "skill_hedge", "skill_vine", "skill_throw", "skill_prune", "skill_twin", "skill_seeds",
                "skill_storm", "skill_final", "stagger", "rise"};
    }

    private boolean flag(int f) {
        return (entityData.get(DATA_FLAGS) & f) != 0;
    }

    private void setFlag(int f, boolean on) {
        byte b = entityData.get(DATA_FLAGS);
        entityData.set(DATA_FLAGS, (byte) (on ? b | f : b & ~f));
    }

    /** 帽子の花が満開か（第2段階）。 */
    public boolean crowned() {
        return flag(FLAG_CROWN);
    }

    /** 帽子の花が白く枯れたか（第3段階）。 */
    public boolean withered() {
        return flag(FLAG_WITHER);
    }

    @Override
    public Map<String, Boolean> boneToggles() {
        return Map.of("crown", crowned() && !withered(), "crown_white", withered(), "hat_buds", !crowned() && !withered());
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    public int edge() {
        return edge;
    }

    public int cutCount() {
        return cutCount;
    }

    public int savedCount() {
        return savedCount;
    }

    public int brokenCount() {
        return brokenCount;
    }

    public int regrown() {
        return regrown;
    }

    /** 今剪定している花（並びの番号。自動テスト）。 */
    public List<Integer> pruning() {
        return List.copyOf(pruning);
    }

    // ---------------------------------------------------------------- 技の数値

    private EnemyDef.Skill skill(String name, double power, double windup, double cooldown, double range) {
        EnemyDef def = def();
        return def == null ? new EnemyDef.Skill(power, windup, cooldown, range, Map.of()) : def.skill(name, power, windup, cooldown, range);
    }

    private EnemyDef.Skill snipSkill() {
        return skill("snip", 1.1, 0.9, 3.0, 5.5);
    }

    private EnemyDef.Skill mowSkill() {
        return skill("mow", 1.6, 1.6, 10.0, 7.5);
    }

    private EnemyDef.Skill hedgeSkill() {
        return skill("hedge", 1.4, 1.8, 16.0, 14.0);
    }

    private EnemyDef.Skill vineSkill() {
        return skill("vine", 0.6, 1.2, 18.0, 24.0);
    }

    private EnemyDef.Skill throwSkill() {
        return skill("throw", 1.3, 1.2, 12.0, 40.0);
    }

    EnemyDef.Skill pruneSkill() {
        return skill("prune", 1.2, 3.5, 26.0, 3.5);
    }

    private EnemyDef.Skill twinSkill() {
        return skill("twin", 1.2, 4.5, 34.0, 3.5);
    }

    private EnemyDef.Skill seedsSkill() {
        return skill("seeds", 0.0, 1.4, 30.0, 0.0);
    }

    private EnemyDef.Skill stormSkill() {
        return skill("storm", 0.8, 1.6, 0.0, 10.0);
    }

    private EnemyDef.Skill finalSkill() {
        return skill("final", 1.2, 6.0, 40.0, 3.5);
    }

    EnemyDef.Skill witherSkill() {
        return skill("wither", 2.6, 0.0, 0.0, 12.0);
    }

    private int ticks(double seconds) {
        return (int) Math.round(seconds * 20.0);
    }

    private int cooldown(EnemyDef.Skill skill) {
        double scale = phase() >= 3 ? 0.8 : phase() == 2 ? 0.85 : 1.0;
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

    /** 自動テスト：部屋のないときに、戦っている人とみなす人たち（null で戻す）。 */
    public void testTargets(@Nullable List<ServerPlayer> players) {
        testTargets = players == null ? null : List.copyOf(players);
    }

    /** 自動テスト：部屋のないときに、守りの花とみなす所（世界の位置。null で戻す）。 */
    public void testFlowers(@Nullable List<BlockPos> flowers) {
        testFlowers = flowers == null ? null : List.copyOf(flowers);
    }

    private Vec3 center() {
        BossRoom room = room();
        return room == null ? position() : room.arenaCenter();
    }

    private double arenaRadius() {
        BossRoom room = room();
        return room == null ? 24.0 : room.def().arenaRadius();
    }

    /** 守りの花の所（世界の位置。並びは boss_marks.flowers）。 */
    public List<BlockPos> flowers() {
        BossRoom room = room();
        if (room == null) {
            return testFlowers == null ? List.of() : testFlowers;
        }
        FloorDef def = room.floor();
        List<BlockPos> list = new ArrayList<>();
        for (BlockPos p : def.features().bossMarks(FLOWERS)) {
            list.add(def.world(p));
        }
        return list;
    }

    /** その花が刈られているか。 */
    public boolean isCut(int index) {
        List<BlockPos> list = flowers();
        if (index < 0 || index >= list.size() || !(level() instanceof ServerLevel level)) {
            return false;
        }
        BlockState state = level.getBlockState(list.get(index));
        return state.is(ModBlocks.GUARD_FLOWER.get()) && state.getValue(GardenBlocks.CUT);
    }

    /** 咲いている守りの花（並びの番号）。 */
    public List<Integer> standing() {
        List<Integer> out = new ArrayList<>();
        List<BlockPos> list = flowers();
        for (int i = 0; i < list.size(); i++) {
            if (!isCut(i)) {
                out.add(i);
            }
        }
        return out;
    }

    private void setCut(ServerLevel level, int index, boolean cut) {
        List<BlockPos> list = flowers();
        if (index < 0 || index >= list.size()) {
            return;
        }
        BlockPos at = list.get(index);
        if (!level.isLoaded(at)) {
            return;
        }
        BlockState state = level.getBlockState(at);
        if (state.is(ModBlocks.GUARD_FLOWER.get())) {
            if (state.getValue(GardenBlocks.CUT) != cut) {
                level.setBlock(at, state.setValue(GardenBlocks.CUT, cut), Block.UPDATE_ALL);
            }
        } else if (state.isAir() || state.canBeReplaced()) {
            level.setBlock(at, ModBlocks.GUARD_FLOWER.get().defaultBlockState().setValue(GardenBlocks.CUT, cut), Block.UPDATE_ALL);
        }
        if (cut) {
            cutAt.put(index, level.getGameTime());
        } else {
            cutAt.remove(index);
        }
    }

    /** 守りの花をすべて咲かせ直す（戦いの始まり・終わり）。 */
    public void regrowAll(ServerLevel level) {
        List<BlockPos> list = flowers();
        for (int i = 0; i < list.size(); i++) {
            setCut(level, i, false);
        }
        cutAt.clear();
    }

    private void tipOnce(String key) {
        if (tips.add(key)) {
            tip("boss.amemaru.hanamori.tip." + key);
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

    /**
     * 人を打つ（鋏の研ぎで強く・咲いている守りの花のそば〈{@code refuge} ブロック〉の人は記憶の加護で弱く）。打ったら true。
     */
    private boolean strike(ServerLevel level, ServerPlayer p, double power) {
        double m = 1.0 + edge * pruneSkill().param("edge", 0.08);
        double refuge = pruneSkill().param("refuge", 4.0);
        List<BlockPos> list = flowers();
        for (int i = 0; i < list.size(); i++) {
            if (!isCut(i) && Vec3.atBottomCenterOf(list.get(i)).distanceToSqr(p.position()) <= refuge * refuge) {
                m *= 1.0 - pruneSkill().param("ward", 0.1);
                break;
            }
        }
        return EnemyCombat.strike(this, p, power * m, null);
    }

    // ---------------------------------------------------------------- 段階

    @Override
    protected int phaseFor(double ratio) {
        if (ratio <= 0.3) {
            return 3;
        }
        return ratio <= 0.65 ? 2 : 1;
    }

    @Override
    public void onFightStarted(ServerLevel level, List<ServerPlayer> participants) {
        tips.clear();
        clearState();
        edge = 0;
        cutCount = 0;
        savedCount = 0;
        brokenCount = 0;
        regrown = 0;
        farTicks.clear();
        setFlag(FLAG_CROWN | FLAG_WITHER, false);
        regrowAll(level);
        listen();
        startCooldown("mow", ticks(mowSkill().param("first", 5.0)));
        startCooldown("hedge", ticks(hedgeSkill().param("first", 9.0)));
        startCooldown("vine", ticks(vineSkill().param("first", 14.0)));
        startCooldown("prune", ticks(pruneSkill().param("first", 12.0)));
        line("boss.amemaru.hanamori.line.start");
        tipOnce("prune");
    }

    private void listen() {
        if (!listening) {
            GardenService.listen(GardenService.FLOOR, this);
            listening = true;
        }
    }

    private void unlisten() {
        if (listening) {
            GardenService.unlisten(GardenService.FLOOR, this);
            listening = false;
        }
    }

    @Override
    protected void onPhaseChanged(ServerLevel level, int from, int to) {
        if (to <= from) {
            return;
        }
        if (to == 2) {
            line("boss.amemaru.hanamori.line.phase2");
            clearTelegraph();
            endStance();
            pruning.clear();
            startStorm(level);
            tipOnce("twin");
            startCooldown("twin", ticks(twinSkill().param("first", 10.0)));
            startCooldown("seeds", ticks(seedsSkill().param("first", 15.0)));
        } else {
            line("boss.amemaru.hanamori.line.phase3");
            setFlag(FLAG_WITHER, true);
            tipOnce("final");
            nextFinal = ticks(finalSkill().param("first", 6.0));
            nextStumps = ticks(6.0);
            level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 2.0, getZ(), 120, 2.0, 2.0, 2.0, 0.05);
        }
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, getX(), getY() + 2.0, getZ(), 80, 2.0, 2.0, 2.0, 0.1);
    }

    private void clearState() {
        endStance();
        action = Action.NONE;
        timer = 0;
        aim = null;
        followUp = 0;
        pruning.clear();
        throwTarget = null;
        clearTelegraph();
    }

    @Override
    public void resetFight() {
        super.resetFight();
        clearState();
        setStatus("", 0);
        setFlag(FLAG_CROWN | FLAG_WITHER, false);
        edge = 0;
        if (level() instanceof ServerLevel level) {
            regrowAll(level);
            discardSeeds(level);
        }
        unlisten();
    }

    @Override
    public void onVictory(ServerLevel level, List<ServerPlayer> winners, boolean first) {
        line("boss.amemaru.hanamori.line.defeat");
        regrowAll(level);
        discardSeeds(level);
        unlisten();
        // 隠し称号「白い花を摘まなかった人」（はじめて倒した人のうち、白い花に一度も触れていない人）
        GardenService.onBossDefeated(winners);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        unlisten();
        super.remove(reason);
    }

    /** 崩れている間は、多く受ける。 */
    @Override
    public double damageTakenMultiplier(@Nullable Entity attacker) {
        return action == Action.STAGGER ? pruneSkill().param("stagger_taken", 1.3) : 1.0;
    }

    // ---------------------------------------------------------------- 助け合いで、刈られた花がまた咲く

    @Override
    public boolean onHelp(ServerLevel level, Vec3 at, ServerPlayer helper, ServerPlayer helped) {
        BossRoom room = room();
        boolean fighting = room != null && room.fighting() || room == null && testTargets != null;
        if (!fighting || !isAlive()) {
            return false;
        }
        double near = pruneSkill().param("regrow_range", 8.0);
        long now = level.getGameTime();
        int wait = ticks(pruneSkill().param("regrow", 15.0));
        List<BlockPos> list = flowers();
        int best = -1;
        double bestD = near * near;
        for (int i = 0; i < list.size(); i++) {
            if (!isCut(i) || pruning.contains(i)) {
                continue;
            }
            Long when = cutAt.get(i);
            if (when != null && now - when < wait) {
                continue;
            }
            double d = Vec3.atBottomCenterOf(list.get(i)).distanceToSqr(at);
            if (d <= bestD) {
                bestD = d;
                best = i;
            }
        }
        if (best < 0) {
            return false;
        }
        setCut(level, best, false);
        regrown++;
        Vec3 c = Vec3.atBottomCenterOf(list.get(best));
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, c.x, c.y + 1.0, c.z, 40, 0.6, 0.8, 0.6, 0.04);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.BONE_MEAL_USE, SoundSource.BLOCKS, 1.6F, 1.0F);
        announce("boss.amemaru.hanamori.regrown", ChatFormatting.LIGHT_PURPLE, helper.getDisplayName(), helped.getDisplayName());
        tipOnce("regrow");
        return true;
    }

    // ---------------------------------------------------------------- 毎 tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isAlive() && random.nextInt(3) == 0) {
                level().addParticle(withered() ? ParticleTypes.WHITE_ASH : ParticleTypes.CHERRY_LEAVES, getRandomX(1.2),
                        getY() + getBbHeight() * (0.6 + random.nextDouble() * 0.4), getRandomZ(1.2), 0.0, -0.02, 0.0);
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || !isAlive() || isRemoved()) {
            return;
        }
        BossRoom room = room();
        boolean fighting = room != null && room.fighting() || room == null && testTargets != null;
        if (!fighting) {
            if (action != Action.NONE) {
                clearState();
            }
            return;
        }
        listen();
        if (tickCount % 20 == 0) {
            tickFar(level);
        }
        if (phase() >= 3) {
            tickStumps(level);
        }
        if (tickCount % 10 == 0 && action != Action.PRUNE) {
            if (action == Action.STAGGER) {
                setStatus("stagger", (timer + 19) / 20);
            } else {
                setStatus(edge > 0 ? "edge" : "watch", edge);
            }
        }
        switch (action) {
            case NONE -> choose(level);
            case SNIP -> tickSnip(level);
            case MOW -> tickMow(level);
            case HEDGE -> tickHedge(level);
            case VINE -> tickVine(level);
            case THROW -> tickThrow(level);
            case PRUNE -> tickPrune(level);
            case SEEDS -> tickSeeds(level);
            case STORM -> tickStorm(level);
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

    /** 遠くにいる人の秒を数える（追い鋏の条件）。 */
    private void tickFar(ServerLevel level) {
        double far = throwSkill().param("far", 18.0);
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

    /** 第3段階：刈られた花の切り株から、白い吐息（まわりの人に「忘却」）。 */
    private void tickStumps(ServerLevel level) {
        if (--nextStumps > 0) {
            return;
        }
        nextStumps = ticks(pruneSkill().param("stumps", 6.0));
        List<BlockPos> list = flowers();
        double r = 3.5;
        for (int i = 0; i < list.size(); i++) {
            if (!isCut(i)) {
                continue;
            }
            Vec3 c = Vec3.atBottomCenterOf(list.get(i));
            level.sendParticles(ParticleTypes.WHITE_ASH, c.x, c.y + 0.6, c.z, 30, r * 0.4, 0.4, r * 0.4, 0.01);
            for (ServerPlayer p : targets(level)) {
                if (p.position().distanceToSqr(c) <= r * r) {
                    LostService.inflictOblivion(p, p.getRandom().nextInt(LostService.SKILL_SLOTS), ticks(4.0));
                }
            }
        }
    }

    private void choose(ServerLevel level) {
        if (isBusy()) {
            return;
        }
        List<ServerPlayer> players = targets(level);
        if (players.isEmpty()) {
            return;
        }
        // 第3段階：最後の剪定
        if (phase() >= 3 && --nextFinal <= 0) {
            nextFinal = cooldown(finalSkill());
            startFinal(level);
            return;
        }
        if (phase() >= 2 && ready("seeds")) {
            startSeeds(level);
            return;
        }
        if (phase() >= 2 && ready("twin") && !alone() && standing().size() >= 2) {
            startTwin(level);
            return;
        }
        if (ready("prune") && !standing().isEmpty() && (phase() < 2 || alone() || standing().size() < 2 || !ready("twin"))) {
            startPrune(level);
            return;
        }
        // 追い鋏（遠くに居つづける人）
        if (ready("throw")) {
            int need = ticks(throwSkill().param("seconds", 8.0));
            for (ServerPlayer p : players) {
                if (farTicks.getOrDefault(p.getUUID(), 0) >= need) {
                    farTicks.remove(p.getUUID());
                    startThrow(level, p);
                    return;
                }
            }
        }
        if (ready("vine")) {
            startVine(level, players.get(random.nextInt(players.size())));
            return;
        }
        ServerPlayer top = topThreat();
        if (top == null || !players.contains(top)) {
            top = players.get(random.nextInt(players.size()));
        }
        double distance = top.distanceTo(this) - getBbWidth() / 2.0;
        if (ready("hedge") && distance <= hedgeSkill().range() + 4.0) {
            startHedge(level);
            return;
        }
        List<Action> options = new ArrayList<>();
        if (ready("snip") && distance <= snipSkill().range()) {
            options.add(Action.SNIP);
            options.add(Action.SNIP);
        }
        if (ready("mow") && distance <= mowSkill().range() + 1.0) {
            options.add(Action.MOW);
        }
        if (options.isEmpty()) {
            if (distance > snipSkill().range() - 1.0) {
                getNavigation().moveTo(top, phase() >= 3 ? 1.15 : 1.0);
            }
            return;
        }
        getNavigation().stop();
        if (options.get(random.nextInt(options.size())) == Action.MOW) {
            startMow(level, top);
        } else {
            startSnip(level, top);
        }
    }

    private void hitCone(ServerLevel level, EnemyDef.Skill s, double angle, String skill) {
        impactFx(skill);
        double half = angle / 2.0;
        for (ServerPlayer player : targets(level)) {
            if (player.distanceTo(this) - getBbWidth() / 2.0 <= s.range() + 0.6 && inFront(player.position(), half)
                    && Math.abs(player.getY() - getY()) < 4.0) {
                strike(level, player, s.power());
            }
        }
    }

    // ---- 刈りこみ（通常攻撃。第2段階からは二度）

    private void startSnip(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill s = snipSkill();
        action = Action.SNIP;
        faceTowards(target.position());
        lockedYaw = getYRot();
        timer = Math.max(1, s.windupTicks());
        followUp = crowned() ? 1 : 0;
        setBusy(timer + 8 + followUp * 10);
        playAction("skill_snip");
        setTelegraph(TELEGRAPH_CONE, timer, lockedYaw, (float) (s.range() + getBbWidth() / 2.0), (float) s.param("angle", 70.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.HOSTILE, 1.6F, 0.8F);
    }

    private void tickSnip(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = snipSkill();
        clearTelegraph();
        hitCone(level, s, s.param("angle", 70.0), "snip");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.HOSTILE, 2.0F, 0.6F);
        if (followUp > 0) {
            // 満開の間は、もう一度刈る（少し向きを直す）
            followUp--;
            ServerPlayer top = topThreat();
            if (top != null) {
                faceTowards(top.position());
                lockedYaw = getYRot();
            }
            timer = 10;
            setTelegraph(TELEGRAPH_CONE, timer, lockedYaw, (float) (s.range() + getBbWidth() / 2.0), (float) s.param("angle", 70.0));
            playAction("skill_snip");
            return;
        }
        startCooldown("snip", cooldown(s));
        action = Action.RECOVER;
        timer = 6;
    }

    // ---- 大刈り（強攻撃）

    private void startMow(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill s = mowSkill();
        action = Action.MOW;
        faceTowards(target.position());
        lockedYaw = getYRot();
        timer = Math.max(1, s.windupTicks());
        setBusy(timer + 10);
        playAction("skill_mow");
        setTelegraph(TELEGRAPH_CONE, timer, lockedYaw, (float) (s.range() + getBbWidth() / 2.0), (float) s.param("angle", 200.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.6F, 0.5F);
    }

    private void tickMow(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = mowSkill();
        clearTelegraph();
        hitCone(level, s, s.param("angle", 200.0), "mow");
        level.sendParticles(LEAF, getX(), getY() + 1.2, getZ(), 60, s.range() * 0.4, 0.3, s.range() * 0.4, 0.0);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 2.0F, 0.4F);
        startCooldown("mow", cooldown(s));
        action = Action.RECOVER;
        timer = 10;
    }

    // ---- 生け垣（範囲：まわりの輪）

    private void startHedge(ServerLevel level) {
        EnemyDef.Skill s = hedgeSkill();
        action = Action.HEDGE;
        timer = Math.max(16, s.windupTicks());
        setBusy(timer + 10);
        getNavigation().stop();
        playAction("skill_hedge");
        double inner = s.param("inner", 6.0) + getBbWidth() / 2.0;
        double outer = s.range() + getBbWidth() / 2.0;
        GroundMarker.place(level, position(), (float) outer, timer);
        GroundMarker.place(level, position(), (float) inner, timer, GroundMarker.KIND_SAFE);
        cue(level, Cue.AREA);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ROOTED_DIRT_PLACE, SoundSource.HOSTILE, 2.0F, 0.5F);
        tipOnce("hedge");
    }

    private void tickHedge(ServerLevel level) {
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = hedgeSkill();
        double inner = s.param("inner", 6.0) + getBbWidth() / 2.0;
        double outer = s.range() + getBbWidth() / 2.0;
        impactFx("hedge", TELEGRAPH_CIRCLE, position(), getYRot(), (float) outer, (float) inner);
        for (ServerPlayer p : targets(level)) {
            double dx = p.getX() - getX();
            double dz = p.getZ() - getZ();
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d >= inner - 0.3 && d <= outer + 0.4 && Math.abs(p.getY() - getY()) < 4.0) {
                strike(level, p, s.power());
            }
        }
        for (int k = 0; k < 48; k++) {
            double a = Math.PI * 2.0 * k / 48.0;
            double r = (inner + outer) / 2.0;
            level.sendParticles(LEAF, getX() + Math.cos(a) * r, getY() + 0.6, getZ() + Math.sin(a) * r, 3, 0.6, 0.4, 0.6, 0.0);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
        startCooldown("hedge", cooldown(s));
        action = Action.RECOVER;
        timer = 10;
    }

    // ---- 蔓の縛め（縛る）

    private void startVine(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill s = vineSkill();
        action = Action.VINE;
        aim = target.position();
        faceTowards(aim);
        lockedYaw = getYRot();
        timer = Math.max(10, s.windupTicks());
        setBusy(timer + 6);
        playAction("skill_vine");
        GroundMarker.place(level, aim, (float) s.param("radius", 1.8), timer);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ROOTED_DIRT_PLACE, SoundSource.HOSTILE, 1.6F, 0.8F);
    }

    private void tickVine(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0 || aim == null) {
            return;
        }
        EnemyDef.Skill s = vineSkill();
        Vec3 at = aim;
        aim = null;
        double r = s.param("radius", 1.8) + 0.4;
        int t = ticks(s.param("seconds", 6.0) * (alone() ? s.param("solo", 0.5) : 1.0));
        for (ServerPlayer p : targets(level)) {
            double dx = p.getX() - at.x;
            double dz = p.getZ() - at.z;
            if (dx * dx + dz * dz <= r * r && Math.abs(p.getY() - at.y) < 3.0) {
                strike(level, p, s.power());
                AfflictionService.root(p, t, this);
                tipOnce("vine");
            }
        }
        level.sendParticles(LEAF, at.x, at.y + 0.6, at.z, 40, r * 0.4, 0.5, r * 0.4, 0.02);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.6F, 0.6F);
        startCooldown("vine", cooldown(s));
        action = Action.RECOVER;
        timer = 8;
    }

    /** 蔓の縛め：縫い止められた人のそばで、仲間がしゃがむと、ほどける（記憶の庭園では、記憶の花が咲く）。 */
    private void tickVineFree(ServerLevel level) {
        List<ServerPlayer> players = targets(level);
        for (ServerPlayer bound : players) {
            if (!bound.hasEffect(ModEffects.ROOTED.get())) {
                continue;
            }
            for (ServerPlayer helper : players) {
                if (allyFrees(bound, helper, 2.5)) {
                    bound.removeEffect(ModEffects.ROOTED.get());
                    level.sendParticles(ParticleTypes.CHERRY_LEAVES, bound.getX(), bound.getY() + 1.0, bound.getZ(), 16, 0.4, 0.5, 0.4, 0.04);
                    bound.displayClientMessage(Component.translatable("boss.amemaru.hanamori.freed").withStyle(ChatFormatting.AQUA), true);
                    GardenService.onHelp(helper, bound, GardenService.FREE);
                    break;
                }
            }
        }
    }

    @Override
    public void baseTick() {
        super.baseTick();
        if (!level().isClientSide() && level() instanceof ServerLevel level && tickCount % 10 == 0 && isAlive()) {
            tickVineFree(level);
        }
    }

    // ---- 追い鋏（条件：遠くに居つづける人へ）

    private void startThrow(ServerLevel level, ServerPlayer target) {
        EnemyDef.Skill s = throwSkill();
        action = Action.THROW;
        throwTarget = target.getUUID();
        faceTowards(target.position());
        lockedYaw = getYRot();
        aim = target.position();
        timer = Math.max(16, s.windupTicks());
        followUp = 1;
        setBusy(timer + 20);
        getNavigation().stop();
        playAction("skill_throw");
        double length = Math.min(s.range(), aim.distanceTo(position()) + 4.0);
        GroundMarker.placeLane(level, position(), lockedYaw, (float) length, (float) s.param("width", 2.0), timer + 10);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_THROW, SoundSource.HOSTILE, 1.6F, 0.7F);
        tipOnce("throw");
    }

    private void tickThrow(ServerLevel level) {
        setYRot(lockedYaw);
        setYBodyRot(lockedYaw);
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = throwSkill();
        double length = aim == null ? 20.0 : Math.min(s.range(), aim.distanceTo(position()) + 4.0);
        Vec3 dir = Vec3.directionFromRotation(0.0F, lockedYaw);
        double half = s.param("width", 2.0) / 2.0 + 0.4;
        impactFx("throw", TELEGRAPH_LINE, position(), lockedYaw, (float) length, (float) s.param("width", 2.0));
        for (ServerPlayer p : targets(level)) {
            Vec3 rel = p.position().subtract(position());
            double along = rel.x * dir.x + rel.z * dir.z;
            double side = Math.abs(rel.x * dir.z - rel.z * dir.x);
            if (along >= 0.0 && along <= length && side <= half && Math.abs(p.getY() - getY()) < 4.0) {
                strike(level, p, s.power());
            }
        }
        for (int k = 2; k < (int) length; k += 2) {
            Vec3 p = position().add(dir.scale(k));
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y + 1.2, p.z, 1, 0.1, 0.1, 0.1, 0.0);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_RETURN, SoundSource.HOSTILE, 1.6F, 0.8F);
        if (followUp > 0) {
            // 鋏が戻ってくる（同じ線をもう一度）
            followUp--;
            timer = 10;
            return;
        }
        throwTarget = null;
        startCooldown("throw", cooldown(s));
        action = Action.RECOVER;
        timer = 8;
    }

    // ---- 剪定（固有のギミック）・二つ刈り（判断）・最後の剪定

    /** 剪定を始める（守りの花をひとつ。自動テストからも）。始めたら true。 */
    public boolean startPrune(ServerLevel level) {
        List<Integer> left = standing();
        if (left.isEmpty()) {
            return false;
        }
        // 戦っている人からいちばん遠い花（守りに走らせる）か、ランダム
        int pick = left.get(random.nextInt(left.size()));
        return beginPrune(level, List.of(pick), "prune", pruneSkill());
    }

    /** 二つ刈りを始める（向かい合う2本。自動テストからも）。始めたら true。 */
    public boolean startTwin(ServerLevel level) {
        List<Integer> left = standing();
        if (left.size() < 2) {
            return startPrune(level);
        }
        if (alone()) {
            return beginPrune(level, List.of(left.get(random.nextInt(left.size()))), "twin", twinSkill());
        }
        int a = left.get(random.nextInt(left.size()));
        List<BlockPos> list = flowers();
        Vec3 pa = Vec3.atBottomCenterOf(list.get(a));
        int b = -1;
        double far = -1.0;
        for (int i : left) {
            if (i == a) {
                continue;
            }
            double d = Vec3.atBottomCenterOf(list.get(i)).distanceToSqr(pa);
            if (d > far) {
                far = d;
                b = i;
            }
        }
        return beginPrune(level, b < 0 ? List.of(a) : List.of(a, b), "twin", twinSkill());
    }

    /** 最後の剪定を始める（残った花をすべて。ひとりなら2本、ふたりなら3本まで。自動テストからも）。 */
    public boolean startFinal(ServerLevel level) {
        List<Integer> left = new ArrayList<>(standing());
        if (left.isEmpty()) {
            // 守る花がない：円庭の全員に白い風（よけられない。強くはない）
            EnemyDef.Skill w = witherSkill();
            announce("boss.amemaru.hanamori.barren", ChatFormatting.RED);
            impactFx("wither", TELEGRAPH_CIRCLE, center(), 0.0F, (float) arenaRadius(), 0.0F);
            for (ServerPlayer p : targets(level)) {
                strike(level, p, w.param("barren", 1.6) * (alone() ? w.param("solo", 0.75) : 1.0));
                LostService.inflictOblivion(p, p.getRandom().nextInt(LostService.SKILL_SLOTS), ticks(w.param("oblivion", 5.0)));
            }
            level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 1.0, getZ(), 200, 8.0, 1.0, 8.0, 0.05);
            action = Action.RECOVER;
            timer = 20;
            return true;
        }
        int limit = alone() ? 2 : targets(level).size() <= 2 ? 3 : left.size();
        while (left.size() > limit) {
            left.remove(random.nextInt(left.size()));
        }
        return beginPrune(level, left, "final", finalSkill());
    }

    private boolean beginPrune(ServerLevel level, List<Integer> which, String kind, EnemyDef.Skill s) {
        List<BlockPos> list = flowers();
        if (which.isEmpty() || list.isEmpty()) {
            return false;
        }
        clearTelegraph();
        endStance();
        pruning.clear();
        pruning.addAll(which);
        pruneKind = kind;
        action = Action.PRUNE;
        double windup = s.windup() * (alone() ? s.param("solo", 1.4) : 1.0);
        if (seedsAlive(level) > 0) {
            // 白い花が咲いている間は、剪定の予兆が短い
            windup *= seedsSkill().param("hurry", 0.8);
        }
        timer = Math.max(40, ticks(windup));
        setBusy(timer + 12);
        getNavigation().stop();
        // ひとつ目の花のそば（円庭のまん中の側）へ跳ぶ
        Vec3 first = Vec3.atBottomCenterOf(list.get(which.get(0)));
        Vec3 toCenter = center().subtract(first);
        Vec3 flat = new Vec3(toCenter.x, 0.0, toCenter.z);
        Vec3 stand = flat.lengthSqr() < 1.0E-4 ? first : first.add(flat.normalize().scale(s.range() + 3.0));
        if (which.size() == 1) {
            level.sendParticles(PINK, getX(), getY() + 1.0, getZ(), 30, 0.8, 1.0, 0.8, 0.02);
            moveTo(stand.x, stand.y, stand.z, getYRot(), 0.0F);
            level.sendParticles(PINK, stand.x, stand.y + 1.0, stand.z, 30, 0.8, 1.0, 0.8, 0.02);
        }
        faceTowards(first);
        double radius = s.range() * (alone() ? pruneSkill().param("solo_radius", 1.3) : 1.0);
        for (int i : which) {
            GroundMarker.place(level, Vec3.atBottomCenterOf(list.get(i)), (float) radius, timer, GroundMarker.KIND_SHARE);
        }
        playAction("final".equals(kind) ? "skill_final" : "twin".equals(kind) ? "skill_twin" : "skill_prune");
        double need = getEnemyMaxHp() * s.param("break", "final".equals(kind) ? 0.12 : "twin".equals(kind) ? 0.09 : 0.06)
                * (alone() ? 0.7 : 1.0);
        beginStance(level, timer, need);
        setStatus("prune", (timer + 19) / 20);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.HOSTILE, 2.0F, 0.5F);
        announce("boss.amemaru.hanamori." + kind, ChatFormatting.YELLOW, which.size());
        tipOnce("prune");
        if (!"prune".equals(kind)) {
            tipOnce(kind);
        }
        return true;
    }

    private void tickPrune(ServerLevel level) {
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        List<BlockPos> list = flowers();
        if (tickCount % 4 == 0) {
            // 鋏から花へ、細い桃色の糸
            for (int i : pruning) {
                if (i < list.size()) {
                    Vec3 a = position().add(0.0, getBbHeight() * 0.6, 0.0);
                    Vec3 b = Vec3.atCenterOf(list.get(i)).add(0.0, 0.6, 0.0);
                    for (int k = 1; k <= 8; k++) {
                        Vec3 p = a.lerp(b, k / 9.0);
                        level.sendParticles(PINK, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.0);
                    }
                }
            }
        }
        if (tickCount % 10 == 0) {
            setStatus("prune", (timer + 19) / 20);
        }
        int stance = tickStance();
        if (stance == STANCE_BROKEN) {
            // 崩された：剪定は止まり、ひざをつく
            brokenCount++;
            pruning.clear();
            endStance();
            action = Action.STAGGER;
            timer = ticks(pruneSkill().param("stagger", 3.0));
            playAction("stagger");
            announce("boss.amemaru.hanamori.broken", ChatFormatting.AQUA, (timer + 19) / 20);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 2.0F, 0.6F);
            startCooldown("prune", cooldown(pruneSkill()));
            startCooldown("twin", Math.max(cooldownLeft("twin"), ticks(10.0)));
            return;
        }
        if (--timer > 0) {
            return;
        }
        landPrune(level, targets(level));
    }

    /**
     * 剪定が決まる（自動テストからも）。花ごとに：円の中にだれかいれば守られる（円の中の人で一撃を分けて受ける）・だれもいなければ
     * 刈られ、白い風。刈った花の数。
     */
    public int landPrune(ServerLevel level, List<ServerPlayer> players) {
        endStance();
        List<BlockPos> list = flowers();
        String kind = pruneKind;
        EnemyDef.Skill s = "final".equals(kind) ? finalSkill() : "twin".equals(kind) ? twinSkill() : pruneSkill();
        double radius = s.range() * (alone() ? pruneSkill().param("solo_radius", 1.3) : 1.0) + 0.4;
        int cut = 0;
        for (int i : List.copyOf(pruning)) {
            if (i >= list.size() || isCut(i)) {
                continue;
            }
            Vec3 c = Vec3.atBottomCenterOf(list.get(i));
            List<ServerPlayer> guards = new ArrayList<>();
            for (ServerPlayer p : players) {
                double dx = p.getX() - c.x;
                double dz = p.getZ() - c.z;
                if (dx * dx + dz * dz <= radius * radius && Math.abs(p.getY() - c.y) < 3.5 && p.isAlive() && !p.isSpectator()) {
                    guards.add(p);
                }
            }
            impactFx(guards.isEmpty() ? "wither" : "prune", TELEGRAPH_CIRCLE, c, 0.0F, (float) radius, 0.0F);
            if (!guards.isEmpty()) {
                // 守った：円の中の人で、鋏の一撃を分けて受ける
                double each = s.power() / guards.size();
                for (ServerPlayer p : guards) {
                    strike(level, p, Math.max(s.param("min_share", 0.4), each));
                }
                savedCount++;
                level.sendParticles(ParticleTypes.CHERRY_LEAVES, c.x, c.y + 1.0, c.z, 30, 0.6, 0.6, 0.6, 0.03);
                level.playSound(null, c.x, c.y, c.z, SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.6F, 0.8F);
                announce("boss.amemaru.hanamori.saved", ChatFormatting.GREEN, guards.get(0).getDisplayName());
            } else {
                cutFlower(level, i, players);
                cut++;
            }
        }
        pruning.clear();
        startCooldown("prune", cooldown(pruneSkill()));
        if ("twin".equals(kind)) {
            startCooldown("twin", cooldown(twinSkill()));
        }
        action = Action.RECOVER;
        timer = 16;
        playAction("rise");
        return cut;
    }

    /** 花が刈られる：白い風（花のまわりの人に強い一撃・円庭の全員に「忘却」）。ハナモリは少し癒え、鋏が研がれる。 */
    private void cutFlower(ServerLevel level, int index, List<ServerPlayer> players) {
        List<BlockPos> list = flowers();
        setCut(level, index, true);
        cutCount++;
        edge = Math.min((int) Math.round(pruneSkill().param("edge_max", 3.0)), edge + 1);
        EnemyDef.Skill w = witherSkill();
        Vec3 c = Vec3.atBottomCenterOf(list.get(index));
        double r = w.range();
        double power = w.power() * (alone() ? w.param("solo", 0.75) : 1.0);
        for (ServerPlayer p : players) {
            if (p.position().distanceToSqr(c) <= r * r) {
                strike(level, p, power);
            }
            LostService.inflictOblivion(p, p.getRandom().nextInt(LostService.SKILL_SLOTS), ticks(w.param("oblivion", 5.0)));
        }
        double heal = getEnemyMaxHp() * w.param("heal", 0.03);
        setEnemyHp(Math.min(getEnemyMaxHp(), getEnemyHp() + heal));
        level.sendParticles(ParticleTypes.WHITE_ASH, c.x, c.y + 1.0, c.z, 160, r * 0.4, 1.0, r * 0.4, 0.04);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 2.0F, 0.5F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.SHEEP_SHEAR, SoundSource.HOSTILE, 2.0F, 0.4F);
        announce("boss.amemaru.hanamori.cut", ChatFormatting.RED, edge);
        tipOnce("wither");
    }

    // ---- 白い種まき（第2段階から）

    private int seedsAlive(ServerLevel level) {
        AABB box = new AABB(center(), center()).inflate(arenaRadius() + 4.0, 12.0, arenaRadius() + 4.0);
        return level.getEntitiesOfClass(WhiteBloom.class, box, b -> b.isAlive() && b.isTransient()).size();
    }

    private void discardSeeds(ServerLevel level) {
        AABB box = new AABB(center(), center()).inflate(arenaRadius() + 4.0, 12.0, arenaRadius() + 4.0);
        for (WhiteBloom b : level.getEntitiesOfClass(WhiteBloom.class, box, WhiteBloom::isTransient)) {
            b.discard();
        }
    }

    private void startSeeds(ServerLevel level) {
        EnemyDef.Skill s = seedsSkill();
        action = Action.SEEDS;
        timer = Math.max(10, s.windupTicks());
        setBusy(timer + 8);
        getNavigation().stop();
        playAction("skill_seeds");
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BONE_MEAL_USE, SoundSource.HOSTILE, 2.0F, 0.5F);
        tipOnce("seeds");
    }

    private void tickSeeds(ServerLevel level) {
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        sowSeeds(level);
        startCooldown("seeds", cooldown(seedsSkill()));
        action = Action.RECOVER;
        timer = 10;
    }

    /** 白い花の魔物を呼ぶ（守りの花のあいだに。数は人数で。自動テストからも）。呼んだ数。 */
    public int sowSeeds(ServerLevel level) {
        EnemyDef.Skill s = seedsSkill();
        int players = Math.max(1, targets(level).size());
        int n = alone() ? (int) Math.round(s.param("solo_count", 2.0))
                : (int) Math.round(s.param("count", 3.0) + Math.max(0, players - 2) / 2);
        int room = (int) Math.round(s.param("max", 6.0)) - seedsAlive(level);
        n = Math.min(n, Math.max(0, room));
        Vec3 c = center();
        double r = Math.max(6.0, arenaRadius() * s.param("ring", 0.35));
        int made = 0;
        for (int i = 0; i < n; i++) {
            WhiteBloom bloom = ModEntities.WHITE_BLOOM.get().create(level);
            if (bloom == null) {
                continue;
            }
            double a = random.nextDouble() * Math.PI * 2.0;
            Vec3 at = new Vec3(c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r);
            bloom.moveTo(at.x, at.y, at.z, random.nextFloat() * 360.0F, 0.0F);
            bloom.setTransient(true);
            bloom.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.MOB_SUMMONED, null, null);
            level.addFreshEntity(bloom);
            level.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y + 0.6, at.z, 20, 0.4, 0.4, 0.4, 0.02);
            made++;
        }
        announce("boss.amemaru.hanamori.seeds", ChatFormatting.WHITE, made);
        return made;
    }

    // ---- 花嵐（段階の変わり目：第2段階のはじめ）

    private void startStorm(ServerLevel level) {
        EnemyDef.Skill s = stormSkill();
        action = Action.STORM;
        timer = Math.max(16, s.windupTicks());
        setBusy(timer + 10);
        getNavigation().stop();
        playAction("skill_storm");
        setTelegraph(TELEGRAPH_CIRCLE, timer, getYRot(), (float) (s.range() + getBbWidth() / 2.0));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
    }

    private void tickStorm(ServerLevel level) {
        getNavigation().stop();
        if (--timer > 0) {
            return;
        }
        EnemyDef.Skill s = stormSkill();
        double r = s.range() + getBbWidth() / 2.0 + 0.4;
        impactFx("storm", TELEGRAPH_CIRCLE, position(), getYRot(), (float) r, 0.0F);
        for (ServerPlayer p : targets(level)) {
            Vec3 rel = p.position().subtract(position());
            double flat = Math.sqrt(rel.x * rel.x + rel.z * rel.z);
            if (flat <= r && Math.abs(rel.y) < 4.0) {
                strike(level, p, s.power());
                Vec3 out = flat < 1.0E-3 ? new Vec3(1, 0, 0) : new Vec3(rel.x / flat, 0, rel.z / flat);
                double k = s.param("push", 1.2);
                p.setDeltaMovement(p.getDeltaMovement().add(out.x * k, 0.3, out.z * k));
                p.hurtMarked = true;
            }
        }
        setFlag(FLAG_CROWN, true);
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, getX(), getY() + 1.5, getZ(), 200, r * 0.5, 1.5, r * 0.5, 0.1);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.HOSTILE, 2.4F, 1.2F);
        announce("boss.amemaru.hanamori.crown", ChatFormatting.LIGHT_PURPLE);
        action = Action.RECOVER;
        timer = 14;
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
        action = Action.NONE;
        switch (name) {
            case "cut" -> {
                List<Integer> left = standing();
                if (left.isEmpty()) {
                    return false;
                }
                cutFlower(level, left.get(0), players);
                return true;
            }
            case "regrow" -> {
                regrowAll(level);
                return true;
            }
            case "prune" -> {
                return startPrune(level);
            }
            case "twin" -> {
                return startTwin(level);
            }
            case "final" -> {
                return startFinal(level);
            }
            case "seeds" -> {
                startSeeds(level);
                return true;
            }
            case "storm" -> {
                startStorm(level);
                return true;
            }
            case "hedge" -> {
                startHedge(level);
                return true;
            }
            default -> {
            }
        }
        if (top == null) {
            return false;
        }
        switch (name) {
            case "snip" -> startSnip(level, top);
            case "mow" -> startMow(level, top);
            case "vine" -> startVine(level, top);
            case "throw" -> startThrow(level, top);
            default -> {
                return false;
            }
        }
        return true;
    }

    /** 全員を狙う技は、剪定・花嵐・崩れている間は出さない。 */
    @Override
    protected boolean partyAttackAllowed() {
        return action != Action.PRUNE && action != Action.STORM && action != Action.STAGGER;
    }
}
