package jp.amemaru.lostconnection.admin;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import jp.amemaru.lostconnection.connection.ConnectionService;
import jp.amemaru.lostconnection.raid.RaidCity;
import jp.amemaru.lostconnection.raid.RaidDef;
import jp.amemaru.lostconnection.raid.RaidDefs;
import jp.amemaru.lostconnection.raid.TownRaidEvent;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * 管理者のコマンド：街の襲撃（Phase 8。11月30日）。ふだんは {@code event start town_raid}（今の進行日に合う回）で始める。
 *
 * <ul>
 *   <li>{@code raid start [襲撃] [分] [始まるまでの秒]}：回を決めて始める</li>
 *   <li>{@code raid stop}：報酬なしで取りやめる。{@code raid finish held|failed}：結果を決めて今すぐ終える（報酬・記録・物語あり）</li>
 *   <li>{@code raid status}：今のようす</li>
 *   <li>{@code raid crystal <割合>}・{@code raid pillar <柱> <割合>}（0で折る）・{@code raid lamps dark <数>}・{@code raid lamps light}・
 *       {@code raid wave}（次の波を今すぐ）：確かめるための操作</li>
 *   <li>{@code raid dim clear}：襲撃の失敗で下がった輝きを、今すぐ戻す</li>
 * </ul>
 */
public final class RaidCommands {
    private static final SuggestionProvider<CommandSourceStack> RAIDS = (ctx, builder) -> {
        List<String> ids = new ArrayList<>();
        for (RaidDef def : RaidDefs.ordered()) {
            ids.add(def.id().toString());
        }
        return SharedSuggestionProvider.suggest(ids, builder);
    };
    private static final SuggestionProvider<CommandSourceStack> PILLARS = (ctx, builder) -> {
        List<String> ids = new ArrayList<>();
        RaidCity city = RaidCity.current();
        if (city != null) {
            city.pillars().forEach(p -> ids.add(p.id()));
        }
        return SharedSuggestionProvider.suggest(ids, builder);
    };

    private RaidCommands() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> raidCommand() {
        return Commands.literal("raid")
                .then(Commands.literal("start")
                        .executes(c -> start(c.getSource(), null, 0, -1))
                        .then(Commands.argument("raid", ResourceLocationArgument.id()).suggests(RAIDS)
                                .executes(c -> start(c.getSource(), ResourceLocationArgument.getId(c, "raid"), 0, -1))
                                .then(Commands.argument("minutes", IntegerArgumentType.integer(1, 120))
                                        .executes(c -> start(c.getSource(), ResourceLocationArgument.getId(c, "raid"),
                                                IntegerArgumentType.getInteger(c, "minutes"), -1))
                                        .then(Commands.argument("countdown", IntegerArgumentType.integer(0, 600))
                                                .executes(c -> start(c.getSource(), ResourceLocationArgument.getId(c, "raid"),
                                                        IntegerArgumentType.getInteger(c, "minutes"), IntegerArgumentType.getInteger(c, "countdown")))))))
                .then(Commands.literal("stop").executes(c -> stop(c.getSource())))
                .then(Commands.literal("finish")
                        .then(Commands.literal("held").executes(c -> finish(c.getSource(), true)))
                        .then(Commands.literal("failed").executes(c -> finish(c.getSource(), false))))
                .then(Commands.literal("status").executes(c -> status(c.getSource())))
                .then(Commands.literal("crystal")
                        .then(Commands.argument("percent", IntegerArgumentType.integer(0, 100))
                                .executes(c -> crystal(c.getSource(), IntegerArgumentType.getInteger(c, "percent")))))
                .then(Commands.literal("pillar")
                        .then(Commands.argument("pillar", StringArgumentType.word()).suggests(PILLARS)
                                .then(Commands.argument("percent", IntegerArgumentType.integer(0, 100))
                                        .executes(c -> pillar(c.getSource(), StringArgumentType.getString(c, "pillar"),
                                                IntegerArgumentType.getInteger(c, "percent"))))))
                .then(Commands.literal("lamps")
                        .then(Commands.literal("dark")
                                .then(Commands.argument("count", IntegerArgumentType.integer(1, 200))
                                        .executes(c -> lamps(c.getSource(), IntegerArgumentType.getInteger(c, "count")))))
                        .then(Commands.literal("light").executes(c -> lamps(c.getSource(), -1))))
                .then(Commands.literal("wave").executes(c -> wave(c.getSource())))
                .then(Commands.literal("dim")
                        .then(Commands.literal("clear").executes(c -> dimClear(c.getSource()))));
    }

    private static int start(CommandSourceStack source, ResourceLocation id, int minutes, int countdown) {
        RaidDef def = null;
        if (id != null) {
            def = RaidDefs.get(id);
            if (def == null) {
                source.sendFailure(Component.translatable("command.amemaru.raid.unknown", id.toString()));
                return 0;
            }
        }
        if (!TownRaidEvent.start(source.getServer(), def, minutes, countdown)) {
            source.sendFailure(Component.translatable("command.amemaru.raid.cannot_start"));
            return 0;
        }
        AdminCommands.log(source, "raid start " + (id == null ? "(day)" : id) + " " + minutes + " " + countdown);
        source.sendSuccess(() -> Component.translatable("command.amemaru.raid.started", TownRaidEvent.current().name()), true);
        return 1;
    }

    private static int stop(CommandSourceStack source) {
        if (!TownRaidEvent.cancel(source.getServer())) {
            source.sendFailure(Component.translatable("command.amemaru.raid.not_running"));
            return 0;
        }
        AdminCommands.log(source, "raid stop");
        source.sendSuccess(() -> Component.translatable("command.amemaru.raid.stopped"), true);
        return 1;
    }

    private static int finish(CommandSourceStack source, boolean held) {
        if (!TownRaidEvent.finishNow(source.getServer(), held)) {
            source.sendFailure(Component.translatable("command.amemaru.raid.not_running"));
            return 0;
        }
        AdminCommands.log(source, "raid finish " + (held ? "held" : "failed"));
        source.sendSuccess(() -> Component.translatable("command.amemaru.raid.finished"), true);
        return 1;
    }

    private static int status(CommandSourceStack source) {
        RaidDef def = TownRaidEvent.current();
        if (def == null) {
            source.sendSuccess(() -> Component.translatable("command.amemaru.raid.none", ConnectionService.dimmed(source.getServer())
                    ? Component.translatable("command.amemaru.raid.dimmed") : Component.empty()), false);
            return 0;
        }
        StringBuilder pillars = new StringBuilder();
        RaidCity city = RaidCity.current();
        if (city != null) {
            for (RaidCity.Pillar p : city.pillars()) {
                double r = TownRaidEvent.pillarRatio(p.id());
                pillars.append(p.id()).append(':').append(r < 0 ? "-" : TownRaidEvent.pillarBroken(p.id()) ? "×" : Math.round(r * 100) + "%")
                        .append(' ');
            }
        }
        String text = pillars.toString().trim();
        source.sendSuccess(() -> Component.translatable("command.amemaru.raid.status", def.name(), Math.round(Math.max(0, TownRaidEvent.crystalRatio()) * 100),
                text, TownRaidEvent.lampCount() - TownRaidEvent.darkLamps(), TownRaidEvent.lampCount(), TownRaidEvent.liveMobs()), false);
        return 1;
    }

    private static int crystal(CommandSourceStack source, int percent) {
        if (!TownRaidEvent.setCrystal(source.getServer(), percent / 100.0)) {
            source.sendFailure(Component.translatable("command.amemaru.raid.not_running"));
            return 0;
        }
        AdminCommands.log(source, "raid crystal " + percent);
        source.sendSuccess(() -> Component.translatable("command.amemaru.raid.done"), true);
        return 1;
    }

    private static int pillar(CommandSourceStack source, String id, int percent) {
        if (!TownRaidEvent.setPillar(source.getServer(), id, percent / 100.0)) {
            source.sendFailure(Component.translatable("command.amemaru.raid.no_pillar", id));
            return 0;
        }
        AdminCommands.log(source, "raid pillar " + id + " " + percent);
        source.sendSuccess(() -> Component.translatable("command.amemaru.raid.done"), true);
        return 1;
    }

    private static int lamps(CommandSourceStack source, int count) {
        if (!TownRaidEvent.setLamps(source.getServer(), count)) {
            source.sendFailure(Component.translatable("command.amemaru.raid.not_running"));
            return 0;
        }
        AdminCommands.log(source, "raid lamps " + count);
        source.sendSuccess(() -> Component.translatable("command.amemaru.raid.done"), true);
        return 1;
    }

    private static int wave(CommandSourceStack source) {
        if (!TownRaidEvent.nextWave(source.getServer())) {
            source.sendFailure(Component.translatable("command.amemaru.raid.no_wave"));
            return 0;
        }
        AdminCommands.log(source, "raid wave");
        source.sendSuccess(() -> Component.translatable("command.amemaru.raid.done"), true);
        return 1;
    }

    private static int dimClear(CommandSourceStack source) {
        ConnectionService.clearDim(source.getServer());
        AdminCommands.log(source, "raid dim clear");
        source.sendSuccess(() -> Component.translatable("command.amemaru.raid.dim_cleared"), true);
        return 1;
    }
}
