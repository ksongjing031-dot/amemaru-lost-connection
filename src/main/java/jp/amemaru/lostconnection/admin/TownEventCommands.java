package jp.amemaru.lostconnection.admin;

import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import jp.amemaru.lostconnection.town.events.ContestService;
import jp.amemaru.lostconnection.town.events.DeliveryDef;
import jp.amemaru.lostconnection.town.events.DeliveryDefs;
import jp.amemaru.lostconnection.town.events.DeliveryService;
import jp.amemaru.lostconnection.town.events.ProgramService;
import jp.amemaru.lostconnection.town.events.TownEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;

import java.util.Map;
import java.util.UUID;

/**
 * 管理者のコマンド：日程表の催し（12月21日。{@link TownEvents}）。催しをひらく・おひらきにするのは {@code event start|stop}。
 *
 * <ul>
 *   <li>{@code townevent}：全員納品・品評会・出し物・一日の催しのようす</li>
 *   <li>{@code townevent open <人> [タブ]}：催しの受付の画面を開く（どこでも）</li>
 *   <li>{@code townevent delivery add <全員納品> <品> <数>}：納めたことにする（だれの分にも数えない）・
 *       {@code delivery finish <全員納品>}：今すぐ達成にする・{@code delivery reset <全員納品>}：記録を消す</li>
 *   <li>{@code townevent contest remove <名前>}：その人の出品を外す・{@code contest reset}：品評会を初めに戻す</li>
 *   <li>{@code townevent program next}：次の出し物を全員の画面に出す・{@code program hide|show <名前>}・{@code program reset}</li>
 *   <li>{@code townevent reset}：一日の催し（帰還祭・お披露目・講義・大結晶前の会話）の記録を消す</li>
 * </ul>
 */
public final class TownEventCommands {
    private static final SuggestionProvider<CommandSourceStack> DELIVERIES = (ctx, builder) ->
            SharedSuggestionProvider.suggestResource(DeliveryDefs.all().keySet(), builder);
    private static final SuggestionProvider<CommandSourceStack> TABS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(TownEvents.TABS, builder);

    private TownEventCommands() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> townEventCommand() {
        return Commands.literal("townevent")
                .executes(c -> status(c.getSource()))
                .then(Commands.literal("open")
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(c -> {
                                    TownEvents.open(EntityArgument.getPlayer(c, "target"), "delivery", true);
                                    return 1;
                                })
                                .then(Commands.argument("tab", StringArgumentType.word()).suggests(TABS)
                                        .executes(c -> {
                                            TownEvents.open(EntityArgument.getPlayer(c, "target"), StringArgumentType.getString(c, "tab"), true);
                                            return 1;
                                        }))))
                .then(Commands.literal("delivery")
                        .then(Commands.literal("add")
                                .then(Commands.argument("delivery", ResourceLocationArgument.id()).suggests(DELIVERIES)
                                        .then(Commands.argument("item", ResourceLocationArgument.id())
                                                .then(Commands.argument("count", LongArgumentType.longArg(-1_000_000L, 1_000_000L))
                                                        .executes(c -> deliveryAdd(c.getSource(), ResourceLocationArgument.getId(c, "delivery"),
                                                                ResourceLocationArgument.getId(c, "item"), LongArgumentType.getLong(c, "count")))))))
                        .then(Commands.literal("finish")
                                .then(Commands.argument("delivery", ResourceLocationArgument.id()).suggests(DELIVERIES)
                                        .executes(c -> deliveryFinish(c.getSource(), ResourceLocationArgument.getId(c, "delivery")))))
                        .then(Commands.literal("reset")
                                .then(Commands.argument("delivery", ResourceLocationArgument.id()).suggests(DELIVERIES)
                                        .executes(c -> deliveryReset(c.getSource(), ResourceLocationArgument.getId(c, "delivery"))))))
                .then(Commands.literal("contest")
                        .then(Commands.literal("remove")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(c -> contestRemove(c.getSource(), StringArgumentType.getString(c, "name")))))
                        .then(Commands.literal("reset")
                                .executes(c -> {
                                    ContestService.reset(c.getSource().getServer());
                                    c.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.townevent.contest_reset"), true);
                                    return 1;
                                })))
                .then(Commands.literal("program")
                        .then(Commands.literal("next")
                                .executes(c -> programNext(c.getSource())))
                        .then(Commands.literal("hide")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(c -> programHide(c.getSource(), StringArgumentType.getString(c, "name"), true))))
                        .then(Commands.literal("show")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(c -> programHide(c.getSource(), StringArgumentType.getString(c, "name"), false))))
                        .then(Commands.literal("reset")
                                .executes(c -> {
                                    ProgramService.reset(c.getSource().getServer());
                                    c.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.townevent.program_reset"), true);
                                    return 1;
                                })))
                .then(Commands.literal("reset")
                        .executes(c -> {
                            TownEvents.reset(c.getSource().getServer());
                            c.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.townevent.reset"), true);
                            return 1;
                        }));
    }

    private static int status(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        source.sendSuccess(() -> Component.translatable("commands.amemaru.townevent.head"), false);
        for (DeliveryDef def : DeliveryDefs.ordered()) {
            DeliveryService.Entry e = DeliveryService.Data.get(server).entry(def.id());
            StringBuilder items = new StringBuilder();
            for (DeliveryDef.Goal g : def.items()) {
                if (items.length() > 0) {
                    items.append("・");
                }
                items.append(g.item().getPath()).append(' ').append(e.delivered(g.item())).append('/').append(DeliveryService.goal(server, g));
            }
            source.sendSuccess(() -> Component.translatable("commands.amemaru.townevent.delivery_line", def.order(), def.name(),
                    def.startDay(), def.endDay(), DeliveryService.status(server, def), DeliveryService.percent(server, def), items.toString()), false);
        }
        ContestService.Data contest = ContestService.Data.get(server);
        StringBuilder entries = new StringBuilder();
        for (ContestService.Category c : ContestService.Category.values()) {
            if (entries.length() > 0) {
                entries.append("・");
            }
            entries.append(c.id()).append(' ').append(contest.entries(c).size()).append('/').append(contest.votes(c).size());
        }
        source.sendSuccess(() -> Component.translatable("commands.amemaru.townevent.contest_line", ContestService.phase(server),
                entries.toString()), false);
        source.sendSuccess(() -> Component.translatable("commands.amemaru.townevent.program_line", ProgramService.phase(server),
                ProgramService.ordered(server).size()), false);
        for (ProgramService.Program p : ProgramService.ordered(server)) {
            source.sendSuccess(() -> Component.literal("  " + (p.hidden() ? "[隠] " : "") + (p.presented() ? "[済] " : "") + p.name()
                    + "「" + p.text() + "」"), false);
        }
        for (String id : new String[]{TownEvents.MEMORY_FESTIVAL, TownEvents.JOB_SHOWCASE, TownEvents.LECTURE, TownEvents.CRYSTAL_NIGHT}) {
            source.sendSuccess(() -> Component.translatable("commands.amemaru.townevent.event_line", id, Component.translatable("event.amemaru." + id),
                    Component.translatable(EventCommands.running(server, id) ? "command.amemaru.event.state_on" : "command.amemaru.event.state_off")),
                    false);
        }
        return 1;
    }

    private static DeliveryDef delivery(CommandSourceStack source, ResourceLocation id) {
        DeliveryDef def = DeliveryDefs.get(id);
        if (def == null) {
            source.sendFailure(Component.translatable("commands.amemaru.townevent.unknown_delivery", id.toString()));
        }
        return def;
    }

    private static int deliveryAdd(CommandSourceStack source, ResourceLocation id, ResourceLocation item, long count) {
        DeliveryDef def = delivery(source, id);
        if (def == null) {
            return 0;
        }
        boolean known = false;
        for (DeliveryDef.Goal g : def.items()) {
            known |= g.item().equals(item);
        }
        if (!known) {
            source.sendFailure(Component.translatable("commands.amemaru.townevent.unknown_item", item.toString()));
            return 0;
        }
        DeliveryService.adminAdd(source.getServer(), def, item, count);
        source.sendSuccess(() -> Component.translatable("commands.amemaru.townevent.delivery_added", def.name(), item.toString(), count,
                DeliveryService.percent(source.getServer(), def)), true);
        return 1;
    }

    private static int deliveryFinish(CommandSourceStack source, ResourceLocation id) {
        DeliveryDef def = delivery(source, id);
        if (def == null) {
            return 0;
        }
        if (!DeliveryService.complete(source.getServer(), def)) {
            source.sendFailure(Component.translatable("commands.amemaru.townevent.delivery_already", def.name()));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.amemaru.townevent.delivery_finished", def.name()), true);
        return 1;
    }

    private static int deliveryReset(CommandSourceStack source, ResourceLocation id) {
        DeliveryDef def = delivery(source, id);
        if (def == null) {
            return 0;
        }
        DeliveryService.reset(source.getServer(), def);
        source.sendSuccess(() -> Component.translatable("commands.amemaru.townevent.delivery_reset", def.name()), true);
        return 1;
    }

    private static int contestRemove(CommandSourceStack source, String name) {
        MinecraftServer server = source.getServer();
        ContestService.Data data = ContestService.Data.get(server);
        UUID who = null;
        for (ContestService.Category c : ContestService.Category.values()) {
            for (Map.Entry<UUID, ContestService.Entry> e : data.entries(c).entrySet()) {
                if (e.getValue().name().equalsIgnoreCase(name)) {
                    who = e.getKey();
                }
            }
        }
        if (who == null || !ContestService.adminRemove(server, who, null)) {
            source.sendFailure(Component.translatable("commands.amemaru.townevent.not_found", name));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.amemaru.townevent.contest_removed", name), true);
        return 1;
    }

    private static int programNext(CommandSourceStack source) {
        ProgramService.Program p = ProgramService.next(source.getServer());
        if (p == null) {
            source.sendFailure(Component.translatable("commands.amemaru.townevent.program_none"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.amemaru.townevent.program_next", p.name(), p.text()), true);
        return 1;
    }

    private static int programHide(CommandSourceStack source, String name, boolean hidden) {
        if (!ProgramService.setHidden(source.getServer(), name, hidden)) {
            source.sendFailure(Component.translatable("commands.amemaru.townevent.not_found", name));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable(hidden ? "commands.amemaru.townevent.program_hidden"
                : "commands.amemaru.townevent.program_shown", name), true);
        return 1;
    }
}
