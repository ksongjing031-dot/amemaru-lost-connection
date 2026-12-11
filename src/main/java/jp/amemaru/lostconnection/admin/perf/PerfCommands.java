package jp.amemaru.lostconnection.admin.perf;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import jp.amemaru.lostconnection.admin.AdminCommands;
import jp.amemaru.lostconnection.core.perf.NetStats;
import jp.amemaru.lostconnection.core.perf.Perf;
import jp.amemaru.lostconnection.tower.TowerEnemyCap;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 12月12日（Phase 9 その1）：{@code /amemaru admin perf}（負荷を測る。Phase 0-B 11章）【補完】。
 *
 * <ul>
 *   <li>{@code perf [秒]}：直近の負荷（初期5秒。1〜59）：1tickの時間・このModの処理・人・敵・通信・粒・チャンク・メモリ</li>
 *   <li>{@code perf top [秒]}：重い処理・敵の種類・通信の種類の上位</li>
 *   <li>{@code perf watch on|off}：画面の下に1秒ごとに1行</li>
 *   <li>{@code perf log on [秒]|off}：記録をファイルに（{@link PerfService}）</li>
 *   <li>{@code perf stress <敵の数> <秒> [演出の数]|stop}：負荷のテスト（{@link PerfStress}）</li>
 * </ul>
 */
public final class PerfCommands {
    public static final int DEFAULT_SECONDS = 5;
    public static final int TOP = 10;

    private PerfCommands() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> perfCommand() {
        return Commands.literal("perf")
                .executes(c -> report(c.getSource(), DEFAULT_SECONDS))
                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, Perf.SECONDS - 1))
                        .executes(c -> report(c.getSource(), IntegerArgumentType.getInteger(c, "seconds"))))
                .then(Commands.literal("top")
                        .executes(c -> top(c.getSource(), DEFAULT_SECONDS))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(1, Perf.SECONDS - 1))
                                .executes(c -> top(c.getSource(), IntegerArgumentType.getInteger(c, "seconds")))))
                .then(Commands.literal("watch")
                        .then(Commands.literal("on").executes(c -> watch(c.getSource(), true)))
                        .then(Commands.literal("off").executes(c -> watch(c.getSource(), false))))
                .then(Commands.literal("log")
                        .executes(c -> logStatus(c.getSource()))
                        .then(Commands.literal("on")
                                .executes(c -> logOn(c.getSource(), 10))
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 600))
                                        .executes(c -> logOn(c.getSource(), IntegerArgumentType.getInteger(c, "seconds")))))
                        .then(Commands.literal("off").executes(c -> logOff(c.getSource()))))
                .then(Commands.literal("stress")
                        .then(Commands.literal("stop").executes(c -> stressStop(c.getSource())))
                        .then(Commands.argument("count", IntegerArgumentType.integer(1, PerfStress.MAX_COUNT))
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(5, PerfStress.MAX_SECONDS))
                                        .executes(c -> stress(c.getSource(), IntegerArgumentType.getInteger(c, "count"),
                                                IntegerArgumentType.getInteger(c, "seconds"), 0))
                                        .then(Commands.argument("fx", IntegerArgumentType.integer(0, PerfStress.MAX_FX))
                                                .executes(c -> stress(c.getSource(), IntegerArgumentType.getInteger(c, "count"),
                                                        IntegerArgumentType.getInteger(c, "seconds"),
                                                        IntegerArgumentType.getInteger(c, "fx")))))));
    }

    // ---------------------------------------------------------------- perf [秒]

    private static int report(CommandSourceStack source, int seconds) {
        if (Perf.seconds() == 0L) {
            source.sendFailure(Component.translatable("commands.amemaru.perf.waiting"));
            return 0;
        }
        for (Component line : reportLines(source.getServer(), seconds)) {
            source.sendSuccess(() -> line, false);
        }
        return 1;
    }

    /** いまの負荷の行（GameTest からも見る）。 */
    public static List<Component> reportLines(MinecraftServer server, int seconds) {
        Perf.Window window = Perf.window(seconds);
        PerfService.Census census = PerfService.census(server);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("commands.amemaru.perf.title", window.seconds(), window.ticks()).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("commands.amemaru.perf.tick", Perf.ms(window.avgTickMs()), Perf.ms(window.p95TickMs()),
                Perf.ms(window.maxTickMs()), Perf.ms(PerfService.LIMIT_MS), String.format(Locale.ROOT, "%.1f", window.tps()))
                .withStyle(PerfService.tickColor(window.avgTickMs())));
        lines.add(Component.translatable("commands.amemaru.perf.mod", Perf.ms(window.perTickMs(window.serverNanos())),
                Perf.ms(window.perTickMs(window.playerNanos())), Perf.ms(window.perTickMs(window.enemyNanos())),
                String.format(Locale.ROOT, "%.0f", window.enemyAverage()), String.format(Locale.ROOT, "%.3fms", window.enemyPerMobMs()))
                .withStyle(ChatFormatting.WHITE));
        lines.add(Component.translatable("commands.amemaru.perf.people", census.players, people(census)).withStyle(ChatFormatting.WHITE));
        MutableComponent enemies = Component.empty();
        enemies.append(Component.translatable("commands.amemaru.perf.place.town", census.enemiesTown));
        enemies.append("・").append(Component.translatable("commands.amemaru.perf.place.tower", census.enemiesTower));
        enemies.append("・").append(Component.translatable("commands.amemaru.perf.place.other",
                census.enemies - census.enemiesTown - census.enemiesTower));
        enemies.append("・").append(Component.translatable("commands.amemaru.perf.place.boss", census.bosses));
        if (census.stress > 0) {
            enemies.append("・").append(Component.translatable("commands.amemaru.perf.place.stress", census.stress));
        }
        lines.add(Component.translatable("commands.amemaru.perf.enemies", census.enemies, enemies, PerfService.towerCount(server),
                PerfService.cap(TowerEnemyCap.cap()), TowerEnemyCap.blocked()).withStyle(ChatFormatting.WHITE));
        double perPlayer = census.players == 0 ? 0.0 : window.perSecond(window.modBytes()) / census.players;
        lines.add(Component.translatable("commands.amemaru.perf.net", PerfService.whole(window.perSecond(window.modCount())),
                PerfService.kb(window.perSecond(window.modBytes())), PerfService.kb(perPlayer)).withStyle(ChatFormatting.WHITE));
        lines.add(Component.translatable("commands.amemaru.perf.vanilla", PerfService.whole(window.perSecond(window.particleCount())),
                PerfService.whole(window.perSecond(window.vanillaCount()))).withStyle(ChatFormatting.WHITE));
        lines.add(Component.translatable("commands.amemaru.perf.chunks", census.chunks,
                Component.empty().append(Component.translatable("commands.amemaru.perf.place.town", census.chunksTown))
                        .append("・").append(Component.translatable("commands.amemaru.perf.place.tower", census.chunksTower))
                        .append("・").append(Component.translatable("commands.amemaru.perf.place.other",
                                census.chunks - census.chunksTown - census.chunksTower)),
                census.entities).withStyle(ChatFormatting.WHITE));
        lines.add(Component.translatable("commands.amemaru.perf.memory", PerfService.gb(census.memoryUsed), PerfService.gb(census.memoryMax),
                window.gcCount(), window.gcMillis() + "ms").withStyle(ChatFormatting.WHITE));
        lines.add(Component.translatable("commands.amemaru.perf.hint").withStyle(ChatFormatting.GRAY));
        return lines;
    }

    private static Component people(PerfService.Census census) {
        MutableComponent text = Component.empty();
        text.append(Component.translatable("commands.amemaru.perf.place.town", census.playersTown));
        MutableComponent tower = Component.translatable("commands.amemaru.perf.place.tower", census.playersTower);
        if (!census.floorPlayers.isEmpty()) {
            MutableComponent floors = Component.empty();
            boolean first = true;
            for (Map.Entry<Integer, Integer> entry : census.floorPlayers.entrySet()) {
                if (!first) {
                    floors.append("・");
                }
                first = false;
                floors.append(Component.translatable("commands.amemaru.perf.place.floor", entry.getKey(), entry.getValue()));
            }
            tower.append("（").append(floors).append("）");
        }
        text.append("・").append(tower);
        text.append("・").append(Component.translatable("commands.amemaru.perf.place.other",
                census.players - census.playersTown - census.playersTower));
        return text;
    }

    // ---------------------------------------------------------------- perf top [秒]

    private static int top(CommandSourceStack source, int seconds) {
        if (Perf.seconds() == 0L) {
            source.sendFailure(Component.translatable("commands.amemaru.perf.waiting"));
            return 0;
        }
        for (Component line : topLines(source.getServer(), seconds)) {
            source.sendSuccess(() -> line, false);
        }
        return 1;
    }

    /** 重い処理・敵の種類・通信の種類の上位の行（GameTest からも見る）。 */
    public static List<Component> topLines(MinecraftServer server, int seconds) {
        Perf.Window window = Perf.window(seconds);
        PerfService.Census census = PerfService.census(server);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("commands.amemaru.perf.top.systems", window.seconds()).withStyle(ChatFormatting.GOLD));
        int rank = 0;
        for (Perf.KeyTime time : window.keys()) {
            if (rank >= TOP) {
                break;
            }
            rank++;
            Component kind = Component.translatable(time.key().kind() == Perf.Kind.SERVER ? "commands.amemaru.perf.kind.server"
                    : "commands.amemaru.perf.kind.player");
            lines.add(Component.translatable("commands.amemaru.perf.top.system", rank, PerfService.keyName(time.key()),
                    Perf.ms(window.perTickMs(time.nanos())), kind, Perf.ms(time.peak() / 1.0E6)).withStyle(ChatFormatting.WHITE));
        }
        if (rank == 0) {
            lines.add(Component.translatable("commands.amemaru.perf.top.none").withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("commands.amemaru.perf.top.enemies").withStyle(ChatFormatting.GOLD));
        rank = 0;
        for (Perf.EnemyTime time : window.enemies()) {
            if (rank >= TOP) {
                break;
            }
            rank++;
            ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(time.type());
            double average = window.ticks() == 0L ? 0.0 : time.ticks() / (double) window.ticks();
            double perMob = time.ticks() == 0L ? 0.0 : time.nanos() / 1.0E6 / time.ticks();
            lines.add(Component.translatable("commands.amemaru.perf.top.enemy", rank, time.type().getDescription(),
                    Perf.ms(window.perTickMs(time.nanos())), String.format(Locale.ROOT, "%.1f", average),
                    String.format(Locale.ROOT, "%.3fms", perMob)).withStyle(ChatFormatting.WHITE)
                    .append(Component.literal(id == null ? "" : "  " + id).withStyle(ChatFormatting.DARK_GRAY)));
        }
        if (rank == 0) {
            lines.add(Component.translatable("commands.amemaru.perf.top.none").withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("commands.amemaru.perf.top.net").withStyle(ChatFormatting.GOLD));
        rank = 0;
        for (NetStats.Row row : window.mod()) {
            if (rank >= TOP) {
                break;
            }
            rank++;
            lines.add(Component.translatable("commands.amemaru.perf.top.net_row", rank, row.name(),
                    PerfService.whole(window.perSecond(row.count())), PerfService.kb(window.perSecond(row.bytes())))
                    .withStyle(ChatFormatting.WHITE));
        }
        if (rank == 0) {
            lines.add(Component.translatable("commands.amemaru.perf.top.none").withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("commands.amemaru.perf.top.vanilla").withStyle(ChatFormatting.GOLD));
        rank = 0;
        for (NetStats.Row row : window.vanilla()) {
            if (rank >= TOP) {
                break;
            }
            rank++;
            lines.add(Component.translatable("commands.amemaru.perf.top.vanilla_row", rank, row.name(),
                    PerfService.whole(window.perSecond(row.count()))).withStyle(ChatFormatting.WHITE));
        }
        if (rank == 0) {
            lines.add(Component.translatable("commands.amemaru.perf.top.none").withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("commands.amemaru.perf.top.census", census.enemies, census.entities).withStyle(ChatFormatting.GRAY));
        return lines;
    }

    // ---------------------------------------------------------------- perf watch

    private static int watch(CommandSourceStack source, boolean on) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("commands.amemaru.perf.player_only"));
            return 0;
        }
        PerfService.watch(player, on);
        source.sendSuccess(() -> Component.translatable(on ? "commands.amemaru.perf.watch.on" : "commands.amemaru.perf.watch.off")
                .withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    // ---------------------------------------------------------------- perf log

    private static int logStatus(CommandSourceStack source) {
        Path file = PerfService.logFile();
        if (file == null) {
            source.sendSuccess(() -> Component.translatable("commands.amemaru.perf.log.none").withStyle(ChatFormatting.GRAY), false);
            return 0;
        }
        String name = PerfService.folder(source.getServer()).relativize(file).toString();
        source.sendSuccess(() -> Component.translatable("commands.amemaru.perf.log.already", name).withStyle(ChatFormatting.YELLOW), false);
        return 1;
    }

    private static int logOn(CommandSourceStack source, int seconds) {
        StringBuilder problem = new StringBuilder();
        Path file = PerfService.startLog(source.getServer(), seconds, source.getTextName(), problem);
        if (file == null) {
            if (PerfService.logFile() != null) {
                source.sendFailure(Component.translatable("commands.amemaru.perf.log.already", problem.toString()));
            } else {
                source.sendFailure(Component.translatable("commands.amemaru.perf.log.failed", problem.toString()));
            }
            return 0;
        }
        String name = "generated/amemaru/" + PerfService.FOLDER + "/" + file.getFileName();
        AdminCommands.log(source, "perf log on " + seconds + " -> " + file.getFileName());
        source.sendSuccess(() -> Component.translatable("commands.amemaru.perf.log.on", seconds, name).withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int logOff(CommandSourceStack source) {
        Path file = PerfService.logFile();
        List<Component> lines = PerfService.stopLog(source.getServer());
        if (lines == null || file == null) {
            source.sendFailure(Component.translatable("commands.amemaru.perf.log.none"));
            return 0;
        }
        String name = "generated/amemaru/" + PerfService.FOLDER + "/" + file.getFileName();
        AdminCommands.log(source, "perf log off " + file.getFileName());
        source.sendSuccess(() -> Component.translatable("commands.amemaru.perf.log.off", name).withStyle(ChatFormatting.GREEN), true);
        for (Component line : lines) {
            source.sendSuccess(() -> line, false);
        }
        return 1;
    }

    // ---------------------------------------------------------------- perf stress

    private static int stress(CommandSourceStack source, int count, int seconds, int fx) {
        ServerLevel level = source.getLevel();
        Vec3 center = source.getPosition();
        int spawned = PerfStress.start(source, level, center, count, seconds, fx);
        if (spawned < 0) {
            return 0;
        }
        AdminCommands.log(source, String.format(Locale.ROOT, "perf stress %d %d %d (spawned %d at %s %.0f %.0f %.0f)", count, seconds, fx,
                spawned, level.dimension().location(), center.x, center.y, center.z));
        return spawned;
    }

    private static int stressStop(CommandSourceStack source) {
        if (!PerfStress.stop(source.getServer(), true)) {
            source.sendFailure(Component.translatable("commands.amemaru.perf.stress.none"));
            return 0;
        }
        AdminCommands.log(source, "perf stress stop");
        return 1;
    }
}
