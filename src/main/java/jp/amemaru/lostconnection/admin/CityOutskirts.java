package jp.amemaru.lostconnection.admin;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.perf.Perf;
import jp.amemaru.lostconnection.town.outskirts.OutskirtsShape;
import jp.amemaru.lostconnection.town.outskirts.OutskirtsShape.Sample;
import jp.amemaru.lostconnection.town.outskirts.OutskirtsShape.Site;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;

/**
 * 12月15日：城壁の外（街のまわり）を建てる（{@link OutskirtsShape} の形）。門の外へ続く道・丘と山・森・南の湖・昔の人の跡
 * （{@link CityRuins}）。
 *
 * <p>大結晶から半径 {@link OutskirtsShape#REAL_RADIUS} の中の、街（城壁と、城壁の外の塔前広場・塔の入口・湖畔の釣り場）の外を、
 * 1 tick に {@link #BUDGET_MS} ミリ秒ずつ、区画ごとに建てる（全部で数十秒。サーバーを止めない。建てている間に入っても遊べる）。
 * 順番は、地面（近い区画から）→ 木 → 跡。区画は建てたあと40秒ほど読み込んだままにする（光の計算のため）。</p>
 *
 * <p>平らなワールド（このModの「コネリアの街」）では、地面の下（土と石）はもうあるので、上に積むだけ。空に建てた街（CIの写真）では、
 * 地面の下がないので、下に数段の土台を作る。建て直すときは、前の木や跡を片づけてから建てる（同じ形になる）。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class CityOutskirts {
    /** 建てた区画を読み込んだままにする札（40秒）。 */
    private static final TicketType<ChunkPos> TICKET = TicketType.create("amemaru_outskirts", Comparator.comparingLong(ChunkPos::toLong), 20 * 40);
    /** 1 tick に使う時間（ミリ秒）。 */
    static final long BUDGET_MS = 25L;
    /** 区画をいくつに分けて建てるか（4列ずつ。高い山の区画でも、ひとつの段が重くなりすぎない）。 */
    static final int PARTS = 4;
    /** 地面の上を片づける高さ（道の高さから。前の木と跡を消す）。 */
    static final int CLEAR_TOP = 110;
    /** 空に建てたときの土台の深さ。 */
    static final int BASE_DEPTH = 4;
    /** 建て終えた回数（CIの写真と自動テストが、建て終わるのを待つのに使う。同じJVMの中のサーバー）。 */
    public static volatile int builds;

    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final Perf.Key PERF_TICK = Perf.key(CityOutskirts.class);

    @Nullable
    private static Job job;

    /** 建てる・平らに戻す。 */
    public enum Mode {
        BUILD, FLAT
    }

    private CityOutskirts() {
    }

    // ================================================================ 始める・止める

    /** 建てている途中か。 */
    public static boolean running() {
        return job != null;
    }

    /** 建てている途中なら、どこまで進んだか（0〜100）。 */
    public static int progress() {
        Job j = job;
        if (j == null) {
            return 100;
        }
        int total = j.chunks.size() * PARTS + j.trees.size() + j.sites.size();
        int done = j.chunkIndex * PARTS + j.part + j.treeIndex + j.siteIndex;
        return total <= 0 ? 100 : Math.min(99, done * 100 / total);
    }

    /**
     * 街のまわりを建てはじめる（前の途中のものは止める）。source があれば、終わったときに知らせる。
     *
     * @param origin 中央広場の真ん中（大結晶の場所。道のブロックの高さ）
     */
    public static void start(ServerLevel level, BlockPos origin, Mode mode, @Nullable CommandSourceStack source) {
        if (job != null) {
            AmemaruMod.LOGGER.info("[amemaru][city] stopped the unfinished outskirts job at {}", job.origin.toShortString());
        }
        job = new Job(level, origin.immutable(), mode, source, null);
        CityCommands.markOutskirtsJob(level, mode == Mode.BUILD ? 1 : 2);
        AmemaruMod.LOGGER.info("[amemaru][city] {} the outskirts around {} ({} chunks, {} trees, {} sites)",
                mode == Mode.BUILD ? "building" : "flattening", origin.toShortString(), job.chunks.size(), job.trees.size(), job.sites.size());
    }

    /** 途中のものを止める（街を別の所に建て直すとき）。 */
    static void cancel() {
        if (job != null) {
            AmemaruMod.LOGGER.info("[amemaru][city] cancelled the outskirts job at {}", job.origin.toShortString());
            job = null;
        }
    }

    /**
     * その場で、四角の範囲（世界の座標。両端を含む）だけを建てる（自動テスト用。終わるまで戻らない）。
     *
     * @return 置いたブロックの数
     */
    public static int buildNow(ServerLevel level, BlockPos origin, int x0, int z0, int x1, int z1) {
        Job j = new Job(level, origin.immutable(), Mode.BUILD, null, new int[]{x0, z0, x1, z1});
        while (!j.step()) {
            // 終わるまで
        }
        return j.blocks;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || job == null) {
            return;
        }
        long perfStart = Perf.begin(PERF_TICK);
        try {
            Job j = job;
            long deadline = System.nanoTime() + BUDGET_MS * 1_000_000L;
            boolean done = false;
            while (!done && System.nanoTime() < deadline) {
                done = j.step();
            }
            if (done && job == j) {
                job = null;
                j.finish();
            }
        } catch (RuntimeException e) {
            AmemaruMod.LOGGER.error("[amemaru][city] the outskirts job failed", e);
            Job j = job;
            job = null;
            if (j != null && j.source != null) {
                j.source.sendFailure(Component.translatable("commands.amemaru.city.failed", String.valueOf(e.getMessage())));
            }
        } finally {
            Perf.end(PERF_TICK, perfStart);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        // 途中で止まったら、次に起動したときに、はじめからやり直す（CityData に控えてある）
        job = null;
    }

    // ================================================================ 仕事

    private static final class Job {
        final ServerLevel level;
        final BlockPos origin;
        final Mode mode;
        @Nullable
        final CommandSourceStack source;
        /** 範囲を限るとき（自動テスト）：x0, z0, x1, z1（世界の座標）。 */
        @Nullable
        final int[] box;
        final List<ChunkPos> chunks = new ArrayList<>();
        final List<Long> trees = new ArrayList<>();
        final List<Site> sites = new ArrayList<>();
        final Sample sample = new Sample();
        final Sample other = new Sample();
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        final long started = System.currentTimeMillis();
        int chunkIndex;
        /** いま建てている区画の、何番めの段か（{@link #PARTS} に分ける）と、その区画の高さ（まわり1マスを含めた 18×18）。 */
        int part;
        @Nullable
        double[] heights;
        int treeIndex;
        int siteIndex;
        int blocks;
        int treesPlaced;

        Job(ServerLevel level, BlockPos origin, Mode mode, @Nullable CommandSourceStack source, @Nullable int[] box) {
            this.level = level;
            this.origin = origin;
            this.mode = mode;
            this.source = source;
            this.box = box;
            int reach = OutskirtsShape.REAL_RADIUS + 1;
            int cx0 = (origin.getX() - reach) >> 4;
            int cx1 = (origin.getX() + reach) >> 4;
            int cz0 = (origin.getZ() - reach) >> 4;
            int cz1 = (origin.getZ() + reach) >> 4;
            for (int cx = cx0; cx <= cx1; cx++) {
                for (int cz = cz0; cz <= cz1; cz++) {
                    // 区画の中で、大結晶からいちばん近い所と遠い所
                    double near = distanceToChunk(cx, cz, true);
                    double far = distanceToChunk(cx, cz, false);
                    if (near > OutskirtsShape.REAL_RADIUS + 0.5 || far < OutskirtsShape.TOWN_EDGE - 9.0) {
                        continue;
                    }
                    if (box != null && ((cx << 4) + 15 < box[0] || (cx << 4) > box[2] || (cz << 4) + 15 < box[1] || (cz << 4) > box[3])) {
                        continue;
                    }
                    chunks.add(new ChunkPos(cx, cz));
                }
            }
            chunks.sort(Comparator.comparingDouble(c -> distanceToChunk(c.x, c.z, true)));
            if (mode == Mode.BUILD) {
                int c0 = Math.floorDiv(-OutskirtsShape.REAL_RADIUS, OutskirtsShape.TREE_CELL) - 1;
                int c1 = Math.floorDiv(OutskirtsShape.REAL_RADIUS, OutskirtsShape.TREE_CELL) + 1;
                for (int i = c0; i <= c1; i++) {
                    for (int j = c0; j <= c1; j++) {
                        long t = OutskirtsShape.tree(i, j, sample);
                        if (t < 0) {
                            continue;
                        }
                        int x = OutskirtsShape.treeX(t);
                        int z = OutskirtsShape.treeZ(t);
                        // 木の葉が、建てない升にかからない（幹から4ブロックの所まで、建てる升）
                        if (!realColumn(origin.getX() + x - 4, origin.getZ() + z - 4, origin)
                                || !realColumn(origin.getX() + x + 4, origin.getZ() + z + 4, origin)
                                || !realColumn(origin.getX() + x - 4, origin.getZ() + z + 4, origin)
                                || !realColumn(origin.getX() + x + 4, origin.getZ() + z - 4, origin)) {
                            continue;
                        }
                        if (box != null && !inBox(origin.getX() + x, origin.getZ() + z, 5)) {
                            continue;
                        }
                        trees.add(t);
                    }
                }
                for (Site site : OutskirtsShape.SITES) {
                    if (box != null && !inBox(origin.getX() + site.x(), origin.getZ() + site.z(), site.radius() + 4)) {
                        continue;
                    }
                    sites.add(site);
                }
            }
        }

        boolean inBox(int wx, int wz, int margin) {
            return box == null || (wx >= box[0] - margin && wx <= box[2] + margin && wz >= box[1] - margin && wz <= box[3] + margin);
        }

        double distanceToChunk(int cx, int cz, boolean nearest) {
            double x0 = (cx << 4) - origin.getX();
            double z0 = (cz << 4) - origin.getZ();
            double x1 = x0 + 15.0;
            double z1 = z0 + 15.0;
            if (nearest) {
                double dx = Math.max(Math.max(x0, -x1), 0.0);
                double dz = Math.max(Math.max(z0, -z1), 0.0);
                return Math.sqrt(dx * dx + dz * dz);
            }
            double dx = Math.max(Math.abs(x0), Math.abs(x1));
            double dz = Math.max(Math.abs(z0), Math.abs(z1));
            return Math.sqrt(dx * dx + dz * dz);
        }

        /** ひとつ進める。終わったら true。 */
        boolean step() {
            if (chunkIndex < chunks.size()) {
                ChunkPos c = chunks.get(chunkIndex);
                blocks += mode == Mode.BUILD ? buildChunk(this, c, part) : flattenChunk(this, c, part);
                if (++part >= PARTS) {
                    part = 0;
                    heights = null;
                    chunkIndex++;
                }
                return false;
            }
            if (treeIndex < trees.size()) {
                long t = trees.get(treeIndex++);
                int placed = placeTree(this, t);
                if (placed > 0) {
                    treesPlaced++;
                    blocks += placed;
                }
                return false;
            }
            if (siteIndex < sites.size()) {
                Site site = sites.get(siteIndex++);
                hold(new ChunkPos(new BlockPos(origin.getX() + site.x(), origin.getY(), origin.getZ() + site.z())));
                blocks += CityRuins.place(level, origin, site);
                return false;
            }
            return true;
        }

        void hold(ChunkPos c) {
            level.getChunkSource().addRegionTicket(TICKET, c, 1, c);
        }

        void finish() {
            long millis = System.currentTimeMillis() - started;
            CityCommands.markOutskirts(level, origin, mode == Mode.BUILD ? OutskirtsShape.VERSION : 0);
            builds++;
            AmemaruMod.LOGGER.info("[amemaru][city] {} the outskirts around {}: {} chunks, {} blocks, {} trees, {} sites, {} ms",
                    mode == Mode.BUILD ? "built" : "flattened", origin.toShortString(), chunks.size(), blocks, treesPlaced, sites.size(),
                    millis);
            if (source != null) {
                CommandSourceStack s = source;
                s.sendSuccess(() -> Component.translatable(mode == Mode.BUILD ? "commands.amemaru.city.outskirts.built"
                        : "commands.amemaru.city.outskirts.flattened", chunks.size(), blocks, treesPlaced, millis / 1000L), true);
            }
            CityCommands.broadcastCityInfo(level.getServer());
        }
    }

    // ================================================================ 地面

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState STONE = Blocks.STONE.defaultBlockState();
    private static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
    private static final BlockState GRASS_BLOCK = Blocks.GRASS_BLOCK.defaultBlockState();
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();

    /** 区画ひとつの地面（建てる）の、part 段め（4列ずつ）。置いたブロックの数。 */
    private static int buildChunk(Job job, ChunkPos c, int part) {
        ServerLevel level = job.level;
        LevelChunk chunk = level.getChunk(c.x, c.z);
        int ox = job.origin.getX();
        int oy = job.origin.getY();
        int oz = job.origin.getZ();
        int bx = c.getMinBlockX();
        int bz = c.getMinBlockZ();
        // 高さ（まわり1マスを含めた 18×18。傾きを見るため。区画のはじめの段で計る）
        double[] heights = job.heights;
        if (heights == null || part == 0) {
            job.hold(c);
            heights = new double[18 * 18];
            for (int i = 0; i < 18; i++) {
                for (int j = 0; j < 18; j++) {
                    OutskirtsShape.sample(bx - 1 + i - ox, bz - 1 + j - oz, job.other);
                    heights[i * 18 + j] = job.other.guarded ? 0.0 : job.other.lake() ? OutskirtsShape.LAKE_LEVEL : job.other.height;
                }
            }
            job.heights = heights;
        }
        int count = 0;
        int maxY = level.getMaxBuildHeight() - 1;
        int minY = level.getMinBuildHeight();
        Sample s = job.sample;
        BlockPos.MutableBlockPos pos = job.pos;
        int rows = 16 / PARTS;
        for (int i = part * rows; i < (part + 1) * rows; i++) {
            for (int j = 0; j < 16; j++) {
                int wx = bx + i;
                int wz = bz + j;
                if (!job.inBox(wx, wz, 0)) {
                    continue;
                }
                int lx = wx - ox;
                int lz = wz - oz;
                double r = Math.sqrt((double) lx * lx + (double) lz * lz);
                if (!realColumn(wx, wz, job.origin)) {
                    continue;
                }
                OutskirtsShape.sample(lx, lz, s);
                if (s.guarded) {
                    continue;
                }
                double h = heights[(i + 1) * 18 + (j + 1)];
                double slope = Math.max(Math.max(Math.abs(h - heights[i * 18 + (j + 1)]), Math.abs(h - heights[(i + 2) * 18 + (j + 1)])),
                        Math.max(Math.abs(h - heights[(i + 1) * 18 + j]), Math.abs(h - heights[(i + 1) * 18 + (j + 2)])));
                int kind = OutskirtsShape.withSlope(s.kind, slope, s.waste);
                boolean apron = r < OutskirtsShape.TOWN_EDGE;
                count += column(job, chunk, pos, wx, wz, lx, lz, oy, s, kind, apron, minY, maxY);
            }
        }
        return count;
    }

    /** 1本の柱（地面の下の土台・地面・上の片づけ・草花）。 */
    private static int column(Job job, LevelChunk chunk, BlockPos.MutableBlockPos pos, int wx, int wz, int lx, int lz, int oy, Sample s,
                              int kind, boolean apron, int minY, int maxY) {
        int count = 0;
        int top = s.lake() ? OutskirtsShape.LAKE_LEVEL : s.top();
        int floor = s.lake() ? s.lakeBottom : top;
        // 空に建てた街：地面の下がなければ、土台を作る
        pos.set(wx, oy - 1, wz);
        boolean sky = chunk.getBlockState(pos).isAir();
        if (sky) {
            int bottom = Math.max(minY, oy + Math.min(floor, 0) - BASE_DEPTH);
            for (int y = bottom; y < oy + Math.min(floor, 0); y++) {
                count += put(job, chunk, pos.set(wx, y, wz), y >= oy - 3 && !s.lake() ? DIRT : STONE);
            }
        }
        if (s.lake()) {
            // 湖：底と水。水の上（道の高さ）は空ける
            count += put(job, chunk, pos.set(wx, oy + floor, wz), lakeFloor(lx, lz));
            for (int y = floor + 1; y <= OutskirtsShape.LAKE_LEVEL; y++) {
                BlockState water = y == floor + 1 && y < OutskirtsShape.LAKE_LEVEL - 1 && chance(lx, lz, 41) < 0.05
                        ? Blocks.SEAGRASS.defaultBlockState() : WATER;
                count += put(job, chunk, pos.set(wx, oy + y, wz), water);
            }
            count += put(job, chunk, pos.set(wx, oy, wz), chance(lx, lz, 43) < 0.035 ? Blocks.LILY_PAD.defaultBlockState() : AIR);
            count += clearAbove(job, chunk, pos, wx, wz, oy, 1, maxY);
            return count;
        }
        // 地面（下から）。高さ0より上は、石・土・いちばん上の順
        BlockState topState = topBlock(kind, lx, lz, s);
        boolean rocky = kind == OutskirtsShape.ROCK || kind == OutskirtsShape.SNOW;
        if (top > 0) {
            count += put(job, chunk, pos.set(wx, oy, wz), rocky ? STONE : DIRT);
            for (int y = 1; y < top; y++) {
                BlockState st = rocky || y < top - 3 ? STONE : DIRT;
                count += put(job, chunk, pos.set(wx, oy + y, wz), st);
            }
        }
        count += put(job, chunk, pos.set(wx, oy + top, wz), topState);
        if (apron) {
            // 門の口の前：地面だけ（上には門の屋根がある）
            return count;
        }
        BlockState deco = decoration(kind, lx, lz, s, topState);
        int clearFrom = top + 1;
        if (deco != null && oy + top + 1 <= maxY) {
            if (deco.getBlock() instanceof DoublePlantBlock) {
                count += put(job, chunk, pos.set(wx, oy + top + 1, wz), deco.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
                count += put(job, chunk, pos.set(wx, oy + top + 2, wz), deco.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
                clearFrom = top + 3;
            } else {
                count += put(job, chunk, pos.set(wx, oy + top + 1, wz), deco);
                clearFrom = top + 2;
                // 大きな岩は2段
                if (deco.is(Blocks.MOSSY_COBBLESTONE) && OutskirtsShape.noise(lx / 2.7 + 400.0, lz / 2.7 - 90.0) > 0.74) {
                    count += put(job, chunk, pos.set(wx, oy + top + 2, wz), Blocks.COBBLESTONE.defaultBlockState());
                    clearFrom = top + 3;
                }
            }
        }
        count += clearAbove(job, chunk, pos, wx, wz, oy, clearFrom, maxY);
        return count;
    }

    private static int clearAbove(Job job, LevelChunk chunk, BlockPos.MutableBlockPos pos, int wx, int wz, int oy, int from, int maxY) {
        int count = 0;
        int to = Math.min(maxY, oy + CLEAR_TOP);
        for (int y = oy + from; y <= to; y++) {
            pos.set(wx, y, wz);
            if (!chunk.getBlockState(pos).isAir()) {
                job.level.setBlock(pos, AIR, FLAGS);
                count++;
            }
        }
        return count;
    }

    private static int put(Job job, LevelChunk chunk, BlockPos pos, BlockState state) {
        if (chunk.getBlockState(pos) == state) {
            return 0;
        }
        job.level.setBlock(pos, state, FLAGS);
        return 1;
    }

    /** いちばん上のブロック。 */
    private static BlockState topBlock(int kind, int x, int z, Sample s) {
        double r = chance(x, z, 7);
        double n = OutskirtsShape.noise(x / 9.0 + 51.0, z / 9.0 - 13.0);
        switch (kind) {
            case OutskirtsShape.ROAD -> {
                // 門の近くは、古代の白い石畳のなごり（土の道に、ところどころ）
                if (s.roadS < 34.0 && r < 0.45 * (1.0 - s.roadS / 34.0) + 0.08) {
                    double q = chance(x, z, 8);
                    return q < 0.5 ? Blocks.POLISHED_DIORITE.defaultBlockState() : q < 0.75 ? Blocks.DIORITE.defaultBlockState()
                            : Blocks.POLISHED_ANDESITE.defaultBlockState();
                }
                return r < 0.6 ? Blocks.DIRT_PATH.defaultBlockState() : r < 0.76 ? Blocks.COARSE_DIRT.defaultBlockState()
                        : r < 0.92 ? Blocks.GRAVEL.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
            }
            case OutskirtsShape.SAND -> {
                return r < 0.62 ? Blocks.SAND.defaultBlockState() : r < 0.9 ? Blocks.GRAVEL.defaultBlockState()
                        : Blocks.COARSE_DIRT.defaultBlockState();
            }
            case OutskirtsShape.ROCK -> {
                double q = n * 0.5 + 0.5;
                if (s.height > OutskirtsShape.SNOW_LINE - 6.0 && r < 0.25) {
                    return Blocks.SNOW_BLOCK.defaultBlockState();
                }
                return q < 0.35 ? Blocks.STONE.defaultBlockState() : q < 0.6 ? Blocks.ANDESITE.defaultBlockState()
                        : q < 0.75 ? Blocks.TUFF.defaultBlockState() : r < 0.5 ? Blocks.COBBLESTONE.defaultBlockState()
                        : Blocks.GRAVEL.defaultBlockState();
            }
            case OutskirtsShape.SNOW -> {
                return r < 0.85 ? Blocks.SNOW_BLOCK.defaultBlockState() : Blocks.STONE.defaultBlockState();
            }
            case OutskirtsShape.WASTE -> {
                // 北の荒れ地：粗い土・砂利・枯れた草地・岩のかたまり
                if (n > 0.45) {
                    return r < 0.5 ? Blocks.ANDESITE.defaultBlockState() : r < 0.8 ? Blocks.STONE.defaultBlockState()
                            : Blocks.GRAVEL.defaultBlockState();
                }
                return r < 0.36 ? Blocks.COARSE_DIRT.defaultBlockState() : r < 0.5 ? Blocks.GRAVEL.defaultBlockState()
                        : r < 0.62 ? Blocks.DIRT.defaultBlockState() : r < 0.68 ? Blocks.ROOTED_DIRT.defaultBlockState() : GRASS_BLOCK;
            }
            case OutskirtsShape.FOREST -> {
                return r < 0.72 ? GRASS_BLOCK : r < 0.86 ? Blocks.PODZOL.defaultBlockState() : r < 0.94 ? Blocks.COARSE_DIRT.defaultBlockState()
                        : Blocks.MOSS_BLOCK.defaultBlockState();
            }
            case OutskirtsShape.PAD, OutskirtsShape.FIELD -> {
                return r < 0.8 ? GRASS_BLOCK : Blocks.COARSE_DIRT.defaultBlockState();
            }
            default -> {
                return GRASS_BLOCK;
            }
        }
    }

    /** 地面の上の草花・岩（なければ null）。 */
    @Nullable
    private static BlockState decoration(int kind, int x, int z, Sample s, BlockState top) {
        double r = chance(x, z, 11);
        double boulder = OutskirtsShape.noise(x / 2.7 + 400.0, z / 2.7 - 90.0);
        boolean onGrass = top.is(Blocks.GRASS_BLOCK);
        boolean onSoil = onGrass || top.is(Blocks.DIRT) || top.is(Blocks.COARSE_DIRT) || top.is(Blocks.PODZOL) || top.is(Blocks.ROOTED_DIRT);
        double rr = Math.sqrt((double) x * x + (double) z * z);
        // 岩のかたまり（荒れ地に多く、草地にもときどき）
        if ((kind == OutskirtsShape.WASTE || kind == OutskirtsShape.GRASS || kind == OutskirtsShape.MEADOW) && rr > 134.0 && boulder > 0.6
                && chance(x, z, 12) < (kind == OutskirtsShape.WASTE ? 0.75 : 0.18)) {
            return Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        }
        switch (kind) {
            case OutskirtsShape.GRASS -> {
                if (!onGrass) {
                    return null;
                }
                if (r < 0.15) {
                    return Blocks.GRASS.defaultBlockState();
                }
                if (r < 0.165) {
                    return Blocks.TALL_GRASS.defaultBlockState();
                }
                if (r < 0.18) {
                    return Blocks.FERN.defaultBlockState();
                }
                if (r < 0.19) {
                    return Blocks.DANDELION.defaultBlockState();
                }
                if (r < 0.2) {
                    return Blocks.POPPY.defaultBlockState();
                }
                return null;
            }
            case OutskirtsShape.MEADOW -> {
                if (!onGrass) {
                    return null;
                }
                if (r < 0.2) {
                    return Blocks.GRASS.defaultBlockState();
                }
                if (r < 0.23) {
                    return Blocks.TALL_GRASS.defaultBlockState();
                }
                if (r < 0.32) {
                    // 花の群れ（場所ごとに花の種類がそろう）
                    double f = OutskirtsShape.noise(x / 7.0 - 300.0, z / 7.0 + 120.0);
                    return f < -0.35 ? Blocks.CORNFLOWER.defaultBlockState() : f < -0.1 ? Blocks.OXEYE_DAISY.defaultBlockState()
                            : f < 0.1 ? Blocks.AZURE_BLUET.defaultBlockState() : f < 0.3 ? Blocks.DANDELION.defaultBlockState()
                            : f < 0.45 ? Blocks.ALLIUM.defaultBlockState() : Blocks.POPPY.defaultBlockState();
                }
                return null;
            }
            case OutskirtsShape.FOREST -> {
                if (!onSoil) {
                    return null;
                }
                if (r < 0.1) {
                    return Blocks.FERN.defaultBlockState();
                }
                if (r < 0.2) {
                    return onGrass ? Blocks.GRASS.defaultBlockState() : null;
                }
                if (r < 0.215) {
                    return Blocks.LARGE_FERN.defaultBlockState();
                }
                if (r < 0.23) {
                    return Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
                }
                return null;
            }
            case OutskirtsShape.WASTE -> {
                if (r < 0.035 && onSoil) {
                    return Blocks.DEAD_BUSH.defaultBlockState();
                }
                if (r < 0.09 && onGrass) {
                    return Blocks.GRASS.defaultBlockState();
                }
                return null;
            }
            case OutskirtsShape.PAD -> {
                return onGrass && r < 0.08 ? Blocks.GRASS.defaultBlockState() : null;
            }
            case OutskirtsShape.SNOW -> {
                return top.is(Blocks.SNOW_BLOCK) && r < 0.5 ? Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1) : null;
            }
            default -> {
                return null;
            }
        }
    }

    private static BlockState lakeFloor(int x, int z) {
        double r = chance(x, z, 17);
        return r < 0.45 ? Blocks.SAND.defaultBlockState() : r < 0.75 ? Blocks.GRAVEL.defaultBlockState() : r < 0.9
                ? Blocks.CLAY.defaultBlockState() : DIRT;
    }

    /**
     * ブロックで建てる柱か。世界の座標の8ブロックの升ごとに決める（升のいちばん遠い角が {@link OutskirtsShape#REAL_RADIUS} の中）。
     * クライアントの遠くの景色（{@code DistantView}）も同じ升で、建てた所と建てない所を分ける（重ならず、すき間もできない）。
     */
    static boolean realColumn(int wx, int wz, BlockPos origin) {
        double x0 = Math.floorDiv(wx, 8) * 8 - origin.getX();
        double z0 = Math.floorDiv(wz, 8) * 8 - origin.getZ();
        double fx = Math.max(Math.abs(x0), Math.abs(x0 + 8.0));
        double fz = Math.max(Math.abs(z0), Math.abs(z0 + 8.0));
        return Math.sqrt(fx * fx + fz * fz) <= OutskirtsShape.REAL_RADIUS;
    }

    /** (x, z) と salt から決まる 0〜1 の数。 */
    static double chance(int x, int z, int salt) {
        return (OutskirtsShape.hash(x, z, salt) & 0xFFFFFF) / (double) 0x1000000;
    }

    // ================================================================ 平らに戻す

    /** 区画ひとつを、平らなワールドの地面に戻す（道の高さ 0 が草、下は土と石。上は空ける）の、part 段め（4列ずつ）。 */
    private static int flattenChunk(Job job, ChunkPos c, int part) {
        ServerLevel level = job.level;
        LevelChunk chunk = level.getChunk(c.x, c.z);
        if (part == 0) {
            job.hold(c);
        }
        int ox = job.origin.getX();
        int oy = job.origin.getY();
        int oz = job.origin.getZ();
        int maxY = level.getMaxBuildHeight() - 1;
        int count = 0;
        BlockPos.MutableBlockPos pos = job.pos;
        int rows = 16 / PARTS;
        for (int i = part * rows; i < (part + 1) * rows; i++) {
            for (int j = 0; j < 16; j++) {
                int wx = c.getMinBlockX() + i;
                int wz = c.getMinBlockZ() + j;
                int lx = wx - ox;
                int lz = wz - oz;
                double r = Math.sqrt((double) lx * lx + (double) lz * lz);
                if (!realColumn(wx, wz, job.origin) || OutskirtsShape.isProtected(lx, lz)) {
                    continue;
                }
                // 湖の底まで（8下まで）の水と空気を、土と石に
                for (int y = -8; y < 0; y++) {
                    pos.set(wx, oy + y, wz);
                    BlockState now = chunk.getBlockState(pos);
                    if (now.isAir() || !now.getFluidState().isEmpty()) {
                        count += put(job, chunk, pos, y >= -3 ? DIRT : STONE);
                    }
                }
                count += put(job, chunk, pos.set(wx, oy, wz), GRASS_BLOCK);
                if (r >= OutskirtsShape.TOWN_EDGE) {
                    count += clearAbove(job, chunk, pos, wx, wz, oy, 1, maxY);
                }
            }
        }
        return count;
    }

    // ================================================================ 木

    private static final BlockState OAK_LOG = Blocks.OAK_LOG.defaultBlockState();
    private static final BlockState BIRCH_LOG = Blocks.BIRCH_LOG.defaultBlockState();
    private static final BlockState SPRUCE_LOG = Blocks.SPRUCE_LOG.defaultBlockState();
    private static final BlockState DARK_OAK_LOG = Blocks.DARK_OAK_LOG.defaultBlockState();
    private static final BlockState OAK_LEAVES = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    private static final BlockState BIRCH_LEAVES = Blocks.BIRCH_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    private static final BlockState SPRUCE_LEAVES = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    private static final BlockState DARK_OAK_LEAVES = Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);

    /** 木を1本置く。置いたブロックの数（置かなかったら 0）。 */
    private static int placeTree(Job job, long t) {
        int x = OutskirtsShape.treeX(t);
        int z = OutskirtsShape.treeZ(t);
        int type = OutskirtsShape.treeType(t);
        int seed = OutskirtsShape.treeSeed(t);
        Sample s = job.sample;
        OutskirtsShape.sample(x, z, s);
        if (s.guarded || s.lake()) {
            return 0;
        }
        double h = s.height;
        // 崖（岩肌）には生やさない
        double slope = 0.0;
        int[][] around = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : around) {
            OutskirtsShape.sample(x + d[0], z + d[1], job.other);
            slope = Math.max(slope, Math.abs(h - (job.other.guarded ? 0.0 : job.other.height)));
        }
        if (OutskirtsShape.withSlope(s.kind, slope, s.waste) == OutskirtsShape.ROCK) {
            return 0;
        }
        int wx = job.origin.getX() + x;
        int wz = job.origin.getZ() + z;
        int base = job.origin.getY() + s.top() + 1;
        if (base + 16 >= job.level.getMaxBuildHeight()) {
            return 0;
        }
        job.hold(new ChunkPos(new BlockPos(wx, base, wz)));
        Tree tree = new Tree(job, wx, base, wz, seed);
        switch (type) {
            case OutskirtsShape.TREE_BIRCH -> tree.round(BIRCH_LOG, BIRCH_LEAVES, 5 + seed % 3, 2);
            case OutskirtsShape.TREE_SPRUCE -> tree.spruce(7 + seed % 5);
            case OutskirtsShape.TREE_DARK_OAK -> tree.darkOak(5 + seed % 3);
            case OutskirtsShape.TREE_DEAD -> tree.dead(3 + seed % 4);
            default -> {
                if (seed % 9 == 0) {
                    tree.bigOak(7 + seed % 3);
                } else {
                    tree.round(OAK_LOG, OAK_LEAVES, 4 + seed % 3, 2);
                }
            }
        }
        // 足もとの草を土に（木の下の草花は消す）
        BlockPos.MutableBlockPos pos = job.pos;
        pos.set(wx, base - 1, wz);
        if (job.level.getBlockState(pos).is(Blocks.GRASS_BLOCK)) {
            job.level.setBlock(pos, DIRT, FLAGS);
            tree.count++;
        }
        return tree.count;
    }

    /** 木の形（決まった乱数で、少しずつ形を変える）。 */
    private static final class Tree {
        final Job job;
        final int x;
        final int y;
        final int z;
        int seed;
        int count;
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        Tree(Job job, int x, int y, int z, int seed) {
            this.job = job;
            this.x = x;
            this.y = y;
            this.z = z;
            this.seed = seed * 7919 + x * 31 + z * 17;
        }

        int next(int bound) {
            seed = seed * 1103515245 + 12345;
            return Math.floorMod(seed >>> 8, bound);
        }

        /** 幹（地面のすぐ上の草花は置きかえる。地面やほかの幹は置きかえない）。 */
        void log(int dx, int dy, int dz, BlockState state) {
            pos.set(x + dx, y + dy, z + dz);
            BlockState now = job.level.getBlockState(pos);
            if (now.isAir() || now.canBeReplaced() || now.getBlock() instanceof LeavesBlock) {
                job.level.setBlock(pos, state, FLAGS);
                count++;
            }
        }

        void leaf(int dx, int dy, int dz, BlockState state) {
            pos.set(x + dx, y + dy, z + dz);
            BlockState now = job.level.getBlockState(pos);
            if (now.isAir() || (now.canBeReplaced() && now.getFluidState().isEmpty())) {
                job.level.setBlock(pos, state, FLAGS);
                count++;
            }
        }

        /** 丸い木（オーク・シラカバ）。 */
        void round(BlockState log, BlockState leaves, int h, int radius) {
            for (int dy = 0; dy < h; dy++) {
                log(0, dy, 0, log);
            }
            for (int dy = h - 3; dy <= h; dy++) {
                int rr = dy >= h - 1 ? radius - 1 : radius;
                for (int dx = -rr; dx <= rr; dx++) {
                    for (int dz = -rr; dz <= rr; dz++) {
                        if (Math.abs(dx) == rr && Math.abs(dz) == rr && (rr == 1 || next(3) > 0)) {
                            continue;
                        }
                        if (dx == 0 && dz == 0 && dy < h) {
                            continue;
                        }
                        leaf(dx, dy, dz, leaves);
                    }
                }
            }
        }

        /** 大きなオーク（枝が四方へ）。 */
        void bigOak(int h) {
            for (int dy = 0; dy < h; dy++) {
                log(0, dy, 0, OAK_LOG);
            }
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] d : dirs) {
                int by = h - 3 + next(2);
                Direction.Axis axis = d[0] != 0 ? Direction.Axis.X : Direction.Axis.Z;
                log(d[0], by, d[1], OAK_LOG.setValue(RotatedPillarBlock.AXIS, axis));
                log(d[0] * 2, by + 1, d[1] * 2, OAK_LOG.setValue(RotatedPillarBlock.AXIS, axis));
                blob(d[0] * 2, by + 2, d[1] * 2, 2, OAK_LEAVES);
            }
            blob(0, h, 0, 3, OAK_LEAVES);
        }

        void blob(int cx, int cy, int cz, int r, BlockState leaves) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -r; dz <= r; dz++) {
                        double d = dx * dx + dz * dz + dy * dy * 2.5;
                        if (d > r * r + 0.5 || (d > (r - 1) * (r - 1) + 1 && next(4) == 0)) {
                            continue;
                        }
                        leaf(cx + dx, cy + dy, cz + dz, leaves);
                    }
                }
            }
        }

        /** トウヒ（円すいの形）。 */
        void spruce(int h) {
            for (int dy = 0; dy < h; dy++) {
                log(0, dy, 0, SPRUCE_LOG);
            }
            leaf(0, h, 0, SPRUCE_LEAVES);
            leaf(0, h + 1, 0, SPRUCE_LEAVES);
            int radius = 0;
            for (int dy = h - 1; dy >= 2; dy--) {
                int k = h - 1 - dy;
                radius = k % 2 == 0 ? Math.min(3, 1 + k / 3) : Math.max(1, Math.min(3, k / 3));
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (Math.abs(dx) + Math.abs(dz) > radius + (radius >= 2 ? 1 : 0)) {
                            continue;
                        }
                        if (dx == 0 && dz == 0) {
                            continue;
                        }
                        leaf(dx, dy, dz, SPRUCE_LEAVES);
                    }
                }
            }
        }

        /** ダークオーク（2×2の幹と、広い葉）。 */
        void darkOak(int h) {
            for (int dy = 0; dy < h; dy++) {
                log(0, dy, 0, DARK_OAK_LOG);
                log(1, dy, 0, DARK_OAK_LOG);
                log(0, dy, 1, DARK_OAK_LOG);
                log(1, dy, 1, DARK_OAK_LOG);
            }
            for (int dy = h - 2; dy <= h + 1; dy++) {
                int r = dy == h + 1 ? 2 : dy == h - 2 ? 3 : 4;
                for (int dx = -r + 1; dx <= r; dx++) {
                    for (int dz = -r + 1; dz <= r; dz++) {
                        double cx = dx - 0.5;
                        double cz = dz - 0.5;
                        double d = cx * cx + cz * cz;
                        if (d > r * r - 0.5 || (d > (r - 1) * (r - 1) && next(3) == 0)) {
                            continue;
                        }
                        leaf(dx, dy, dz, DARK_OAK_LEAVES);
                    }
                }
            }
        }

        /** 枯れ木（荒れ地）。葉はなく、短い枝が1〜3本。ときどき倒れて横たわる。 */
        void dead(int h) {
            BlockState wood = next(3) == 0 ? Blocks.STRIPPED_OAK_LOG.defaultBlockState() : OAK_LOG;
            if (next(4) == 0) {
                // 倒れた枯れ木
                boolean alongX = next(2) == 0;
                for (int i = 0; i < h + 1; i++) {
                    log(alongX ? i : 0, 0, alongX ? 0 : i, wood.setValue(RotatedPillarBlock.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z));
                }
                return;
            }
            for (int dy = 0; dy < h; dy++) {
                log(0, dy, 0, wood);
            }
            int branches = 1 + next(3);
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int b = 0; b < branches; b++) {
                int[] d = dirs[next(4)];
                int by = Math.max(1, h - 1 - next(2));
                Direction.Axis axis = d[0] != 0 ? Direction.Axis.X : Direction.Axis.Z;
                log(d[0], by, d[1], wood.setValue(RotatedPillarBlock.AXIS, axis));
                if (next(2) == 0) {
                    log(d[0], by + 1, d[1], wood);
                }
            }
        }
    }
}
