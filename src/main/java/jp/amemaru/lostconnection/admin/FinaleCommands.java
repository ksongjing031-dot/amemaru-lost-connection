package jp.amemaru.lostconnection.admin;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.finale.FinaleData;
import jp.amemaru.lostconnection.tower.finale.FinaleQuestion;
import jp.amemaru.lostconnection.tower.finale.FinaleService;
import jp.amemaru.lostconnection.tower.finale.FinaleSeverance;
import jp.amemaru.lostconnection.town.BattleRoster;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.List;

/**
 * 管理者のコマンド：最終決戦（12月7日。Phase 0-B 10章「決戦｜finale prepare・finale start・finale stage &lt;段階&gt;｜出陣式を始める、
 * 開戦する、詰まったときに段階を進める」）。
 *
 * <ul>
 *   <li>{@code finale prepare [分]}：出陣式の予告（決まりは30分。0 ならすぐ出陣式の場面）</li>
 *   <li>{@code finale start}：予告を待たずに、出陣式の場面（終わると四つの環）</li>
 *   <li>{@code finale rings}：出陣式を飛ばして、四つの環を始める</li>
 *   <li>{@code finale next}（{@code finale stage next}）：次の区切り（2隊なら後半）へ。最後なら四つの環を終える</li>
 *   <li>{@code finale clear <環>}：その環を越えたことにする・{@code finale wave <環>}：白の眷属の波をすぐ出す・
 *       {@code finale skill <環> <技>}：投影体にすぐ技を出させる（strike・slash・wave・volley・special・bind・gate）</li>
 *   <li>{@code finale team <人> <隊>}：隊を決める（1から）・{@code finale send <人>}：今の自分の環へ送る</li>
 *   <li>{@code finale seconds <秒>}：今の区切りの残りを、その秒にする（確かめ用）</li>
 *   <li>{@code finale status}：ようす・{@code finale stop}：やめて、はじめからにする</li>
 *   <li>12月7日（その19の2の2）：{@code finale question next}：問いかけの段取りを今すぐ次へ・{@code finale answers}：答えの一覧・
 *       {@code finale answer <人> <1〜4> [ことば]}：答える（確かめ用）・{@code finale hide|unhide <人>}：自由記述を隠す・戻す・
 *       {@code finale severance}：段階4「最終断絶」へ・{@code finale rebind <数>}：結び直しを足す・{@code finale core}：段階5「結び」へ
 *       （NULL の核が現れる）・{@code finale musubi}：結びの合図を今すぐ・{@code finale press <人>}：結ぶ（確かめ用）</li>
 *   <li>12月7日（その19の2）：{@code finale invasion}：段階2「白の侵攻」をすぐ始める（残りの環を閉じる）・{@code finale question}：
 *       段階3「問いかけ」へ（戦いが止まる）・{@code finale null <技>}：NULL にすぐ技を出させる（finger・line・rings・all_sever・
 *       zero_wave・barrier）・{@code finale crystal <割合>}：コネリアの大結晶の耐久（%）・{@code finale supply}：前線の補給</li>
 * </ul>
 */
public final class FinaleCommands {
    private static final SuggestionProvider<CommandSourceStack> RINGS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(BattleRoster.GATES, builder);

    private FinaleCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> finaleCommand() {
        return Commands.literal("finale")
                .then(Commands.literal("prepare")
                        .executes(ctx -> prepare(ctx.getSource(), FinaleService.DEFAULT_ASSEMBLY_MINUTES))
                        .then(Commands.argument("minutes", IntegerArgumentType.integer(0, 240))
                                .executes(ctx -> prepare(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "minutes")))))
                .then(Commands.literal("start").executes(ctx -> begin(ctx.getSource(), false)))
                .then(Commands.literal("rings").executes(ctx -> begin(ctx.getSource(), true)))
                .then(Commands.literal("next").executes(ctx -> result(ctx.getSource(), FinaleService.nextStep(ctx.getSource().getServer()),
                        "next")))
                .then(Commands.literal("stage").then(Commands.literal("next").executes(ctx -> result(ctx.getSource(),
                        FinaleService.nextStep(ctx.getSource().getServer()), "next"))))
                .then(Commands.literal("clear").then(Commands.argument("ring", StringArgumentType.word()).suggests(RINGS)
                        .executes(ctx -> result(ctx.getSource(), FinaleService.clearRing(ctx.getSource().getServer(),
                                StringArgumentType.getString(ctx, "ring")), "clear " + StringArgumentType.getString(ctx, "ring")))))
                .then(Commands.literal("skill").then(Commands.argument("ring", StringArgumentType.word()).suggests(RINGS)
                        .then(Commands.argument("skill", StringArgumentType.word()).suggests((ctx, builder) ->
                                        SharedSuggestionProvider.suggest(jp.amemaru.lostconnection.enemy.boss.GateKeeper.SKILLS, builder))
                                .executes(ctx -> result(ctx.getSource(), FinaleService.forceSkill(ctx.getSource().getServer(),
                                        StringArgumentType.getString(ctx, "ring"), StringArgumentType.getString(ctx, "skill")),
                                        "skill " + StringArgumentType.getString(ctx, "ring") + "." + StringArgumentType.getString(ctx, "skill"))))))
                .then(Commands.literal("wave").then(Commands.argument("ring", StringArgumentType.word()).suggests(RINGS)
                        .executes(ctx -> wave(ctx.getSource(), StringArgumentType.getString(ctx, "ring")))))
                .then(Commands.literal("team").then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("team", IntegerArgumentType.integer(1, 4))
                                .executes(ctx -> team(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"),
                                        IntegerArgumentType.getInteger(ctx, "team") - 1)))))
                .then(Commands.literal("send").then(Commands.argument("targets", EntityArgument.players())
                        .executes(ctx -> send(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))))
                .then(Commands.literal("seconds").then(Commands.argument("seconds", IntegerArgumentType.integer(1, 7200))
                        .executes(ctx -> {
                            FinaleService.setStepSeconds(ctx.getSource().getServer(), IntegerArgumentType.getInteger(ctx, "seconds"));
                            return result(ctx.getSource(), true, "seconds " + IntegerArgumentType.getInteger(ctx, "seconds"));
                        })))
                .then(Commands.literal("invasion").executes(ctx -> result(ctx.getSource(),
                        FinaleService.invasion(ctx.getSource().getServer()), "invasion")))
                .then(Commands.literal("question").executes(ctx -> result(ctx.getSource(),
                                FinaleService.beginQuestion(ctx.getSource().getServer()), "question"))
                        // 12月7日（その19の2の2）：問いかけの段取りを今すぐ次へ
                        .then(Commands.literal("next").executes(ctx -> result(ctx.getSource(),
                                FinaleQuestion.skip(ctx.getSource().getServer()), "question next"))))
                // 12月7日（その19の2の2）：答え・自由記述を隠す・最終断絶・結び直し・核・合図・結ぶ
                .then(Commands.literal("answers").executes(ctx -> {
                    FinaleQuestion.describe(ctx.getSource().getServer()).forEach(line -> ctx.getSource().sendSuccess(() -> line, false));
                    return FinaleService.data(ctx.getSource().getServer()).answerCount();
                }))
                .then(Commands.literal("answer").then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("choice", IntegerArgumentType.integer(1, FinaleQuestion.CHOICES))
                                .executes(ctx -> answer(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"),
                                        IntegerArgumentType.getInteger(ctx, "choice") - 1, ""))
                                .then(Commands.argument("text", StringArgumentType.greedyString())
                                        .executes(ctx -> answer(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"),
                                                IntegerArgumentType.getInteger(ctx, "choice") - 1, StringArgumentType.getString(ctx, "text")))))))
                .then(Commands.literal("hide").then(Commands.argument("targets", EntityArgument.players())
                        .executes(ctx -> hide(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), true))))
                .then(Commands.literal("unhide").then(Commands.argument("targets", EntityArgument.players())
                        .executes(ctx -> hide(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), false))))
                .then(Commands.literal("severance").executes(ctx -> result(ctx.getSource(),
                        FinaleSeverance.begin(ctx.getSource().getServer()), "severance")))
                .then(Commands.literal("rebind").then(Commands.argument("count", IntegerArgumentType.integer(1, 1000))
                        .executes(ctx -> {
                            FinaleSeverance.addRebinds(ctx.getSource().getServer(), IntegerArgumentType.getInteger(ctx, "count"));
                            return result(ctx.getSource(), true, "rebind " + IntegerArgumentType.getInteger(ctx, "count"));
                        })))
                .then(Commands.literal("core").executes(ctx -> result(ctx.getSource(),
                        FinaleSeverance.beginMusubi(ctx.getSource().getServer()), "core")))
                .then(Commands.literal("musubi").executes(ctx -> {
                    MinecraftServer server = ctx.getSource().getServer();
                    FinaleData data = FinaleService.data(server);
                    boolean ok = FinaleService.stage(server) == FinaleService.Stage.MUSUBI && data.musubiStep() < 3;
                    if (ok) {
                        FinaleSeverance.startCount(server, data, server.overworld().getGameTime());
                    }
                    return result(ctx.getSource(), ok, "musubi");
                }))
                .then(Commands.literal("press").then(Commands.argument("targets", EntityArgument.players())
                        .executes(ctx -> {
                            int n = 0;
                            for (ServerPlayer p : EntityArgument.getPlayers(ctx, "targets")) {
                                if (FinaleSeverance.press(p)) {
                                    n++;
                                }
                            }
                            return result(ctx.getSource(), n > 0, "press " + n);
                        })))
                .then(Commands.literal("null").then(Commands.argument("skill", StringArgumentType.word()).suggests((ctx, builder) ->
                                SharedSuggestionProvider.suggest(jp.amemaru.lostconnection.enemy.finale.NullBody.SKILLS, builder))
                        .executes(ctx -> result(ctx.getSource(), FinaleService.forceBodySkill(ctx.getSource().getServer(),
                                StringArgumentType.getString(ctx, "skill")), "null " + StringArgumentType.getString(ctx, "skill")))))
                // 12月9日：共有HPの残りを決める（NULL の後半・終盤の技を確かめる。段階の下限より下にはしない）
                .then(Commands.literal("pool").then(Commands.argument("percent", IntegerArgumentType.integer(1, 100))
                        .executes(ctx -> result(ctx.getSource(), FinaleService.setPool(ctx.getSource().getServer(),
                                IntegerArgumentType.getInteger(ctx, "percent") / 100.0), "pool " + IntegerArgumentType.getInteger(ctx, "percent")))))
                .then(Commands.literal("crystal").then(Commands.argument("percent", IntegerArgumentType.integer(0, 100))
                        .executes(ctx -> result(ctx.getSource(), jp.amemaru.lostconnection.raid.TownRaidEvent.setCrystal(
                                ctx.getSource().getServer(), IntegerArgumentType.getInteger(ctx, "percent") / 100.0),
                                "crystal " + IntegerArgumentType.getInteger(ctx, "percent")))))
                .then(Commands.literal("supply").executes(ctx -> {
                    FinaleData data = FinaleService.data(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.finale.supply", data.supplyCount(),
                            data.suppliers()), false);
                    return data.supplyCount();
                }))
                // 12月7日（その19の3）：エンディング（再起動から・次の段取りへ・印を消す）
                .then(Commands.literal("ending").executes(ctx -> result(ctx.getSource(),
                                jp.amemaru.lostconnection.tower.finale.EndingService.start(ctx.getSource().getServer()), "ending"))
                        .then(Commands.literal("skip").executes(ctx -> {
                            MinecraftServer server = ctx.getSource().getServer();
                            return result(ctx.getSource(), jp.amemaru.lostconnection.tower.finale.EndingService.advance(server,
                                    FinaleService.data(server), server.overworld().getGameTime()), "ending skip");
                        }))
                        .then(Commands.literal("reset").executes(ctx -> {
                            jp.amemaru.lostconnection.tower.finale.EndingService.reset(ctx.getSource().getServer());
                            return result(ctx.getSource(), true, "ending reset");
                        })))
                // 12月7日（その19の3の2）：スタッフロールを流す（いる人すべてか、決めた人へ）
                .then(Commands.literal("credits").executes(ctx -> credits(ctx.getSource(), List.of()))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> credits(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))))
                .then(Commands.literal("status").executes(ctx -> status(ctx.getSource())))
                .then(Commands.literal("stop").executes(ctx -> {
                    FinaleService.stop(ctx.getSource().getServer());
                    return result(ctx.getSource(), true, "stop");
                }));
    }

    private static int credits(CommandSourceStack source, Collection<ServerPlayer> players) {
        int n = jp.amemaru.lostconnection.tower.finale.CreditsService.send(source.getServer(), players);
        AdminCommands.log(source, "finale credits (" + n + ")");
        source.sendSuccess(() -> Component.translatable("commands.amemaru.finale.credits", n), true);
        return n;
    }

    private static int answer(CommandSourceStack source, Collection<ServerPlayer> players, int choice, String text) {
        int n = 0;
        for (ServerPlayer p : players) {
            if (FinaleQuestion.answer(p, choice, text) == FinaleQuestion.Result.OK) {
                n++;
            }
        }
        int count = n;
        if (n > 0) {
            AdminCommands.log(source, "finale answer " + (choice + 1) + " (" + n + ")");
            source.sendSuccess(() -> Component.translatable("commands.amemaru.finale.answered", count), true);
        } else {
            source.sendFailure(Component.translatable("commands.amemaru.finale.failed", "answer",
                    Component.translatable("finale.amemaru.stage." + FinaleService.stage(source.getServer()).id())));
        }
        return n;
    }

    private static int hide(CommandSourceStack source, Collection<ServerPlayer> players, boolean hidden) {
        int n = 0;
        for (ServerPlayer p : players) {
            if (FinaleQuestion.setHidden(source.getServer(), p.getUUID(), hidden)) {
                n++;
            }
        }
        int count = n;
        AdminCommands.log(source, "finale " + (hidden ? "hide" : "unhide") + " (" + n + ")");
        source.sendSuccess(() -> Component.translatable(hidden ? "commands.amemaru.finale.hidden" : "commands.amemaru.finale.unhidden", count),
                true);
        return n;
    }

    private static int prepare(CommandSourceStack source, int minutes) {
        return result(source, FinaleService.prepare(source.getServer(), minutes), "prepare " + minutes);
    }

    private static int result(CommandSourceStack source, boolean ok, String what) {
        if (ok) {
            AdminCommands.log(source, "finale " + what);
            source.sendSuccess(() -> Component.translatable("commands.amemaru.finale.done", what,
                    Component.translatable("finale.amemaru.stage." + FinaleService.stage(source.getServer()).id())), true);
            hint(source);
            return 1;
        }
        source.sendFailure(Component.translatable("commands.amemaru.finale.failed", what,
                Component.translatable("finale.amemaru.stage." + FinaleService.stage(source.getServer()).id())));
        hint(source);
        return 0;
    }

    private static int wave(CommandSourceStack source, String ring) {
        ServerLevel tower = FloorDefs.towerLevel(source.getServer());
        if (tower == null) {
            source.sendFailure(Component.translatable("commands.amemaru.finale.failed", "wave", ring));
            return 0;
        }
        int n = FinaleService.spawnWave(tower, ring);
        AdminCommands.log(source, "finale wave " + ring + " (" + n + ")");
        source.sendSuccess(() -> Component.translatable("commands.amemaru.finale.wave", ring, n), true);
        return n;
    }

    private static int team(CommandSourceStack source, Collection<ServerPlayer> players, int team) {
        int n = 0;
        for (ServerPlayer p : players) {
            if (FinaleService.setTeam(p, team)) {
                n++;
            }
        }
        int done = n;
        AdminCommands.log(source, "finale team " + (team + 1) + " (" + done + ")");
        source.sendSuccess(() -> Component.translatable("commands.amemaru.finale.team", team + 1, done), true);
        return done;
    }

    private static int send(CommandSourceStack source, Collection<ServerPlayer> players) {
        int n = 0;
        for (ServerPlayer p : players) {
            FinaleService.join(p);
            if (FinaleService.sendToRing(p)) {
                n++;
            }
        }
        int done = n;
        source.sendSuccess(() -> Component.translatable("commands.amemaru.finale.send", done), true);
        return done;
    }

    private static int status(CommandSourceStack source) {
        for (Component line : FinaleService.describe(source.getServer())) {
            source.sendSuccess(() -> line, false);
        }
        hint(source);
        return 1;
    }

    /**
     * 12月9日のご要望「ラスボスを確認したかったが確認できなかった（何をすればよいか分からなかった）」【補完】：出陣式（{@code start}）
     * と四つの環（{@code rings}）を始める前に、20階が建っているかを見る（建っていなければ始めない）。本隊（環で戦う人）がいなければ
     * 知らせる（クリエイティブ・スペクテイターの人と、防衛隊・支援隊の人は環へ行かない。街の防衛だけを見るときは、そのままでよい）。
     */
    private static int begin(CommandSourceStack source, boolean rings) {
        MinecraftServer server = source.getServer();
        if (!jp.amemaru.lostconnection.tower.TowerData.get(server).isBuilt(20)) {
            source.sendFailure(Component.translatable("commands.amemaru.finale.not_built"));
            return 0;
        }
        if (FinaleService.stage(server) == FinaleService.Stage.IDLE && FinaleService.mainPlayers(server).isEmpty()) {
            source.sendSuccess(() -> Component.translatable("commands.amemaru.finale.no_main").withStyle(net.minecraft.ChatFormatting.YELLOW),
                    false);
        }
        return rings ? result(source, FinaleService.beginRings(server), "rings") : result(source, FinaleService.start(server), "start");
    }

    /**
     * 12月9日【補完】：いまの段階で、次にすること（確かめる人のための一行。決戦のコマンドの返事と {@code finale status} の最後に出す）。
     * 頭の {@code /amemaru admin} まで書く。
     */
    private static void hint(CommandSourceStack source) {
        FinaleService.Stage stage = FinaleService.stage(source.getServer());
        source.sendSuccess(() -> Component.translatable("commands.amemaru.finale.next." + stage.id()).withStyle(net.minecraft.ChatFormatting.GRAY),
                false);
    }
}
