package jp.amemaru.lostconnection.admin;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import jp.amemaru.lostconnection.equipment.UniqueService;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * ユニーク装備の台帳（12月7日。その19の3の4。Phase 0-A 23章「消えてしまった場合、管理者が台帳から復元できる【確定】」）：
 * {@code /amemaru admin unique status}・{@code restore <ユニーク> <人>}・{@code scan}・{@code forget <ユニーク>}（確かめ直すとき）。
 * 12月7日（その19の3の5）：{@code give <ユニーク> <人>}（運営からの授与。まだ誰も持っていないものだけ。虹橋の旗など）。
 */
public final class UniqueCommands {
    private static final SuggestionProvider<CommandSourceStack> IDS = (context, builder) -> {
        List<String> ids = new ArrayList<>();
        for (UniqueService.Entry e : UniqueService.ENTRIES) {
            ids.add(e.id());
        }
        return SharedSuggestionProvider.suggest(ids, builder);
    };

    private UniqueCommands() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> uniqueCommand() {
        return Commands.literal("unique")
                .then(Commands.literal("status").executes(ctx -> {
                    for (Component line : UniqueService.describe(ctx.getSource().getServer())) {
                        ctx.getSource().sendSuccess(() -> line, false);
                    }
                    return 1;
                }))
                .then(Commands.literal("scan").executes(ctx -> {
                    int n = 0;
                    for (ServerPlayer p : ctx.getSource().getServer().getPlayerList().getPlayers()) {
                        UniqueService.scan(p);
                        n++;
                    }
                    int count = n;
                    AdminCommands.log(ctx.getSource(), "unique scan (" + n + ")");
                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.unique.scanned", count), true);
                    return n;
                }))
                .then(Commands.literal("restore").then(Commands.argument("unique", StringArgumentType.word()).suggests(IDS)
                        .then(Commands.argument("target", EntityArgument.player()).executes(ctx -> {
                            String id = StringArgumentType.getString(ctx, "unique");
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                            int n = UniqueService.restore(target, id);
                            if (n <= 0) {
                                ctx.getSource().sendFailure(Component.translatable("commands.amemaru.unique.restore_failed", id));
                                return 0;
                            }
                            AdminCommands.log(ctx.getSource(), "unique restore " + id + " " + target.getGameProfile().getName());
                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.unique.restored", id, target.getDisplayName()), true);
                            return n;
                        }))))
                .then(Commands.literal("give").then(Commands.argument("unique", StringArgumentType.word()).suggests(IDS)
                        .then(Commands.argument("target", EntityArgument.player()).executes(ctx -> {
                            String id = StringArgumentType.getString(ctx, "unique");
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                            if (!jp.amemaru.lostconnection.equipment.UniqueGifts.grant(target, id)) {
                                ctx.getSource().sendFailure(Component.translatable("commands.amemaru.unique.give_failed", id));
                                return 0;
                            }
                            AdminCommands.log(ctx.getSource(), "unique give " + id + " " + target.getGameProfile().getName());
                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.unique.given", id, target.getDisplayName()), true);
                            return 1;
                        }))))
                .then(Commands.literal("forget").then(Commands.argument("unique", StringArgumentType.word()).suggests(IDS).executes(ctx -> {
                    String id = StringArgumentType.getString(ctx, "unique");
                    UniqueService.Ledger.get(ctx.getSource().getServer()).forget(id);
                    jp.amemaru.lostconnection.equipment.UniqueGifts.onForgotten(ctx.getSource().getServer(), id);
                    AdminCommands.log(ctx.getSource(), "unique forget " + id);
                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.unique.forgot", id), true);
                    return 1;
                })));
    }
}
