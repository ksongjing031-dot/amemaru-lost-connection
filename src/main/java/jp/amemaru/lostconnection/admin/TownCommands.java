package jp.amemaru.lostconnection.admin;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.town.BattleRoster;
import jp.amemaru.lostconnection.town.FestivalService;
import jp.amemaru.lostconnection.town.MessageBoardService;
import jp.amemaru.lostconnection.town.RecallBellService;
import net.minecraft.commands.SharedSuggestionProvider;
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
 *   <li>12月7日（19日目）：{@code /amemaru admin festival status}：前夜祭のようす（盛り上げの上位・役割・四門の担当）・
 *       {@code photo [秒]}：記念撮影の合図・{@code speech}：ガルドの演説（見終えた人に役割の発表）・{@code deadline}：共同事業の締め切り・
 *       {@code announce <人>}：役割の発表だけを送る・{@code role <人> <役割>}・{@code gate <人> <門>}：その人の役割・担当を決める・
 *       {@code balance}：まだ担当の門を決めていない人を、少ない門へ振り分ける・{@code cheer <人> <点>}：盛り上げを足す・
 *       {@code force_start}：19日目でなくてもひらく（確かめ）・{@code reset}：前夜祭の記録と物語の印を消す・{@code lantern [人]}：
 *       23章のユニーク「祭りの灯籠」を贈る（人を書かなければ、盛り上げのいちばん多い人）・{@code feather status|give <人>|reset}：
 *       23章のユニーク「天門の羽根」・{@code oath status|give <人>|relic <人> <階>|reset}：ガルドの依頼「団員の名前」と、23章のユニーク
 *       「誓いの残り火」（{@code relic}：その階の遺品をひとつ持ち物へ）。ひらく・おひらきは
 *       {@code event start festival}・{@code event stop festival}</li>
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

    private static final SuggestionProvider<CommandSourceStack> ROLES = (ctx, builder) ->
            SharedSuggestionProvider.suggest(java.util.List.of("main", "defense", "support", "none"), builder);
    private static final SuggestionProvider<CommandSourceStack> GATES = (ctx, builder) ->
            SharedSuggestionProvider.suggest(java.util.List.of("sever", "oblivion", "silence", "null", "auto"), builder);

    static LiteralArgumentBuilder<CommandSourceStack> festivalCommand() {
        return Commands.literal("festival")
                .then(Commands.literal("status").executes(ctx -> {
                    for (Component line : FestivalService.describe(ctx.getSource().getServer())) {
                        ctx.getSource().sendSuccess(() -> line, false);
                    }
                    return 1;
                }))
                .then(Commands.literal("force_start").executes(ctx -> {
                    boolean ok = FestivalService.start(ctx.getSource().getServer(), 0, true);
                    AdminCommands.log(ctx.getSource(), "festival force_start");
                    ctx.getSource().sendSuccess(() -> Component.translatable(ok ? "command.amemaru.event.started" : "command.amemaru.event.already",
                            Component.translatable("event.amemaru.festival")), true);
                    return ok ? 1 : 0;
                }))
                .then(Commands.literal("photo")
                        .executes(ctx -> photo(ctx.getSource(), FestivalService.PHOTO_SECONDS))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(3, 30))
                                .executes(ctx -> photo(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds")))))
                .then(Commands.literal("speech").executes(ctx -> {
                    int n = FestivalService.speech(ctx.getSource().getServer());
                    AdminCommands.log(ctx.getSource(), "festival speech");
                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.festival.speech", n), true);
                    return n;
                }))
                .then(Commands.literal("deadline").executes(ctx -> {
                    boolean bloom = FestivalService.deadline(ctx.getSource().getServer());
                    AdminCommands.log(ctx.getSource(), "festival deadline");
                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.festival.deadline",
                            Component.translatable(bloom ? "commands.amemaru.festival.bloomed" : "commands.amemaru.festival.short")), true);
                    return 1;
                }))
                .then(Commands.literal("announce").then(Commands.argument("targets", EntityArgument.players()).executes(ctx -> {
                    int n = 0;
                    for (ServerPlayer target : EntityArgument.getPlayers(ctx, "targets")) {
                        FestivalService.announceRoles(target);
                        n++;
                    }
                    return n;
                })))
                .then(Commands.literal("role").then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("role", StringArgumentType.word()).suggests(ROLES).executes(ctx -> {
                            String id = StringArgumentType.getString(ctx, "role");
                            BattleRoster.Role role = "none".equals(id) ? null : BattleRoster.Role.byId(id);
                            if (role == null && !"none".equals(id)) {
                                ctx.getSource().sendFailure(Component.translatable("commands.amemaru.festival.unknown", id));
                                return 0;
                            }
                            int n = 0;
                            for (ServerPlayer target : EntityArgument.getPlayers(ctx, "targets")) {
                                FestivalService.setRole(target, role);
                                AdminCommands.log(ctx.getSource(), "festival role " + target.getGameProfile().getName() + " " + id);
                                ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.festival.set_role", target.getDisplayName(),
                                        Component.translatable(role == null ? "festival.amemaru.role.none" : role.key())), true);
                                n++;
                            }
                            return n;
                        }))))
                .then(Commands.literal("gate").then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("gate", StringArgumentType.word()).suggests(GATES).executes(ctx -> {
                            String gate = StringArgumentType.getString(ctx, "gate");
                            if (!"auto".equals(gate) && !BattleRoster.GATES.contains(gate)) {
                                ctx.getSource().sendFailure(Component.translatable("commands.amemaru.festival.unknown", gate));
                                return 0;
                            }
                            int n = 0;
                            for (ServerPlayer target : EntityArgument.getPlayers(ctx, "targets")) {
                                FestivalService.setGate(target, gate);
                                String now = BattleRoster.get(ctx.getSource().getServer()).gate(target.getUUID());
                                AdminCommands.log(ctx.getSource(), "festival gate " + target.getGameProfile().getName() + " " + now);
                                ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.festival.set_gate", target.getDisplayName(),
                                        FestivalService.gateName(now)), true);
                                n++;
                            }
                            return n;
                        }))))
                .then(Commands.literal("balance").executes(ctx -> {
                    int n = BattleRoster.get(ctx.getSource().getServer()).balance(ctx.getSource().getServer().getPlayerList().getPlayers());
                    FestivalService.syncAll(ctx.getSource().getServer());
                    AdminCommands.log(ctx.getSource(), "festival balance " + n);
                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.festival.balance", n), true);
                    return n;
                }))
                .then(Commands.literal("cheer").then(Commands.argument("target", EntityArgument.player())
                        .then(Commands.argument("points", IntegerArgumentType.integer(1, 1000)).executes(ctx -> {
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                            int points = IntegerArgumentType.getInteger(ctx, "points");
                            FestivalService.cheer(target, points);
                            AdminCommands.log(ctx.getSource(), "festival cheer " + target.getGameProfile().getName() + " " + points);
                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.festival.cheered", target.getDisplayName(),
                                    FestivalService.Ledger.get(ctx.getSource().getServer()).cheer(target.getUUID())), true);
                            return 1;
                        }))))
                // 12月7日：23章のユニーク「祭りの灯籠」（運営からの授与。人を書かなければ、盛り上げのいちばん多い人）
                .then(Commands.literal("lantern")
                        .executes(ctx -> lantern(ctx.getSource(), null))
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> lantern(ctx.getSource(), EntityArgument.getPlayer(ctx, "target")))))
                // 12月7日：23章のユニーク「天門の羽根」（ノアとの親密度の上位・だれに渡したか・渡す・台帳を消す）
                .then(Commands.literal("feather")
                        .then(Commands.literal("status").executes(ctx -> {
                            for (Component line : jp.amemaru.lostconnection.town.NoaFeatherService.describe(ctx.getSource().getServer())) {
                                ctx.getSource().sendSuccess(() -> line, false);
                            }
                            return 1;
                        }))
                        .then(Commands.literal("give").then(Commands.argument("target", EntityArgument.player()).executes(ctx -> {
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                            boolean ok = jp.amemaru.lostconnection.town.NoaFeatherService.give(target, PlayerDataCapability.get(target).orElse(null),
                                    true);
                            AdminCommands.log(ctx.getSource(), "festival feather give " + target.getGameProfile().getName());
                            ctx.getSource().sendSuccess(() -> Component.translatable(ok ? "commands.amemaru.heaven_feather.given"
                                    : "commands.amemaru.heaven_feather.already", target.getDisplayName()), true);
                            return ok ? 1 : 0;
                        })))
                        .then(Commands.literal("reset").executes(ctx -> {
                            jp.amemaru.lostconnection.town.NoaFeatherService.Ledger.get(ctx.getSource().getServer()).clear();
                            jp.amemaru.lostconnection.story.StoryState.get(ctx.getSource().getServer())
                                    .remove(jp.amemaru.lostconnection.town.NoaFeatherService.GIVEN);
                            AdminCommands.log(ctx.getSource(), "festival feather reset");
                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.heaven_feather.reset"), true);
                            return 1;
                        })))
                // 12月7日：ガルドの依頼「団員の名前」と、23章のユニーク「誓いの残り火」（最初に終えた人・託す・遺品をひとつ渡す・台帳を消す）
                .then(Commands.literal("oath")
                        .then(Commands.literal("status").executes(ctx -> {
                            for (Component line : jp.amemaru.lostconnection.town.KnightOathService.describe(ctx.getSource().getServer())) {
                                ctx.getSource().sendSuccess(() -> line, false);
                            }
                            return 1;
                        }))
                        .then(Commands.literal("give").then(Commands.argument("target", EntityArgument.player()).executes(ctx -> {
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                            boolean ok = jp.amemaru.lostconnection.town.KnightOathService.give(target,
                                    PlayerDataCapability.get(target).orElse(null), true);
                            AdminCommands.log(ctx.getSource(), "festival oath give " + target.getGameProfile().getName());
                            ctx.getSource().sendSuccess(() -> Component.translatable(ok ? "commands.amemaru.ember_oath.given"
                                    : "commands.amemaru.ember_oath.already", target.getDisplayName()), true);
                            return ok ? 1 : 0;
                        })))
                        .then(Commands.literal("relic").then(Commands.argument("target", EntityArgument.player())
                                .then(Commands.argument("floor", IntegerArgumentType.integer(1, 5)).executes(ctx -> {
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                    int floor = IntegerArgumentType.getInteger(ctx, "floor");
                                    jp.amemaru.lostconnection.town.KnightOathService.Relic relic =
                                            jp.amemaru.lostconnection.town.KnightOathService.grant(target, floor, null, target.getRandom());
                                    AdminCommands.log(ctx.getSource(), "festival oath relic " + target.getGameProfile().getName() + " " + floor);
                                    if (relic == null) {
                                        ctx.getSource().sendFailure(Component.translatable("commands.amemaru.ember_oath.relic_none", floor));
                                        return 0;
                                    }
                                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.ember_oath.relic",
                                            target.getDisplayName(), Component.translatable("item.amemaru.knight_relic_" + relic.key())), true);
                                    return 1;
                                }))))
                        .then(Commands.literal("reset").executes(ctx -> {
                            jp.amemaru.lostconnection.town.KnightOathService.reset(ctx.getSource().getServer());
                            AdminCommands.log(ctx.getSource(), "festival oath reset");
                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.ember_oath.reset"), true);
                            return 1;
                        })))
                .then(Commands.literal("reset").executes(ctx -> {
                    FestivalService.reset(ctx.getSource().getServer());
                    AdminCommands.log(ctx.getSource(), "festival reset");
                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.festival.reset"), true);
                    return 1;
                }));
    }

    private static int lantern(CommandSourceStack source, @javax.annotation.Nullable ServerPlayer target) {
        boolean ok = FestivalService.awardLantern(source.getServer(), target);
        AdminCommands.log(source, "festival lantern " + (target == null ? "(top)" : target.getGameProfile().getName()));
        if (!ok) {
            source.sendFailure(Component.translatable("commands.amemaru.festival.lantern_failed",
                    FestivalService.Ledger.get(source.getServer()).lanternName()));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.amemaru.festival.lantern",
                FestivalService.Ledger.get(source.getServer()).lanternName()), true);
        return 1;
    }

    private static int photo(CommandSourceStack source, int seconds) {
        boolean ok = FestivalService.photo(source.getServer(), seconds);
        AdminCommands.log(source, "festival photo " + seconds);
        if (!ok) {
            source.sendFailure(Component.translatable("commands.amemaru.festival.photo_busy"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.amemaru.festival.photo", seconds), true);
        return 1;
    }
}
