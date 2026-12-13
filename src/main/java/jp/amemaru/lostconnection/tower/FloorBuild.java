package jp.amemaru.lostconnection.tower;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.Clearable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;

/**
 * 塔の階を建てる（{@code /amemaru admin map build floor <階>}。Phase 0-B 12章「マップの作り方」：構造物ファイル（48×48×48 まで）に分けて、
 * コマンドで決まった座標に建てる。何度でも同じ形に建て直せる）。
 *
 * <p>構造物は {@code data/amemaru/structures/map/floorN/p<東西の番号>_<南北の番号>.nbt}（階の定義の {@code structure} の後ろ）。
 * 範囲の区画と「もの」が読み込まれてから建てる（長くて30秒）。建て直すときは、範囲の中の「もの」（プレイヤーを除く）とブロックを
 * 片づけてから置く（構造物は空気を書かないので、ファイルが小さい）。</p>
 *
 * <p>12月12日（負荷の記録で、階を建てた1tickが14秒止まっていた）：片づけと構造物を置くのを、1tickに {@link #budgetNanos()}
 * ずつに分けて、何tickかかけて建てる（構造物は1つずつ。1つは分けられない）。建てている途中の階は「建てていない」にする
 * （{@link TowerData#markBuilding}。塔の門から行けない）。一度に建てるのは1階だけ（あとの階は、前の階を建て終えてから）。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class FloorBuild {
    private static final TicketType<ChunkPos> TICKET = TicketType.create("amemaru_floor", Comparator.comparingLong(ChunkPos::toLong), 20 * 30);
    private static final int MAX_WAIT_TICKS = 20 * 30;
    /** 片づける高さ（階の原点の下と、範囲の上）。 */
    private static final int CLEAR_BELOW = 8;
    private static final int CLEAR_ABOVE = 24;
    /** 建て終えた回数（CIの写真が、建て終わるのを待つのに使う。同じJVMの中のサーバー）。 */
    public static volatile int builds;

    private record Job(ServerLevel level, FloorDef def, CommandSourceStack source, int[] waited) {
    }

    /**
     * 12月12日：1tickに建てる時間の目安（片づけ・構造物。これを過ぎたら次の tick へ。構造物1つは、過ぎても置ききる）。tick 全体が
     * {@link #TARGET_TICK_NANOS}（40ms）に収まるよう、ほかの処理にかかっている分を引く（{@link #MIN_BUDGET_NANOS}〜
     * {@link #MAX_BUDGET_NANOS}）。1tickは50msまでなら遅れない（TPS 20 のまま）。
     */
    private static final long TARGET_TICK_NANOS = 40_000_000L;
    private static final long MIN_BUDGET_NANOS = 10_000_000L;
    private static final long MAX_BUDGET_NANOS = 30_000_000L;
    /** 前の tick に建てるのに使った時間と、ほかの処理にかかった時間のならし（ナノ秒）。 */
    private static long lastStepNanos;
    private static double otherNanosAverage = 5_000_000.0;

    /** 建てている途中の階（12月12日。何tickかに分けて建てる）。 */
    private static final class Building {
        final ServerLevel level;
        final FloorDef def;
        final CommandSourceStack source;
        final long startedMillis = System.currentTimeMillis();
        /** 片づける（建て直し・途中で止まった階）か。 */
        final boolean clear;
        /** 片づけ：次に見る列（階の原点からの x・z）。 */
        int clearX;
        int clearZ;
        int cleared;
        /** 構造物：次に置くもの（東西・南北の番号）。 */
        int pieceX;
        int pieceZ;
        int pieces;
        int missing;
        int ticks;
        long slowestNanos;

        Building(ServerLevel level, FloorDef def, CommandSourceStack source, boolean clear) {
            this.level = level;
            this.def = def;
            this.source = source;
            this.clear = clear;
        }

        boolean clearing() {
            return clear && clearX < def.sizeX();
        }

        boolean placing() {
            return pieceX * def.pieceSize() < def.sizeX();
        }
    }

    private static final List<Job> JOBS = new ArrayList<>();
    private static final List<Building> BUILDING = new ArrayList<>();
    /** 12月12日（Phase 9 その4）：{@code map build floor all} の、これから建てる階（1つずつ順に）。 */
    private static final java.util.ArrayDeque<Integer> QUEUE = new java.util.ArrayDeque<>();
    @javax.annotation.Nullable
    private static CommandSourceStack queueSource;
    private static int queueTotal;
    private static int queueBuilds;
    /** 最後の階を取り出した（その階を建て終えたら、まとめを出す）。 */
    private static boolean queueFinishing;
    /** 12月13日：{@code map build floor all} で前に建てた階（次の階へ移るとき、読み込みの札を外す）。 */
    @javax.annotation.Nullable
    private static FloorDef queueHeld;
    @javax.annotation.Nullable
    private static ServerLevel queueHeldLevel;

    private FloorBuild() {
    }

    /** 建てる（読み込まれていなければ、読み込まれてから）。 */
    public static int build(CommandSourceStack source, int floor) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null) {
            source.sendFailure(Component.translatable("commands.amemaru.map.no_floor", floor));
            return 0;
        }
        ServerLevel level = FloorDefs.towerLevel(source.getServer());
        if (level == null) {
            source.sendFailure(Component.translatable("commands.amemaru.map.no_tower"));
            return 0;
        }
        hold(level, def);
        if (loaded(level, def)) {
            place(level, def, source);
        } else {
            source.sendSuccess(() -> Component.translatable("commands.amemaru.map.loading", def.title()), false);
            JOBS.add(new Job(level, def, source, new int[1]));
        }
        return 1;
    }

    /**
     * 12月12日（Phase 9 その4）：定義のあるすべての階を、1つずつ順に建てる（{@code missing} なら、まだ建てていない階だけ）。前の階を
     * 建て終えてから次の階の区画を読み込むので、一度にたくさんの区画を読み込まない。建て終えるたびに知らせ、最後にまとめる。
     */
    public static int buildAll(CommandSourceStack source, boolean missingOnly) {
        if (!QUEUE.isEmpty() || queueFinishing) {
            source.sendFailure(Component.translatable("commands.amemaru.map.all_running", QUEUE.size()));
            return 0;
        }
        if (FloorDefs.towerLevel(source.getServer()) == null) {
            source.sendFailure(Component.translatable("commands.amemaru.map.no_tower"));
            return 0;
        }
        TowerData tower = TowerData.get(source.getServer());
        for (FloorDef def : FloorDefs.all()) {
            if (!missingOnly || !tower.isBuilt(def.number())) {
                QUEUE.add(def.number());
            }
        }
        if (QUEUE.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("commands.amemaru.map.all_none"), false);
            return 0;
        }
        queueSource = source;
        queueTotal = QUEUE.size();
        queueBuilds = builds;
        source.sendSuccess(() -> Component.translatable("commands.amemaru.map.all_start", queueTotal, QUEUE.toString()), true);
        return queueTotal;
    }

    /** {@code map build floor all} を止める（建てている途中の階は、そのまま建て終える）。 */
    public static int stopAll(CommandSourceStack source) {
        if (QUEUE.isEmpty()) {
            source.sendFailure(Component.translatable("commands.amemaru.map.all_not_running"));
            return 0;
        }
        int left = QUEUE.size();
        QUEUE.clear();
        queueSource = null;
        queueFinishing = false;
        // 止めたときは、建てている途中の階の札を外さない（そのまま建て終え、30秒で切れる）
        queueHeld = null;
        queueHeldLevel = null;
        source.sendSuccess(() -> Component.translatable("commands.amemaru.map.all_stopped", left), true);
        return left;
    }

    /** {@code map build floor all} で、これから建てる階の数。 */
    public static int queued() {
        return QUEUE.size();
    }

    /** 順番待ちの次の階を建てる（前の階の読み込み待ちがなければ）。 */
    private static void nextInQueue() {
        CommandSourceStack source = queueSource;
        if (QUEUE.isEmpty() || source == null || !JOBS.isEmpty() || !BUILDING.isEmpty()) {
            return;
        }
        int floor = QUEUE.poll();
        int done = queueTotal - QUEUE.size();
        source.sendSuccess(() -> Component.translatable("commands.amemaru.map.all_next", floor, done, queueTotal), false);
        // 12月13日：前に建てた階の読み込みの札を外してから、次の階を読み込む（一度に読み込むのは、いま建てる階だけ）
        releaseQueueHeld();
        queueHeld = FloorDefs.byNumber(floor);
        queueHeldLevel = FloorDefs.towerLevel(source.getServer());
        try {
            build(source, floor);
        } catch (RuntimeException e) {
            AmemaruMod.LOGGER.error("[amemaru] floor build failed", e);
            source.sendFailure(Component.translatable("commands.amemaru.city.failed", String.valueOf(e.getMessage())));
        }
        if (QUEUE.isEmpty()) {
            queueFinishing = true;
        }
    }

    /** 最後の階を建て終えたら、まとめを出す。 */
    private static void finishQueue() {
        CommandSourceStack source = queueSource;
        if (!queueFinishing || !JOBS.isEmpty() || !BUILDING.isEmpty() || source == null) {
            return;
        }
        queueFinishing = false;
        queueSource = null;
        releaseQueueHeld();
        int built = builds - queueBuilds;
        source.sendSuccess(() -> Component.translatable("commands.amemaru.map.all_done", built, queueTotal), true);
    }

    /** {@code map build floor all} で前に建てた階の読み込みの札を外す（建て直しの順番待ち・建てている途中なら外さない）。 */
    private static void releaseQueueHeld() {
        FloorDef def = queueHeld;
        ServerLevel level = queueHeldLevel;
        queueHeld = null;
        queueHeldLevel = null;
        if (def != null && level != null && !pending(def.number())) {
            release(level, def);
        }
    }

    /**
     * その階を、読み込みを待って建てる順番待ちか、建てている途中があるか（自動テストが、待ちきれずに落ちた順番を出し直すのに使う。
     * 12月12日：建てている途中も入れる）。
     */
    public static boolean pending(int floor) {
        for (Job job : JOBS) {
            if (job.def().number() == floor) {
                return true;
            }
        }
        for (Building b : BUILDING) {
            if (b.def.number() == floor) {
                return true;
            }
        }
        return false;
    }

    /** 建てている途中の階があるか（12月12日）。 */
    public static boolean building() {
        return !BUILDING.isEmpty();
    }

    private static void hold(ServerLevel level, FloorDef def) {
        level.getChunkSource().addRegionTicket(TICKET, middle(def), radius(def), middle(def));
    }

    /**
     * 12月13日（Phase 9 その2の後半）：階の読み込みの札を、すぐ外す。{@code map build floor all} で次の階へ移るときと、
     * 最後の階を建て終えたときだけ使う（前は札が切れるまで30秒残り、何階分もの区画が同時に読み込まれていた。負荷の記録で
     * 19,749 チャンク・メモリ 3GB）。1つの階だけを建てたとき・読み込みを待ちきれなかったときは、前と同じく30秒で切れる
     * （自動テストや、建てたすぐあとの仕掛けの合わせ直しが、その間の読み込みを使う）。人がいる階は、その人の読み込みで残る。
     */
    private static void release(ServerLevel level, FloorDef def) {
        level.getChunkSource().removeRegionTicket(TICKET, middle(def), radius(def), middle(def));
    }

    private static ChunkPos middle(FloorDef def) {
        return new ChunkPos(new BlockPos(def.origin().getX() + def.sizeX() / 2, def.origin().getY(), def.origin().getZ() + def.sizeZ() / 2));
    }

    private static int radius(FloorDef def) {
        return Math.max(def.sizeX(), def.sizeZ()) / 32 + 3;
    }

    private static boolean loaded(ServerLevel level, FloorDef def) {
        for (int cx = def.origin().getX() >> 4; cx <= (def.origin().getX() + def.sizeX() - 1) >> 4; cx++) {
            for (int cz = def.origin().getZ() >> 4; cz <= (def.origin().getZ() + def.sizeZ() - 1) >> 4; cz++) {
                if (!level.areEntitiesLoaded(ChunkPos.asLong(cx, cz))) {
                    return false;
                }
            }
        }
        return true;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        long perfStart = Perf.begin(PERF_TICK);
        try {
            onServerTickTimed(event);
        } finally {
            Perf.end(PERF_TICK, perfStart);
        }
    }

    /** 12月12日（Phase 9 その1）：この毎tickの処理にかかる時間を測る（/amemaru admin perf）。 */
    private static final Perf.Key PERF_TICK = Perf.key(FloorBuild.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        // 12月12日（Phase 9 その4）：map build floor all の次の階（前の階を建て終えてから。20tickに1階まで）
        if (JOBS.isEmpty() && BUILDING.isEmpty() && !QUEUE.isEmpty() && event.getServer().getTickCount() % 20 == 0) {
            nextInQueue();
        }
        finishQueue();
        // 12月12日：建てている途中の階を、少し進める（いちばん前の1階だけ）
        if (BUILDING.isEmpty()) {
            lastStepNanos = 0L;
        } else {
            Building b = BUILDING.get(0);
            try {
                if (step(b)) {
                    BUILDING.remove(0);
                    finish(b);
                }
            } catch (RuntimeException e) {
                BUILDING.remove(0);
                AmemaruMod.LOGGER.error("[amemaru] floor build failed", e);
                b.source.sendFailure(Component.translatable("commands.amemaru.city.failed", String.valueOf(e.getMessage())));
            }
        }
        if (JOBS.isEmpty()) {
            return;
        }
        List<Job> ready = new ArrayList<>();
        for (Iterator<Job> it = JOBS.iterator(); it.hasNext(); ) {
            Job job = it.next();
            if (loaded(job.level(), job.def())) {
                it.remove();
                ready.add(job);
            } else if (++job.waited()[0] > MAX_WAIT_TICKS) {
                it.remove();
                job.source().sendFailure(Component.translatable("commands.amemaru.city.load_timeout"));
            } else if (job.waited()[0] % 200 == 0) {
                hold(job.level(), job.def());
            }
        }
        for (Job job : ready) {
            try {
                place(job.level(), job.def(), job.source());
            } catch (RuntimeException e) {
                AmemaruMod.LOGGER.error("[amemaru] floor build failed", e);
                job.source().sendFailure(Component.translatable("commands.amemaru.city.failed", String.valueOf(e.getMessage())));
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        JOBS.clear();
        // 建てている途中の階は「建てていない」のまま残る（次に建てるとき、片づけてから建てる）
        BUILDING.clear();
        QUEUE.clear();
        queueSource = null;
        queueFinishing = false;
        queueHeld = null;
        queueHeldLevel = null;
    }

    /**
     * 建てはじめる（12月12日から）：範囲の「もの」を消し、階の動きをはじめに戻して、建てる途中の階にする。片づけと構造物は、
     * 毎tickの {@link #step} で少しずつ。同じ階をもう建てている途中なら、何もしない。
     */
    private static void place(ServerLevel level, FloorDef def, CommandSourceStack source) {
        for (Building b : BUILDING) {
            if (b.def.number() == def.number()) {
                return;
            }
        }
        BlockPos origin = def.origin();
        // 範囲の区画を読み込む
        for (int cx = origin.getX() >> 4; cx <= (origin.getX() + def.sizeX() - 1) >> 4; cx++) {
            for (int cz = origin.getZ() >> 4; cz <= (origin.getZ() + def.sizeZ() - 1) >> 4; cz++) {
                level.getChunk(cx, cz);
            }
        }
        // 「もの」を消す（湧いた敵・ボス・落ちたアイテム。プレイヤーは残す）
        AABB box = new AABB(origin.getX(), origin.getY() - CLEAR_BELOW - 16, origin.getZ(), origin.getX() + def.sizeX(),
                origin.getY() + def.sizeY() + CLEAR_ABOVE + 16, origin.getZ() + def.sizeZ());
        for (Entity entity : level.getEntities((Entity) null, box, e -> !(e instanceof Player))) {
            entity.discard();
        }
        FloorRuntime runtime = TowerService.runtime(def.number());
        if (runtime != null) {
            runtime.reset(level);
        }
        TowerData tower = TowerData.get(level.getServer());
        // 建て直す・途中で止まった階は、ブロックを片づけてから置く
        boolean clear = tower.isBuilt(def.number()) || tower.isBuilding(def.number());
        tower.markBuilding(def.number());
        BUILDING.add(new Building(level, def, source, clear));
        source.sendSuccess(() -> Component.translatable("commands.amemaru.map.building", def.title()), false);
    }

    /** この tick に建てる時間の目安（ナノ秒）。前の tick の、建てる以外の処理の時間から決める。 */
    private static long budgetNanos() {
        long last = Perf.lastTickNanos();
        if (last > 0L) {
            otherNanosAverage = otherNanosAverage * 0.8 + Math.max(0L, last - lastStepNanos) * 0.2;
        }
        long budget = TARGET_TICK_NANOS - Math.round(otherNanosAverage);
        return Math.max(MIN_BUDGET_NANOS, Math.min(MAX_BUDGET_NANOS, budget));
    }

    /** 建てている途中の階を、この tick の時間の目安まで進める。建て終えたら true。 */
    private static boolean step(Building b) {
        long tickStart = System.nanoTime();
        long deadline = tickStart + budgetNanos();
        b.ticks++;
        // 区画が読み込まれたままになるよう、ときどき持ち直す
        if (b.ticks % 200 == 0) {
            hold(b.level, b.def);
        }
        ServerLevel level = b.level;
        FloorDef def = b.def;
        BlockPos origin = def.origin();
        if (b.clearing()) {
            BlockState air = Blocks.AIR.defaultBlockState();
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            int y0 = Math.max(level.getMinBuildHeight(), origin.getY() - CLEAR_BELOW);
            int y1 = Math.min(level.getMaxBuildHeight() - 1, origin.getY() + def.sizeY() + CLEAR_ABOVE);
            while (b.clearing()) {
                int x = origin.getX() + b.clearX;
                int z = origin.getZ() + b.clearZ;
                for (int y = y0; y <= y1; y++) {
                    pos.set(x, y, z);
                    BlockState now = level.getBlockState(pos);
                    if (!now.isAir()) {
                        if (now.hasBlockEntity()) {
                            Clearable.tryClear(level.getBlockEntity(pos));
                        }
                        level.setBlock(pos, air, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        b.cleared++;
                    }
                }
                if (++b.clearZ >= def.sizeZ()) {
                    b.clearZ = 0;
                    b.clearX++;
                }
                if (System.nanoTime() >= deadline) {
                    lastStepNanos = System.nanoTime() - tickStart;
                    b.slowestNanos = Math.max(b.slowestNanos, lastStepNanos);
                    return false;
                }
            }
        }
        // 構造物を置く（1つずつ。時間が余れば、続けて次も）
        StructureTemplateManager manager = level.getStructureManager();
        StructurePlaceSettings settings = new StructurePlaceSettings();
        while (b.placing()) {
            int px = b.pieceX;
            int pz = b.pieceZ;
            if (++b.pieceZ * def.pieceSize() >= def.sizeZ()) {
                b.pieceZ = 0;
                b.pieceX++;
            }
            ResourceLocation id = ResourceLocation.tryParse(def.structurePrefix() + "p" + px + "_" + pz);
            if (id == null) {
                continue;
            }
            Optional<StructureTemplate> template = manager.get(id);
            if (template.isEmpty()) {
                b.missing++;
                continue;
            }
            BlockPos at = origin.offset(px * def.pieceSize(), 0, pz * def.pieceSize());
            template.get().placeInWorld(level, at, at, settings, level.getRandom(), Block.UPDATE_CLIENTS);
            b.pieces++;
            if (System.nanoTime() >= deadline) {
                break;
            }
        }
        lastStepNanos = System.nanoTime() - tickStart;
        b.slowestNanos = Math.max(b.slowestNanos, lastStepNanos);
        return !b.clearing() && !b.placing();
    }

    /** 建て終えた：建てた階にして、知らせる。 */
    private static void finish(Building b) {
        ServerLevel level = b.level;
        FloorDef def = b.def;
        CommandSourceStack source = b.source;
        TowerData.get(level.getServer()).markBuilt(def.number());
        // Phase 8 その2：建て直すと水は満ちた形に戻るので、次に人が来たとき開いた水門の状態に合わせ直す
        jp.amemaru.lostconnection.tower.waterway.FloodgateService.forgetSync(level.getServer(), def.number());
        builds++;
        long millis = System.currentTimeMillis() - b.startedMillis;
        long slowest = b.slowestNanos / 1_000_000L;
        int placed = b.pieces;
        int lacking = b.missing;
        int cleared = b.cleared;
        jp.amemaru.lostconnection.admin.AdminCommands.log(source, "map build floor " + def.number() + " (" + placed + " pieces, " + cleared
                + " cleared, " + millis + " ms, " + b.ticks + " ticks, slowest tick " + slowest + " ms)");
        source.sendSuccess(() -> Component.translatable("commands.amemaru.map.built", def.title(), placed, lacking), true);
        AmemaruMod.LOGGER.info("[amemaru] Built floor {}: {} piece(s), {} missing, {} cleared, {} ms over {} tick(s) (slowest tick {} ms)",
                def.number(), placed, lacking, cleared, millis, b.ticks, slowest);
    }
}
