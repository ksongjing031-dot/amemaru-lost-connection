package jp.amemaru.lostconnection.admin;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import jp.amemaru.lostconnection.progression.EpilogueService;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/**
 * 12月7日（その19の3の7）：進行の仕上げの管理者のコマンド（Phase 0-B 10章）。
 *
 * <ul>
 *   <li>{@code epilogue start|end|status}：エピローグの街に切り替える・終える（先にバックアップ）。状態（エピローグ・イベント期間・
 *       自動の進行の設定）を見る</li>
 *   <li>{@code backup now|list}：バックアップを取る・一覧を見る</li>
 *   <li>{@code reset <対象> [confirm]}：データをリセットする（確認を挟む。先にバックアップ。{@link ResetHub}）</li>
 *   <li>{@code testmode on|off|status}：まだ公開していない会話を、自分だけが確かめる（{@link TestMode}）</li>
 *   <li>{@code log [数]}：管理者の操作の記録を、新しいものから見る（{@link AdminLog}）</li>
 * </ul>
 */
public final class ProgressCommands {
    private static final SuggestionProvider<CommandSourceStack> TARGETS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(Arrays.stream(ResetHub.Target.values()).map(ResetHub.Target::key), builder);

    private ProgressCommands() {
    }

    // ---------------------------------------------------------------- epilogue

    static LiteralArgumentBuilder<CommandSourceStack> epilogueCommand() {
        return Commands.literal("epilogue")
                .then(Commands.literal("start").executes(ctx -> epilogue(ctx.getSource(), true)))
                .then(Commands.literal("end").executes(ctx -> epilogue(ctx.getSource(), false)))
                .then(Commands.literal("status").executes(ctx -> status(ctx.getSource())));
    }

    private static int epilogue(CommandSourceStack source, boolean start) {
        MinecraftServer server = source.getServer();
        // 大きな変更の前に、バックアップを取る（Phase 0-B 10章）
        BackupService.backup(server, start ? "epilogue-start" : "epilogue-end");
        boolean changed = start ? EpilogueService.start(server) : EpilogueService.end(server);
        AdminCommands.log(source, "epilogue " + (start ? "start" : "end") + (changed ? "" : " (no change)"));
        if (!changed) {
            source.sendFailure(Component.translatable(start ? "commands.amemaru.epilogue.already" : "commands.amemaru.epilogue.not_on"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable(start ? "commands.amemaru.epilogue.started" : "commands.amemaru.epilogue.ended"), true);
        return 1;
    }

    private static int status(CommandSourceStack source) {
        for (Component line : EpilogueService.describe(source.getServer())) {
            source.sendSuccess(() -> line, false);
        }
        return 1;
    }

    // ---------------------------------------------------------------- backup

    static LiteralArgumentBuilder<CommandSourceStack> backupCommand() {
        return Commands.literal("backup")
                .then(Commands.literal("now").executes(ctx -> {
                    Path path = BackupService.backup(ctx.getSource().getServer(), "now");
                    AdminCommands.log(ctx.getSource(), "backup now" + (path == null ? " (failed)" : " -> " + path.getFileName()));
                    if (path == null) {
                        ctx.getSource().sendFailure(Component.translatable("commands.amemaru.backup.failed"));
                        return 0;
                    }
                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.backup.done",
                            BackupService.FOLDER + "/" + path.getFileName()), true);
                    return 1;
                }))
                .then(Commands.literal("list").executes(ctx -> {
                    List<String> names = BackupService.list(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.backup.list", names.size(),
                            BackupService.FOLDER).withStyle(ChatFormatting.GOLD), false);
                    for (String name : names.subList(0, Math.min(10, names.size()))) {
                        ctx.getSource().sendSuccess(() -> Component.literal("  " + name), false);
                    }
                    return names.size();
                }));
    }

    // ---------------------------------------------------------------- reset

    static LiteralArgumentBuilder<CommandSourceStack> resetCommand() {
        return Commands.literal("reset")
                .then(Commands.argument("target", StringArgumentType.word()).suggests(TARGETS)
                        .executes(ctx -> reset(ctx.getSource(), StringArgumentType.getString(ctx, "target"), false))
                        .then(Commands.literal("confirm")
                                .executes(ctx -> reset(ctx.getSource(), StringArgumentType.getString(ctx, "target"), true))));
    }

    private static int reset(CommandSourceStack source, String key, boolean confirm) {
        ResetHub.Target target = ResetHub.Target.of(key);
        if (target == null) {
            source.sendFailure(Component.translatable("commands.amemaru.reset.unknown", key,
                    String.join("・", Arrays.stream(ResetHub.Target.values()).map(ResetHub.Target::key).toList())));
            return 0;
        }
        String who = source.getTextName();
        if (!confirm) {
            ResetHub.ask(who, target);
            source.sendSuccess(() -> Component.translatable("commands.amemaru.reset.what." + target.key()).withStyle(ChatFormatting.GOLD), false);
            source.sendSuccess(() -> Component.translatable("commands.amemaru.reset.ask", target.key(),
                    (int) (ResetHub.CONFIRM_MILLIS / 1000L)).withStyle(ChatFormatting.YELLOW), false);
            return 1;
        }
        if (!ResetHub.confirm(who, target)) {
            source.sendFailure(Component.translatable("commands.amemaru.reset.no_ask", target.key()));
            return 0;
        }
        Path backup = ResetHub.run(source.getServer(), target);
        AdminCommands.log(source, "reset " + target.key() + (backup == null ? " (cancelled: backup failed)" : " (backup " + backup.getFileName() + ")"));
        if (backup == null) {
            source.sendFailure(Component.translatable("commands.amemaru.reset.backup_failed"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.amemaru.reset.done", target.key(),
                BackupService.FOLDER + "/" + backup.getFileName()), true);
        return 1;
    }

    // ---------------------------------------------------------------- testmode

    static LiteralArgumentBuilder<CommandSourceStack> testmodeCommand() {
        return Commands.literal("testmode")
                .then(Commands.literal("on").executes(ctx -> testmode(ctx.getSource(), List.of(ctx.getSource().getPlayerOrException()), true))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> testmode(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), true))))
                .then(Commands.literal("off").executes(ctx -> testmode(ctx.getSource(), List.of(ctx.getSource().getPlayerOrException()), false))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> testmode(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), false))))
                .then(Commands.literal("status").executes(ctx -> {
                    ServerPlayer self = ctx.getSource().getPlayer();
                    boolean on = self != null && TestMode.active(self);
                    ctx.getSource().sendSuccess(() -> Component.translatable(on ? "commands.amemaru.testmode.status_on"
                            : "commands.amemaru.testmode.status_off", TestMode.count()), false);
                    return on ? 1 : 0;
                }));
    }

    private static int testmode(CommandSourceStack source, Collection<ServerPlayer> players, boolean on) {
        int count = 0;
        for (ServerPlayer player : players) {
            // 管理者（権限2以上）だけ。ほかの人には付けない（公開前の会話を、ほかのプレイヤーには送らない）
            if (on && !player.hasPermissions(2) && !(player instanceof net.minecraftforge.common.util.FakePlayer)) {
                source.sendFailure(Component.translatable("commands.amemaru.testmode.not_admin", player.getDisplayName()));
                continue;
            }
            TestMode.set(player, on);
            player.sendSystemMessage(Component.translatable(on ? "message.amemaru.testmode.on" : "message.amemaru.testmode.off")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            AdminCommands.log(source, "testmode " + (on ? "on " : "off ") + player.getGameProfile().getName());
            count++;
        }
        int done = count;
        source.sendSuccess(() -> Component.translatable(on ? "commands.amemaru.testmode.on" : "commands.amemaru.testmode.off", done), true);
        return done;
    }

    // ---------------------------------------------------------------- log

    static LiteralArgumentBuilder<CommandSourceStack> logCommand() {
        return Commands.literal("log")
                .executes(ctx -> log(ctx.getSource(), 10))
                .then(Commands.argument("count", IntegerArgumentType.integer(1, 100))
                        .executes(ctx -> log(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "count"))));
    }

    private static int log(CommandSourceStack source, int count) {
        List<String> lines = AdminLog.latest(source.getServer(), count);
        source.sendSuccess(() -> Component.translatable("commands.amemaru.admin_log.header", lines.size(), AdminLog.FILE)
                .withStyle(ChatFormatting.GOLD), false);
        for (String line : lines) {
            source.sendSuccess(() -> Component.literal("  " + line.replace('\t', ' ')), false);
        }
        return lines.size();
    }
}
