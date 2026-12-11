package jp.amemaru.lostconnection.admin.perf;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.perf.Perf;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.boss.AmemaruBoss;
import jp.amemaru.lostconnection.job.def.SkillRegistry;
import jp.amemaru.lostconnection.network.s2c.SkillFxS2C;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 12月12日（Phase 9 その1）：負荷のテスト（Phase 0-B 11章「100人分の負荷は、同時に出す敵と演出の量を増やして確かめます」）。
 *
 * <ul>
 *   <li>{@code /amemaru admin perf stress <敵の数> <秒> [演出の数]}：コマンドを使った人のまわりに、塔の階の湧く所の敵（ボスと
 *       水の中の敵を除く）を順に出し、決めた秒のあいだ動かす。演出は、1秒にその数だけ、スキルの演出（{@link SkillFxS2C}）を
 *       まわりに送る</li>
 *   <li>出した敵の攻撃はダメージにならず、倒してもドロップ・経験値・クエストの数にならない。保存しない。終わると消える
 *       （{@code perf stress stop} で早く止められる）</li>
 *   <li>10秒ごとに途中の数字、終わったら記録のまとめ（{@link PerfService#summaryLines}）を出す</li>
 * </ul>
 * 100人分の目安：25人の4倍（たとえば {@code perf stress 400 60 120}）。
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class PerfStress {
    /** 負荷のテストの敵につける印。 */
    public static final String TAG = "amemaru_stress";
    public static final int MAX_COUNT = 2000;
    public static final int MAX_SECONDS = 600;
    public static final int MAX_FX = 1000;

    @Nullable
    private static Run run;

    private PerfStress() {
    }

    /** 動いている負荷のテスト。 */
    private static final class Run {
        private final ServerLevel level;
        private final Vec3 center;
        private final double radius;
        private final int fxPerSecond;
        private final long endTick;
        private final int seconds;
        private final List<UUID> mobs;
        private final Perf.Session session;
        @Nullable
        private final CommandSourceStack source;
        private double fxCarry;
        private int secondsDone;
        private int peakEnemies;

        private Run(ServerLevel level, Vec3 center, double radius, int fxPerSecond, long endTick, int seconds, List<UUID> mobs,
                    @Nullable CommandSourceStack source) {
            this.level = level;
            this.center = center;
            this.radius = radius;
            this.fxPerSecond = fxPerSecond;
            this.endTick = endTick;
            this.seconds = seconds;
            this.mobs = mobs;
            this.session = Perf.openSession();
            this.source = source;
            this.peakEnemies = mobs.size();
        }
    }

    /** 負荷のテストの敵か。 */
    public static boolean isStress(@Nullable Entity entity) {
        return entity != null && entity.getTags().contains(TAG);
    }

    /** 動いているか。 */
    public static boolean running() {
        return run != null;
    }

    /** 動いている負荷のテストが出した敵の UUID（動いていなければ空）。 */
    public static List<UUID> runMobs() {
        Run current = run;
        return current == null ? List.of() : List.copyOf(current.mobs);
    }

    /** 動いている負荷のテストの敵の数（いま生きているもの）。 */
    public static int alive() {
        Run current = run;
        if (current == null) {
            return 0;
        }
        int count = 0;
        for (UUID id : current.mobs) {
            Entity entity = current.level.getEntity(id);
            if (entity != null && entity.isAlive()) {
                count++;
            }
        }
        return count;
    }

    // ---------------------------------------------------------------- 始める・止める

    /** 始める。始めたら出した敵の数、始められなければ -1。 */
    public static int start(CommandSourceStack source, ServerLevel level, Vec3 center, int count, int seconds, int fxPerSecond) {
        if (run != null) {
            source.sendFailure(Component.translatable("commands.amemaru.perf.stress.running"));
            return -1;
        }
        List<EntityType<?>> types = enemyTypes();
        if (types.isEmpty()) {
            source.sendFailure(Component.translatable("commands.amemaru.perf.stress.no_types"));
            return -1;
        }
        int wanted = Math.max(1, Math.min(MAX_COUNT, count));
        double radius = radiusFor(wanted);
        List<AmemaruMob> spawned = spawn(level, center, wanted, radius, types, level.getRandom());
        List<UUID> ids = new ArrayList<>();
        for (AmemaruMob mob : spawned) {
            ids.add(mob.getUUID());
        }
        int length = Math.max(5, Math.min(MAX_SECONDS, seconds));
        int fx = Math.max(0, Math.min(MAX_FX, fxPerSecond));
        run = new Run(level, center, radius, fx, level.getServer().getTickCount() + length * 20L, length, ids, source);
        source.sendSuccess(() -> Component.translatable("commands.amemaru.perf.stress.start", spawned.size(), fx, length)
                .withStyle(ChatFormatting.GOLD), true);
        if (spawned.size() < wanted) {
            source.sendSuccess(() -> Component.translatable("commands.amemaru.perf.stress.spawned", spawned.size(), wanted - spawned.size())
                    .withStyle(ChatFormatting.YELLOW), false);
        }
        AmemaruMod.LOGGER.info("[amemaru][perf] stress test started: {} enemies, {} fx/s, {} s", spawned.size(), fx, length);
        return spawned.size();
    }

    /** 止める（{@code early} なら途中で止めた）。止めたら true。 */
    public static boolean stop(MinecraftServer server, boolean early) {
        Run current = run;
        if (current == null) {
            return false;
        }
        run = null;
        int removed = 0;
        for (UUID id : current.mobs) {
            Entity entity = current.level.getEntity(id);
            if (entity != null) {
                entity.discard();
                removed++;
            }
        }
        Perf.closeSession(current.session);
        AmemaruMod.LOGGER.info("[amemaru][perf] stress test {} ({} s, {} enemies removed): avg {} ms, max {} ms, mod {} ms, per enemy {} ms",
                early ? "stopped" : "finished", current.session.seconds(), removed, String.format(java.util.Locale.ROOT, "%.2f",
                        current.session.avgTickMs()), String.format(java.util.Locale.ROOT, "%.2f", current.session.maxTickMs()),
                String.format(java.util.Locale.ROOT, "%.2f", current.session.modMs()),
                String.format(java.util.Locale.ROOT, "%.4f", current.session.enemyPerMobMs()));
        CommandSourceStack source = current.source;
        if (source != null) {
            source.sendSuccess(() -> Component.translatable(early ? "commands.amemaru.perf.stress.stopped" : "commands.amemaru.perf.stress.done")
                    .withStyle(ChatFormatting.GOLD), true);
            PerfService.Peaks peaks = new PerfService.Peaks();
            peaks.enemies = current.peakEnemies;
            for (Component line : PerfService.summaryLines(current.session, peaks, current.seconds + "秒")) {
                source.sendSuccess(() -> line, false);
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- 敵を出す

    /** 出せる敵の種類（塔の階の湧く所の敵。水の中の敵とボスを除く。階の順）。 */
    public static List<EntityType<?>> enemyTypes() {
        Set<ResourceLocation> ids = new LinkedHashSet<>();
        for (FloorDef floor : FloorDefs.all()) {
            for (FloorDef.SpawnZone zone : floor.spawns()) {
                addZone(ids, zone);
                for (FloorDef.SpawnZone daily : zone.daily()) {
                    addZone(ids, daily);
                }
            }
        }
        List<EntityType<?>> types = new ArrayList<>();
        for (ResourceLocation id : ids) {
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(id);
            if (type != null && !types.contains(type)) {
                types.add(type);
            }
        }
        return types;
    }

    private static void addZone(Set<ResourceLocation> ids, FloorDef.SpawnZone zone) {
        if (!zone.inWater() && zone.enemy() != null) {
            ids.add(zone.enemy());
        }
    }

    /** 敵の数に合わせた、出す範囲の半径。 */
    public static double radiusFor(int count) {
        return Math.min(64.0, 6.0 + Math.sqrt(Math.max(1, count)) * 1.6);
    }

    /** {@code center} のまわり（半径 {@code radius}）の立てる所に、種類を順に出す。 */
    public static List<AmemaruMob> spawn(ServerLevel level, Vec3 center, int count, double radius, List<EntityType<?>> types,
                                         RandomSource random) {
        List<AmemaruMob> mobs = new ArrayList<>();
        if (types.isEmpty()) {
            return mobs;
        }
        int typeIndex = 0;
        int tries = 0;
        while (mobs.size() < count && tries < count * 6) {
            tries++;
            double angle = random.nextDouble() * Math.PI * 2.0;
            double distance = 2.0 + Math.sqrt(random.nextDouble()) * Math.max(1.0, radius - 2.0);
            double x = center.x + Math.cos(angle) * distance;
            double z = center.z + Math.sin(angle) * distance;
            Integer y = ground(level, (int) Math.floor(x), (int) Math.floor(center.y), (int) Math.floor(z));
            if (y == null) {
                continue;
            }
            EntityType<?> type = types.get(typeIndex % types.size());
            Entity entity = type.create(level);
            if (!(entity instanceof AmemaruMob mob) || mob instanceof AmemaruBoss) {
                if (entity != null) {
                    entity.discard();
                }
                typeIndex++;
                continue;
            }
            typeIndex++;
            mob.moveTo(Math.floor(x) + 0.5, y, Math.floor(z) + 0.5, random.nextFloat() * 360.0F, 0.0F);
            mob.setHome(BlockPos.containing(mob.position()));
            mob.setTransient(true);
            mob.addTag(TAG);
            if (level.addFreshEntity(mob)) {
                mobs.add(mob);
            }
        }
        return mobs;
    }

    /** {@code y0} の上下（+4〜−8）で、足もとが固く、2マス空いている高さ（なければ null）。 */
    @Nullable
    private static Integer ground(ServerLevel level, int x, int y0, int z) {
        for (int y = y0 + 4; y >= y0 - 8; y--) {
            BlockPos feet = new BlockPos(x, y, z);
            BlockState below = level.getBlockState(feet.below());
            if (!below.isAir() && below.getFluidState().isEmpty() && below.isFaceSturdy(level, feet.below(), net.minecraft.core.Direction.UP)
                    && open(level, feet) && open(level, feet.above())) {
                return y;
            }
        }
        return null;
    }

    private static boolean open(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getCollisionShape(level, pos).isEmpty() && level.getFluidState(pos).isEmpty();
    }

    // ---------------------------------------------------------------- 動かす

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        long perfStart = Perf.begin(PERF_TICK);
        try {
            onServerTickTimed(event);
        } finally {
            Perf.end(PERF_TICK, perfStart);
        }
    }

    private static final Perf.Key PERF_TICK = Perf.key(PerfStress.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        Run current = run;
        if (event.phase != TickEvent.Phase.END || current == null) {
            return;
        }
        MinecraftServer server = event.getServer();
        if (server.getTickCount() >= current.endTick) {
            stop(server, false);
            return;
        }
        if (current.fxPerSecond <= 0) {
            return;
        }
        current.fxCarry += current.fxPerSecond / 20.0;
        int send = (int) Math.floor(current.fxCarry);
        current.fxCarry -= send;
        List<jp.amemaru.lostconnection.job.def.SkillDef> skills = SkillRegistry.get().skills();
        if (skills.isEmpty()) {
            return;
        }
        RandomSource random = current.level.getRandom();
        for (int i = 0; i < send; i++) {
            Vec3 from = randomPoint(current, random);
            Vec3 to = randomPoint(current, random);
            int skill = random.nextInt(skills.size());
            new SkillFxS2C(SkillFxS2C.Phase.RELEASE, -1, skill, from, to, 2.0F + random.nextFloat() * 3.0F, 10, new int[0])
                    .sendNear(current.level.dimension(), from);
        }
    }

    private static Vec3 randomPoint(Run current, RandomSource random) {
        double angle = random.nextDouble() * Math.PI * 2.0;
        double distance = Math.sqrt(random.nextDouble()) * current.radius;
        return new Vec3(current.center.x + Math.cos(angle) * distance, current.center.y + 1.0, current.center.z + Math.sin(angle) * distance);
    }

    /** 1秒ごと（{@link PerfService#afterSecond}）：10秒ごとに途中の数字を出す。 */
    static void afterSecond(MinecraftServer server) {
        Run current = run;
        if (current == null) {
            return;
        }
        current.secondsDone++;
        int alive = alive();
        current.peakEnemies = Math.max(current.peakEnemies, alive);
        if (current.secondsDone % 10 != 0 || current.source == null) {
            return;
        }
        Perf.Window window = Perf.window(10);
        long left = Math.max(0L, (current.endTick - server.getTickCount()) / 20L);
        CommandSourceStack source = current.source;
        source.sendSuccess(() -> Component.translatable("commands.amemaru.perf.stress.progress", left, Perf.ms(window.avgTickMs()),
                Perf.ms(window.maxTickMs()), alive).withStyle(PerfService.tickColor(window.avgTickMs())), false);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        stop(event.getServer(), true);
    }

    // ---------------------------------------------------------------- ダメージにしない

    /** 負荷のテストの敵の攻撃は、ダメージにしない。 */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        Entity attacker = event.getSource().getEntity();
        Entity direct = event.getSource().getDirectEntity();
        if (isStress(attacker) || isStress(direct)) {
            event.setCanceled(true);
        }
    }
}
