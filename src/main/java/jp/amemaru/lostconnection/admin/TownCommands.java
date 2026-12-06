package jp.amemaru.lostconnection.admin;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.town.MessageBoardService;
import jp.amemaru.lostconnection.town.RecallBellService;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * 17日目の街のできごとの管理者のコマンド（12月7日。Phase 8 その16の2）。
 *
 * <ul>
 *   <li>{@code /amemaru admin board list}：寄せ書きの一覧（隠しているものも）・{@code hide <名前>}・{@code show <名前>}：隠す・戻す・
 *       {@code clear}：空にする・{@code write <人> <ことば>}：その人として書く（日と、書きなおしの間を見ない。確かめ・CI の写真）・
 *       {@code open <人>}：寄せ書きの画面を開く（大結晶から離れていても）</li>
 *   <li>{@code /amemaru admin bell status}：呼び戻しの鐘をだれに託したか・{@code reset}：台帳を空にする・{@code give <人>}：その人に託す・
 *       {@code ceremony <人>}：セレナとの会話の終わりと同じ（クエストを終えていれば、鐘を鳴らす場面）</li>
 * </ul>
 */
public final class TownCommands {
    private TownCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> boardCommand() {
        return Commands.literal("board")
                .then(Commands.literal("list").executes(ctx -> {
                    for (Component line : MessageBoardService.describe(ctx.getSource().getServer())) {
                        ctx.getSource().sendSuccess(() -> line, false);
                    }
                    return 1;
                }))
                .then(Commands.literal("hide").then(Commands.argument("name", StringArgumentType.word()).executes(ctx -> {
                    String name = StringArgumentType.getString(ctx, "name");
                    boolean ok = MessageBoardService.setHidden(ctx.getSource().getServer(), name, true);
                    AdminCommands.log(ctx.getSource(), "board hide " + name);
                    ctx.getSource().sendSuccess(() -> Component.translatable(ok ? "commands.amemaru.board.hide" : "commands.amemaru.board.none", name),
                            true);
                    return ok ? 1 : 0;
                })))
                .then(Commands.literal("show").then(Commands.argument("name", StringArgumentType.word()).executes(ctx -> {
                    String name = StringArgumentType.getString(ctx, "name");
                    boolean ok = MessageBoardService.setHidden(ctx.getSource().getServer(), name, false);
                    AdminCommands.log(ctx.getSource(), "board show " + name);
                    ctx.getSource().sendSuccess(() -> Component.translatable(ok ? "commands.amemaru.board.show" : "commands.amemaru.board.none", name),
                            true);
                    return ok ? 1 : 0;
                })))
                .then(Commands.literal("open").then(Commands.argument("target", EntityArgument.player()).executes(ctx -> {
                    MessageBoardService.open(EntityArgument.getPlayer(ctx, "target"));
                    return 1;
                })))
                .then(Commands.literal("clear").executes(ctx -> {
                    MessageBoardService.Board.get(ctx.getSource().getServer()).clear();
                    AdminCommands.log(ctx.getSource(), "board clear");
                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.board.clear"), true);
                    return 1;
                }))
                .then(Commands.literal("write").then(Commands.argument("target", EntityArgument.player())
                        .then(Commands.argument("text", StringArgumentType.greedyString()).executes(ctx -> {
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                            String text = StringArgumentType.getString(ctx, "text");
                            MessageBoardService.Result result = MessageBoardService.write(target, text, true);
                            AdminCommands.log(ctx.getSource(), "board write " + target.getGameProfile().getName() + " " + text);
                            ctx.getSource().sendSuccess(() -> result == MessageBoardService.Result.OK
                                    ? Component.translatable("commands.amemaru.board.wrote", target.getDisplayName())
                                    : Component.translatable("commands.amemaru.board.refused", result.name()), true);
                            return result == MessageBoardService.Result.OK ? 1 : 0;
                        }))));
    }

    static LiteralArgumentBuilder<CommandSourceStack> bellCommand() {
        return Commands.literal("bell")
                .then(Commands.literal("status").executes(ctx -> {
                    RecallBellService.Ledger ledger = RecallBellService.Ledger.get(ctx.getSource().getServer());
                    Component who = ledger.given() ? Component.translatable("commands.amemaru.recall_bell.holder", ledger.holderName(), ledger.day())
                            : Component.translatable("commands.amemaru.recall_bell.nobody");
                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.recall_bell.status", who), false);
                    return 1;
                }))
                .then(Commands.literal("reset").executes(ctx -> {
                    RecallBellService.Ledger.get(ctx.getSource().getServer()).clear();
                    AdminCommands.log(ctx.getSource(), "bell reset");
                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.recall_bell.reset"), true);
                    return 1;
                }))
                .then(Commands.literal("give").then(Commands.argument("target", EntityArgument.player()).executes(ctx -> {
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                    boolean done = RecallBellService.give(target, PlayerDataCapability.get(target).orElse(null));
                    AdminCommands.log(ctx.getSource(), "bell give " + target.getGameProfile().getName());
                    ctx.getSource().sendSuccess(() -> done ? Component.translatable("commands.amemaru.recall_bell.given", target.getDisplayName())
                            : Component.translatable("commands.amemaru.recall_bell.not_given"), true);
                    return done ? 1 : 0;
                })))
                .then(Commands.literal("ceremony").then(Commands.argument("target", EntityArgument.player()).executes(ctx -> {
                    RecallBellService.ceremony(EntityArgument.getPlayer(ctx, "target"));
                    return 1;
                })));
    }
}
