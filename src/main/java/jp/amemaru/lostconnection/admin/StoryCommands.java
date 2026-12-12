package jp.amemaru.lostconnection.admin;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import jp.amemaru.lostconnection.npc.NpcDef;
import jp.amemaru.lostconnection.npc.NpcDefs;
import jp.amemaru.lostconnection.npc.NpcService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.progression.ProgressionService;
import jp.amemaru.lostconnection.story.GuideService;
import jp.amemaru.lostconnection.story.OpeningService;
import jp.amemaru.lostconnection.story.StoryEventDef;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.BossRoom;
import jp.amemaru.lostconnection.tower.FloorBuild;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorRuntime;
import jp.amemaru.lostconnection.tower.TowerData;
import jp.amemaru.lostconnection.tower.TowerService;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Phase 5の管理者のコマンド（Phase 0-B 10章「主なコマンド」）：
 * <ul>
 *   <li>{@code map build floor <階>}・{@code floor list|unlock|lock|status|tp}・{@code boss respawn <階>}・{@code blessing}：塔の階</li>
 *   <li>{@code announce <分> <文>}・{@code schedule list|cancel}：予告とカウントダウン（{@code floor unlock <階> in <分>}・
 *       {@code day next in <分>} も予告になる）</li>
 *   <li>{@code story trigger|replay|list|opening|wake|firstkill}・{@code flag}：物語</li>
 *   <li>{@code npc place|list|remove}：街のNPC</li>
 *   <li>{@code pillars reset|complete <階>}：石柱の起動（確かめ用）</li>
 * </ul>
 */
public final class StoryCommands {
    private static final SuggestionProvider<CommandSourceStack> EVENTS = (context, builder) -> {
        for (StoryEventDef def : StoryEventManager.all()) {
            builder.suggest(def.id().toString());
        }
        return builder.buildFuture();
    };
    private static final SuggestionProvider<CommandSourceStack> FLOORS = (context, builder) -> {
        for (FloorDef def : FloorDefs.all()) {
            builder.suggest(def.number());
        }
        return builder.buildFuture();
    };
    private static final SuggestionProvider<CommandSourceStack> SPOTS = (context, builder) -> {
        for (String spot : List.of("entrance", "enter", "boss", "center", "pillar1", "pillar2", "pillar3", "top")) {
            builder.suggest(spot);
        }
        // Phase 8 その1：迷いの森の入口（woods_<id>）と、中継の灯（waypoint<番号>）
        for (FloorDef def : FloorDefs.all()) {
            for (jp.amemaru.lostconnection.tower.FloorFeatures.LostWoods woods : def.features().lostWoods()) {
                builder.suggest("woods_" + woods.id());
            }
            for (jp.amemaru.lostconnection.tower.FloorFeatures.Waypoint point : def.features().waypoints()) {
                builder.suggest("waypoint" + (point.index() + 1));
            }
            // Phase 8 その2：水門のハンドル（valve_<組>_<1か2>）
            for (jp.amemaru.lostconnection.tower.FloorFeatures.Floodgate gate : def.features().floodgates()) {
                builder.suggest("valve_" + gate.id() + "_1");
                builder.suggest("valve_" + gate.id() + "_2");
            }
        }
        return builder.buildFuture();
    };
    private static final SuggestionProvider<CommandSourceStack> GATES = (context, builder) -> {
        builder.suggest("all");
        for (FloorDef def : FloorDefs.all()) {
            for (jp.amemaru.lostconnection.tower.FloorFeatures.Floodgate gate : def.features().floodgates()) {
                if (!jp.amemaru.lostconnection.tower.FloorFeatures.DRAIN.equals(gate.id())) {
                    builder.suggest(gate.id());
                }
            }
        }
        return builder.buildFuture();
    };
    private static final SuggestionProvider<CommandSourceStack> WOODS = (context, builder) -> {
        builder.suggest("all");
        for (FloorDef def : FloorDefs.all()) {
            for (jp.amemaru.lostconnection.tower.FloorFeatures.LostWoods woods : def.features().lostWoods()) {
                builder.suggest(woods.id());
            }
        }
        return builder.buildFuture();
    };

    private StoryCommands() {
    }

    // ---------------------------------------------------------------- map

    static LiteralArgumentBuilder<CommandSourceStack> mapCommand() {
        return Commands.literal("map")
                .then(Commands.literal("build")
                        .then(Commands.literal("floor")
                                // 12月12日（Phase 9 その4）：すべての階を、1つずつ順に建てる（公開の前の準備）
                                .then(Commands.literal("all").executes(ctx -> FloorBuild.buildAll(ctx.getSource(), false))
                                        .then(Commands.literal("missing").executes(ctx -> FloorBuild.buildAll(ctx.getSource(), true)))
                                        .then(Commands.literal("stop").executes(ctx -> FloorBuild.stopAll(ctx.getSource()))))
                                .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                        .executes(ctx -> FloorBuild.build(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"))))));
    }

    // ---------------------------------------------------------------- floor

    static LiteralArgumentBuilder<CommandSourceStack> floorCommand() {
        return Commands.literal("floor")
                .then(Commands.literal("list").executes(ctx -> listFloors(ctx.getSource())))
                .then(Commands.literal("unlock")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .executes(ctx -> unlock(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor")))
                                .then(Commands.literal("in")
                                        .then(Commands.argument("minutes", DoubleArgumentType.doubleArg(0.1, 1440.0))
                                                .executes(ctx -> scheduleUnlock(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        DoubleArgumentType.getDouble(ctx, "minutes")))))))
                .then(Commands.literal("lock")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .executes(ctx -> lock(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor")))))
                .then(Commands.literal("status")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .executes(ctx -> status(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor")))))
                .then(Commands.literal("tp")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .executes(ctx -> tp(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"), "entrance",
                                        List.of(ctx.getSource().getPlayerOrException())))
                                .then(Commands.argument("spot", StringArgumentType.word()).suggests(SPOTS)
                                        .executes(ctx -> tp(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                StringArgumentType.getString(ctx, "spot"), List.of(ctx.getSource().getPlayerOrException())))
                                        .then(Commands.argument("targets", EntityArgument.players())
                                                .executes(ctx -> tp(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        StringArgumentType.getString(ctx, "spot"), EntityArgument.getPlayers(ctx, "targets")))))))
                .then(Commands.literal("return")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> {
                                    for (ServerPlayer player : EntityArgument.getPlayers(ctx, "targets")) {
                                        TowerService.returnToGate(player);
                                    }
                                    return 1;
                                })))
                // Phase 8 その1：迷いの森をつなぐ・ほどき直す（確かめ用）
                .then(Commands.literal("woods")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("tie")
                                        .then(Commands.argument("woods", StringArgumentType.word()).suggests(WOODS)
                                                .executes(ctx -> tieWoods(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        StringArgumentType.getString(ctx, "woods")))))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> {
                                            jp.amemaru.lostconnection.tower.forest.LostWoodsService.onDayChanged(ctx.getSource().getServer());
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.woods_reset"), true);
                                            return 1;
                                        }))))
                // Phase 8 その1：中継の灯をともす・消す（確かめ用）
                .then(Commands.literal("waypoint")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("light")
                                        .then(Commands.argument("index", IntegerArgumentType.integer(1, 64))
                                                .then(Commands.argument("targets", EntityArgument.players())
                                                        .executes(ctx -> lightWaypoint(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                                IntegerArgumentType.getInteger(ctx, "index") - 1, EntityArgument.getPlayers(ctx, "targets"))))))
                                .then(Commands.literal("clear")
                                        .then(Commands.argument("targets", EntityArgument.players())
                                                .executes(ctx -> {
                                                    for (ServerPlayer player : EntityArgument.getPlayers(ctx, "targets")) {
                                                        jp.amemaru.lostconnection.tower.forest.WaypointService.Data.get(ctx.getSource().getServer())
                                                                .clear(player.getUUID());
                                                    }
                                                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.waypoints_cleared"), true);
                                                    return 1;
                                                })))))
                // Phase 8 その2：水門を開く・閉じる（確かめ用。閉じると水が戻る）
                .then(Commands.literal("floodgate")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("open")
                                        .then(Commands.argument("gate", com.mojang.brigadier.arguments.StringArgumentType.word()).suggests(GATES)
                                                .executes(ctx -> openGates(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "gate")))))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> {
                                            jp.amemaru.lostconnection.tower.waterway.FloodgateService.onDayChanged(ctx.getSource().getServer());
                                            AdminCommands.log(ctx.getSource(), "floor floodgate reset");
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.floodgates_reset"), true);
                                            return 1;
                                        }))))
                // 11月24日（4階）：壁画を戻す・崩す（封印の条件 murals の確かめ用）
                .then(Commands.literal("murals")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("solve")
                                        .executes(ctx -> solveMurals(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"))))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> {
                                            jp.amemaru.lostconnection.tower.temple.TempleService.onDayChanged(ctx.getSource().getServer());
                                            AdminCommands.log(ctx.getSource(), "floor murals reset");
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.murals_reset"), true);
                                            return 1;
                                        }))))
                // 11月25日（6階）：記憶の氷像を溶かす・凍らせる（封印の条件 statues の確かめ用）・熱の結晶を渡す
                .then(Commands.literal("statues")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("thaw")
                                        .executes(ctx -> thawStatues(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"), ""))
                                        .then(Commands.argument("statue", com.mojang.brigadier.arguments.StringArgumentType.word())
                                                .executes(ctx -> thawStatues(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "statue")))))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> {
                                            jp.amemaru.lostconnection.tower.village.VillageService.onDayChanged(ctx.getSource().getServer());
                                            AdminCommands.log(ctx.getSource(), "floor statues reset");
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.statues_reset"), true);
                                            return 1;
                                        }))))
                // 11月25日（7階）：光の迷路を解く・朝に戻す。合言葉の扉の印をつける・消す（確かめ用）
                .then(Commands.literal("lights")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("solve")
                                        .executes(ctx -> solveLights(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"), ""))
                                        .then(Commands.argument("maze", com.mojang.brigadier.arguments.StringArgumentType.word())
                                                .executes(ctx -> solveLights(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "maze")))))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> {
                                            jp.amemaru.lostconnection.tower.iceforest.LightMazeService.onDayChanged(ctx.getSource().getServer());
                                            AdminCommands.log(ctx.getSource(), "floor lights reset");
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.lights_reset"), true);
                                            return 1;
                                        }))))
                // 11月25日（8階）：鐘の組を鳴らしきる・朝に戻す（確かめ用）
                .then(Commands.literal("bells")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("solve")
                                        .executes(ctx -> solveBells(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"), ""))
                                        .then(Commands.argument("group", com.mojang.brigadier.arguments.StringArgumentType.word())
                                                .executes(ctx -> solveBells(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "group")))))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> {
                                            jp.amemaru.lostconnection.tower.lake.BellService.onDayChanged(ctx.getSource().getServer());
                                            AdminCommands.log(ctx.getSource(), "floor bells reset");
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.bells_reset"), true);
                                            return 1;
                                        }))))
                // 11月28日（9階）：王家の肖像画を戻す（組ごと・すべて）・朝に戻す・女王の隠し扉を開ける（確かめ用）
                .then(Commands.literal("lineage")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("solve")
                                        .executes(ctx -> solveLineage(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"), ""))
                                        .then(Commands.argument("group", com.mojang.brigadier.arguments.StringArgumentType.word())
                                                .executes(ctx -> solveLineage(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "group")))))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> {
                                            jp.amemaru.lostconnection.tower.castle.LineageService.onDayChanged(ctx.getSource().getServer());
                                            AdminCommands.log(ctx.getSource(), "floor lineage reset");
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.lineage_reset"), true);
                                            return 1;
                                        }))
                                .then(Commands.literal("queen")
                                        .executes(ctx -> openQueen(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"))))
                                // 11月30日：女王の抜け道の隠し戸を、すべて開ける（確かめ用・CIの写真）
                                .then(Commands.literal("passage")
                                        .executes(ctx -> openPassage(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"))))))
                // 11月30日（10階）：記憶の灯をすべてともして組を開く・朝に戻す（確かめ用）
                .then(Commands.literal("lamps")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("solve")
                                        .executes(ctx -> solveLamps(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"))))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> {
                                            jp.amemaru.lostconnection.tower.throne.MemoryLampService.onDayChanged(ctx.getSource().getServer());
                                            AdminCommands.log(ctx.getSource(), "floor lamps reset");
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.lamps_reset"), true);
                                            return 1;
                                        }))))
                // 11月30日（11階）：線路の荷車を、目当てに届いたことにする・朝に戻す（確かめ用）。分かれ道を切り替える
                .then(Commands.literal("tracks")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("solve")
                                        .executes(ctx -> solveTracks(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"))))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> {
                                            jp.amemaru.lostconnection.tower.mine.TrackService.onDayChanged(ctx.getSource().getServer());
                                            AdminCommands.log(ctx.getSource(), "floor tracks reset");
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.tracks_reset"), true);
                                            return 1;
                                        }))
                                .then(Commands.literal("switch")
                                        .then(Commands.argument("junction", StringArgumentType.word())
                                                .executes(ctx -> switchJunction(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        StringArgumentType.getString(ctx, "junction")))))))
                // 12月1日（12階）：双つの炉の鍵を鍛え上げたことにする・朝に戻す・ひとつの炉を鍛え上げる（物語の印も流す。確かめ用）
                .then(Commands.literal("forge")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("solve")
                                        .executes(ctx -> solveForge(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"))))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> {
                                            jp.amemaru.lostconnection.tower.forge.ForgeService.onDayChanged(ctx.getSource().getServer());
                                            AdminCommands.log(ctx.getSource(), "floor forge reset");
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.forge_reset"), true);
                                            return 1;
                                        }))
                                .then(Commands.literal("furnace")
                                        .then(Commands.argument("furnace", StringArgumentType.word())
                                                .executes(ctx -> forgeFurnace(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        StringArgumentType.getString(ctx, "furnace")))))))
                // 12月1日（13階）：記録をすべて再構成したことにする・朝に戻す・ひとつの記録の欠片をそろえる（再構成は再構成台で。確かめ用）
                .then(Commands.literal("archive")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("solve")
                                        .executes(ctx -> solveArchive(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"))))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> {
                                            jp.amemaru.lostconnection.tower.archive.ArchiveService.onDayChanged(ctx.getSource().getServer());
                                            AdminCommands.log(ctx.getSource(), "floor archive reset");
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.archive_reset"), true);
                                            return 1;
                                        }))
                                .then(Commands.literal("gather")
                                        .then(Commands.argument("record", StringArgumentType.word())
                                                .executes(ctx -> gatherArchive(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        StringArgumentType.getString(ctx, "record")))))))
                // 12月1日（14階）：4つの封印を解いたことにする・朝に戻す・ひとつの封印盤を構えたことにする（確かめ用）
                .then(Commands.literal("seals")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("solve")
                                        .executes(ctx -> solveSeals(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"))))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> {
                                            jp.amemaru.lostconnection.tower.lab.BulkheadService.onDayChanged(ctx.getSource().getServer());
                                            AdminCommands.log(ctx.getSource(), "floor seals reset");
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.seals_reset"), true);
                                            return 1;
                                        }))
                                .then(Commands.literal("arm")
                                        .then(Commands.argument("console", StringArgumentType.word())
                                                .executes(ctx -> armSeal(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        StringArgumentType.getString(ctx, "console")))))))
                // 12月1日（15階）：結び門を開けたことにする（門を選べる）・朝に戻す・結び目をひとつともす・断ち切りをすべて消す（確かめ用）
                .then(Commands.literal("knots")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("solve")
                                        .executes(ctx -> solveKnots(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"), null))
                                        .then(Commands.argument("gate", StringArgumentType.word())
                                                .executes(ctx -> solveKnots(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        StringArgumentType.getString(ctx, "gate")))))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> {
                                            jp.amemaru.lostconnection.tower.nexus.NexusService.onDayChanged(ctx.getSource().getServer());
                                            jp.amemaru.lostconnection.combat.CutService.clearAll(ctx.getSource().getServer());
                                            AdminCommands.log(ctx.getSource(), "floor knots reset");
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.knots_reset"), true);
                                            return 1;
                                        }))
                                .then(Commands.literal("tie")
                                        .then(Commands.argument("gate", StringArgumentType.word())
                                                .executes(ctx -> tieKnot(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        StringArgumentType.getString(ctx, "gate")))))))
                // 12月6日（16階）：灯の橋をすべて架けたことにする（灯だけ）・朝に戻す・橋をひとつ架ける（solo：ひとりの橋）
                .then(Commands.literal("bridges")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("solve")
                                        .executes(ctx -> solveBridges(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"))))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> {
                                            jp.amemaru.lostconnection.tower.sky.SkyService.onDayChanged(ctx.getSource().getServer());
                                            AdminCommands.log(ctx.getSource(), "floor bridges reset");
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.bridges_reset"), true);
                                            return 1;
                                        }))
                                .then(Commands.literal("raise")
                                        .then(Commands.argument("bridge", StringArgumentType.word())
                                                .executes(ctx -> raiseBridge(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        StringArgumentType.getString(ctx, "bridge"), false))
                                                .then(Commands.literal("solo")
                                                        .executes(ctx -> raiseBridge(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                                StringArgumentType.getString(ctx, "bridge"), true)))))))
                // 12月6日（16階）：天門を開ける（NULLの声は流さない）・閉じる（物語フラグ heaven_gate と、NULLの声を消す）・NULLの声を流す
                .then(Commands.literal("gate")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("open").executes(ctx -> setHeavenGate(ctx.getSource(), true)))
                                .then(Commands.literal("close").executes(ctx -> setHeavenGate(ctx.getSource(), false)))
                                .then(Commands.literal("voice").executes(ctx -> {
                                    net.minecraft.server.level.ServerLevel tower = jp.amemaru.lostconnection.tower.FloorDefs.towerLevel(
                                            ctx.getSource().getServer());
                                    jp.amemaru.lostconnection.tower.sky.SkyService.startVoice(ctx.getSource().getServer(),
                                            tower == null ? 0L : tower.getGameTime() + 20);
                                    AdminCommands.log(ctx.getSource(), "floor gate voice");
                                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.null_voice"), true);
                                    return 1;
                                }))))
                // 12月6日（17階）：つぼみの門をすべて開けたことにする・朝に戻す・門のそばで花を咲かせる・NULLの過去の物語フラグ
                .then(Commands.literal("blooms")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("solve")
                                        .executes(ctx -> solveBlooms(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"))))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> {
                                            jp.amemaru.lostconnection.tower.garden.GardenService.onDayChanged(ctx.getSource().getServer());
                                            AdminCommands.log(ctx.getSource(), "floor blooms reset");
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.blooms_reset"), true);
                                            return 1;
                                        }))
                                .then(Commands.literal("bloom")
                                        .then(Commands.argument("gate", StringArgumentType.word())
                                                .executes(ctx -> bloomGate(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        StringArgumentType.getString(ctx, "gate"), 1))
                                                .then(Commands.argument("count", IntegerArgumentType.integer(1, 64))
                                                        .executes(ctx -> bloomGate(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                                StringArgumentType.getString(ctx, "gate"), IntegerArgumentType.getInteger(ctx, "count"))))))
                                .then(Commands.literal("null_past")
                                        .then(Commands.literal("on").executes(ctx -> setNullPast(ctx.getSource(), true)))
                                        .then(Commands.literal("off").executes(ctx -> setNullPast(ctx.getSource(), false))))))
                // 12月7日（18階）：誓いの文を完成させたことにする・朝に戻す・欠片をはめたことにする・天秤の扉を開ける・
                // NULLの目的の物語フラグ・問いの答えの記録を消す
                .then(Commands.literal("oath")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("solve")
                                        .executes(ctx -> solveOath(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"))))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> {
                                            jp.amemaru.lostconnection.tower.sanctum.SanctumService.onDayChanged(ctx.getSource().getServer());
                                            AdminCommands.log(ctx.getSource(), "floor oath reset");
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.oath_reset"), true);
                                            return 1;
                                        }))
                                .then(Commands.literal("insert")
                                        .then(Commands.argument("phrase", StringArgumentType.word())
                                                .executes(ctx -> insertOath(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        StringArgumentType.getString(ctx, "phrase")))))
                                .then(Commands.literal("balance")
                                        .executes(ctx -> openBalances(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"))))
                                .then(Commands.literal("null_goal")
                                        .then(Commands.literal("on").executes(ctx -> setNullGoal(ctx.getSource(), true)))
                                        .then(Commands.literal("off").executes(ctx -> setNullGoal(ctx.getSource(), false))))
                                .then(Commands.literal("answers_clear")
                                        .executes(ctx -> {
                                            jp.amemaru.lostconnection.story.AnswerRecord.get(ctx.getSource().getServer()).clear();
                                            AdminCommands.log(ctx.getSource(), "floor oath answers_clear");
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.answers_cleared"), true);
                                            return 1;
                                        }))))
                // 12月7日（19階）：循環路をつないだことにする・朝に戻す。中枢の扉（物語フラグ ch4/core_gate）を開ける・閉じる・ようす
                // （0-A 11章「19階が攻略されていなくても、管理者が中枢の扉を開けられる」）
                .then(Commands.literal("circuits")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("connect")
                                        .then(Commands.argument("circuit", StringArgumentType.word())
                                                .executes(ctx -> connectCircuit(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        StringArgumentType.getString(ctx, "circuit")))))
                                .then(Commands.literal("solve")
                                        .executes(ctx -> solveCircuits(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"))))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> {
                                            jp.amemaru.lostconnection.tower.core.CoreService.onDayChanged(ctx.getSource().getServer());
                                            AdminCommands.log(ctx.getSource(), "floor circuits reset");
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.circuits_reset"), true);
                                            return 1;
                                        }))))
                .then(Commands.literal("gates")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("open").executes(ctx -> setCoreGate(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"), true)))
                                .then(Commands.literal("close").executes(ctx -> setCoreGate(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"), false)))
                                .then(Commands.literal("status").executes(ctx -> coreStatus(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"))))))
                // 12月1日：14日目の剣の仕上げ（ドランとの二人打ち）。reset：台帳を空に・status：ようす・forge：打ったことにする・
                // start：二人打ちを始める（条件を見る）・auto：拍に合わせてひとりでに刻む（CI の写真）
                .then(Commands.literal("sword")
                        .then(Commands.literal("reset").executes(ctx -> {
                            jp.amemaru.lostconnection.town.TwinForgeService.reset(ctx.getSource().getServer());
                            AdminCommands.log(ctx.getSource(), "floor sword reset");
                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.sword.reset"), true);
                            return 1;
                        }))
                        .then(Commands.literal("status").executes(ctx -> {
                            for (String line : jp.amemaru.lostconnection.town.TwinForgeService.describe(ctx.getSource().getServer())) {
                                ctx.getSource().sendSuccess(() -> Component.literal(line), false);
                            }
                            return 1;
                        }))
                        .then(Commands.literal("forge")
                                .then(Commands.argument("target", EntityArgument.player()).executes(ctx -> {
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                    boolean done = jp.amemaru.lostconnection.town.TwinForgeService.forge(target);
                                    AdminCommands.log(ctx.getSource(), "floor sword forge " + target.getGameProfile().getName());
                                    ctx.getSource().sendSuccess(() -> done ? Component.translatable("commands.amemaru.sword.forged", target.getDisplayName())
                                            : Component.translatable("commands.amemaru.sword.not_forged"), true);
                                    return done ? 1 : 0;
                                })))
                        .then(Commands.literal("start")
                                .then(Commands.argument("target", EntityArgument.player()).executes(ctx ->
                                        jp.amemaru.lostconnection.town.TwinForgeService.start(EntityArgument.getPlayer(ctx, "target")) ? 1 : 0)))
                        .then(Commands.literal("auto")
                                .then(Commands.argument("target", EntityArgument.player()).executes(ctx -> {
                                    jp.amemaru.lostconnection.town.TwinForgeService.ciAuto(EntityArgument.getPlayer(ctx, "target"));
                                    return 1;
                                }))))
                // 11月30日（11階）：熱を決める（確かめ用）
                .then(Commands.literal("heat")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("value", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg(0.0, 1000.0))
                                        .executes(ctx -> {
                                            double value = com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx, "value");
                                            int n = 0;
                                            for (ServerPlayer player : EntityArgument.getPlayers(ctx, "targets")) {
                                                jp.amemaru.lostconnection.tower.mine.HeatService.setHeat(player, value);
                                                n++;
                                            }
                                            int count = n;
                                            AdminCommands.log(ctx.getSource(), "floor heat " + value);
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.heat_set", count,
                                                    String.format(java.util.Locale.ROOT, "%.0f", value)), true);
                                            return count;
                                        }))))
                // 11月30日（10階）：温もりの灯を渡す（氷像を溶かす確かめ用）
                .then(Commands.literal("lantern")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> {
                                    for (ServerPlayer player : EntityArgument.getPlayers(ctx, "targets")) {
                                        net.minecraft.world.item.ItemStack stack = jp.amemaru.lostconnection.tower.throne.WarmthService
                                                .lantern(player.level().getGameTime());
                                        if (!player.getInventory().add(stack)) {
                                            player.drop(stack, false);
                                        }
                                    }
                                    AdminCommands.log(ctx.getSource(), "floor lantern");
                                    return 1;
                                })))
                .then(Commands.literal("passphrase")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("done")
                                        .then(Commands.argument("targets", EntityArgument.players())
                                                .executes(ctx -> passphrase(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        EntityArgument.getPlayers(ctx, "targets"), true))))
                                .then(Commands.literal("reset")
                                        .then(Commands.argument("targets", EntityArgument.players())
                                                .executes(ctx -> passphrase(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        EntityArgument.getPlayers(ctx, "targets"), false))))))
                .then(Commands.literal("heat")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> {
                                    for (ServerPlayer player : EntityArgument.getPlayers(ctx, "targets")) {
                                        net.minecraft.world.item.ItemStack stack = jp.amemaru.lostconnection.tower.village.VillageService
                                                .heatCrystal(player.level().getGameTime());
                                        if (!player.getInventory().add(stack)) {
                                            player.drop(stack, false);
                                        }
                                    }
                                    AdminCommands.log(ctx.getSource(), "floor heat");
                                    return 1;
                                })))
                // 11月24日（5階）：祭壇の警戒を消す・上げる（確かめ用）
                .then(Commands.literal("alert")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("clear")
                                        .executes(ctx -> {
                                            int floor = IntegerArgumentType.getInteger(ctx, "floor");
                                            jp.amemaru.lostconnection.tower.altar.AltarService.clearAlert(floor);
                                            AdminCommands.log(ctx.getSource(), "floor alert " + floor + " clear");
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.floor.alert", 0), true);
                                            return 1;
                                        }))))
                // 11月24日：名のある魔物を倒した印をつける・消す（封印の条件 guardians の確かめ用）
                .then(Commands.literal("guardians")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.literal("done")
                                        .then(Commands.argument("targets", EntityArgument.players())
                                                .executes(ctx -> setGuardians(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        EntityArgument.getPlayers(ctx, "targets"), true))))
                                .then(Commands.literal("reset")
                                        .then(Commands.argument("targets", EntityArgument.players())
                                                .executes(ctx -> setGuardians(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                        EntityArgument.getPlayers(ctx, "targets"), false))))));
    }

    /** 11階の線路の荷車を、目当てに届いたことにする（門が開く）。 */
    private static int solveTracks(CommandSourceStack source, int floor) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().tracks() == null) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_tracks", floor));
            return 0;
        }
        jp.amemaru.lostconnection.tower.mine.TrackService.solve(source.getServer(), def);
        int[] count = jp.amemaru.lostconnection.tower.mine.TrackService.count(source.getServer(), def);
        AdminCommands.log(source, "floor tracks " + floor + " solve");
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.tracks_solved", floor, count[0], count[1]), true);
        return 1;
    }

    /** 12階の双つの炉の鍵を、すべて鍛え上げたことにする（大扉が開く）。 */
    private static int solveForge(CommandSourceStack source, int floor) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().forge() == null) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_forge", floor));
            return 0;
        }
        jp.amemaru.lostconnection.tower.forge.ForgeService.solve(source.getServer(), def);
        int[] count = jp.amemaru.lostconnection.tower.forge.ForgeService.count(source.getServer(), def);
        AdminCommands.log(source, "floor forge " + floor + " solve");
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.forge_solved", floor, count[0], count[1]), true);
        return 1;
    }

    /** 13階の記録を、すべて再構成したことにする（記録庫の大扉が開く。記録の文は流さない）。 */
    private static int solveArchive(CommandSourceStack source, int floor) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().archive() == null) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_archive", floor));
            return 0;
        }
        jp.amemaru.lostconnection.tower.archive.ArchiveService.solve(source.getServer(), def);
        int[] count = jp.amemaru.lostconnection.tower.archive.ArchiveService.count(source.getServer(), def);
        AdminCommands.log(source, "floor archive " + floor + " solve");
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.archive_solved", floor, count[0], count[1]), true);
        return 1;
    }

    /** 14階の4つの封印を、解いたことにする（第一隔壁が開く）。 */
    private static int solveSeals(CommandSourceStack source, int floor) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().bulkhead() == null) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_seals", floor));
            return 0;
        }
        jp.amemaru.lostconnection.tower.lab.BulkheadService.solve(source.getServer(), def);
        AdminCommands.log(source, "floor seals " + floor + " solve");
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.seals_solved", floor), true);
        return 1;
    }

    /** 15階の結び門を開けたことにする（{@code gate} があれば、その門だけ）。 */
    private static int solveKnots(CommandSourceStack source, int floor, @javax.annotation.Nullable String gate) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().nexus() == null || gate != null && def.features().nexus().gate(gate) == null) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_knots", floor));
            return 0;
        }
        jp.amemaru.lostconnection.tower.nexus.NexusService.solve(source.getServer(), def, gate);
        AdminCommands.log(source, "floor knots " + floor + " solve" + (gate == null ? "" : " " + gate));
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.knots_solved", floor), true);
        return 1;
    }

    /** 16階の灯の橋を、すべて架けたことにする（天門の枠の灯がそろう。橋は架けない）。 */
    private static int solveBridges(CommandSourceStack source, int floor) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().sky() == null) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_bridges", floor));
            return 0;
        }
        jp.amemaru.lostconnection.tower.sky.SkyService.solve(source.getServer(), def);
        AdminCommands.log(source, "floor bridges " + floor + " solve");
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.bridges_solved", floor), true);
        return 1;
    }

    /** 16階の光の橋をひとつ架ける（{@code solo}：ひとりの橋。時間で消える）。 */
    private static int raiseBridge(CommandSourceStack source, int floor, String bridge, boolean solo) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().sky() == null
                || !jp.amemaru.lostconnection.tower.sky.SkyService.raiseAdmin(source.getServer(), def, bridge, solo)) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_bridge", bridge));
            return 0;
        }
        AdminCommands.log(source, "floor bridges " + floor + " raise " + bridge + (solo ? " solo" : ""));
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.bridge_raised", bridge), true);
        return 1;
    }

    /** 17階のつぼみの門を、すべて開けたことにする（大つぼみの門も。封印の条件 blooms がそろう）。 */
    private static int solveBlooms(CommandSourceStack source, int floor) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().garden() == null) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_garden", floor));
            return 0;
        }
        jp.amemaru.lostconnection.tower.garden.GardenService.solve(source.getServer(), def);
        AdminCommands.log(source, "floor blooms " + floor + " solve");
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.blooms_solved", floor), true);
        return 1;
    }

    /** 17階のつぼみの門のそばで、記憶の花を {@code count} 咲かせる（{@code gate} が「none」なら、門のない所。階じゅうの数だけ）。 */
    private static int bloomGate(CommandSourceStack source, int floor, String gate, int count) {
        FloorDef def = FloorDefs.byNumber(floor);
        String id = "none".equals(gate) ? "" : gate;
        if (def == null || def.features().garden() == null
                || !jp.amemaru.lostconnection.tower.garden.GardenService.bloomAdmin(source.getServer(), def, id, count)) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_bud_gate", gate));
            return 0;
        }
        AdminCommands.log(source, "floor blooms " + floor + " bloom " + gate + " " + count);
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.bloomed", gate, count), true);
        return 1;
    }

    /** 19階の循環路 {@code circuit} を、その日のうちに、つないだことにする。 */
    private static int connectCircuit(CommandSourceStack source, int floor, String circuit) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().core() == null) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_core", floor));
            return 0;
        }
        if (!jp.amemaru.lostconnection.tower.core.CoreService.connectAdmin(source.getServer(), def, circuit, source.getTextName())) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_circuit", circuit));
            return 0;
        }
        AdminCommands.log(source, "floor circuits " + floor + " connect " + circuit);
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.circuit_connected", circuit), true);
        return 1;
    }

    /** 19階の循環路を、その日のうちに、すべてつないだことにする（封印の条件 circuits がそろう）。 */
    private static int solveCircuits(CommandSourceStack source, int floor) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().core() == null) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_core", floor));
            return 0;
        }
        jp.amemaru.lostconnection.tower.core.CoreService.solve(source.getServer(), def, source.getTextName());
        AdminCommands.log(source, "floor circuits " + floor + " solve");
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.circuits_solved", floor), true);
        return 1;
    }

    /** 19階の中枢の扉を開ける・閉じる（物語フラグ ch4/core_gate。四門を突破していなくても開けられる）。 */
    private static int setCoreGate(CommandSourceStack source, int floor, boolean open) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().core() == null) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_core", floor));
            return 0;
        }
        if (open) {
            jp.amemaru.lostconnection.tower.core.CoreService.openCore(source.getServer());
        } else {
            jp.amemaru.lostconnection.tower.core.CoreService.closeCore(source.getServer());
        }
        AdminCommands.log(source, "floor gates " + floor + " " + (open ? "open" : "close"));
        source.sendSuccess(() -> Component.translatable(open ? "commands.amemaru.floor.core_opened" : "commands.amemaru.floor.core_closed"), true);
        return 1;
    }

    /** 19階のようす（つないだ循環路・中枢の扉・門の結界）。 */
    private static int coreStatus(CommandSourceStack source, int floor) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().core() == null) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_core", floor));
            return 0;
        }
        int[] count = jp.amemaru.lostconnection.tower.core.CoreService.count(source.getServer(), def);
        boolean open = jp.amemaru.lostconnection.tower.core.CoreService.coreOpen(source.getServer());
        StringBuilder gates = new StringBuilder();
        for (jp.amemaru.lostconnection.tower.FloorFeatures.Gate g : def.features().core().gates()) {
            if (gates.length() > 0) {
                gates.append(" ");
            }
            gates.append(g.id()).append(jp.amemaru.lostconnection.tower.core.CoreService.gateOpen(def, g.id()) ? "○" : "×");
        }
        String gateText = gates.toString();
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.core_status", count[0], count[1],
                Component.translatable(open ? "commands.amemaru.floor.core_state_open" : "commands.amemaru.floor.core_state_closed"),
                gateText), false);
        return 1;
    }

    /** 18階の誓いの文を、その日のうちに完成させたことにする（天秤の扉も開ける。封印の条件 oath がそろう）。 */
    private static int solveOath(CommandSourceStack source, int floor) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().sanctum() == null) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_sanctum", floor));
            return 0;
        }
        jp.amemaru.lostconnection.tower.sanctum.SanctumService.solve(source.getServer(), def, source.getTextName());
        AdminCommands.log(source, "floor oath " + floor + " solve");
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.oath_solved", floor), true);
        return 1;
    }

    /** 18階の誓いの碑に、欠片 {@code phrase} をはめたことにする。 */
    private static int insertOath(CommandSourceStack source, int floor, String phrase) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().sanctum() == null
                || !jp.amemaru.lostconnection.tower.sanctum.SanctumService.insertAdmin(source.getServer(), def, phrase, source.getTextName())) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_phrase", phrase));
            return 0;
        }
        AdminCommands.log(source, "floor oath " + floor + " insert " + phrase);
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.oath_inserted", phrase), true);
        return 1;
    }

    /** 18階の天秤の扉を、その日のうちに開ける。 */
    private static int openBalances(CommandSourceStack source, int floor) {
        FloorDef def = FloorDefs.byNumber(floor);
        net.minecraft.server.level.ServerLevel tower = FloorDefs.towerLevel(source.getServer());
        if (def == null || def.features().sanctum() == null || tower == null) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_sanctum", floor));
            return 0;
        }
        for (jp.amemaru.lostconnection.tower.FloorFeatures.Balance b : def.features().sanctum().balances()) {
            jp.amemaru.lostconnection.tower.sanctum.SanctumService.openBalance(source.getServer(), tower, def, b);
        }
        AdminCommands.log(source, "floor oath " + floor + " balance");
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.balance_opened", floor), true);
        return 1;
    }

    /** 18階の物語フラグ null_goal（最終断絶の計画書を読んだ）を立てる・消す。 */
    private static int setNullGoal(CommandSourceStack source, boolean on) {
        jp.amemaru.lostconnection.tower.sanctum.SanctumService.setNullGoal(source.getServer(), on);
        AdminCommands.log(source, "floor oath null_goal " + (on ? "on" : "off"));
        source.sendSuccess(() -> Component.translatable(on ? "commands.amemaru.floor.null_goal_on" : "commands.amemaru.floor.null_goal_off"), true);
        return 1;
    }

    /** 17階の物語フラグ null_past（NULLの観察記録を読んだ）を立てる・消す。 */
    private static int setNullPast(CommandSourceStack source, boolean on) {
        jp.amemaru.lostconnection.tower.garden.GardenService.setNullPast(source.getServer(), on);
        AdminCommands.log(source, "floor blooms null_past " + (on ? "on" : "off"));
        source.sendSuccess(() -> Component.translatable(on ? "commands.amemaru.floor.null_past_on" : "commands.amemaru.floor.null_past_off"), true);
        return 1;
    }

    /** 16階の天門を開ける・閉じる（物語フラグ heaven_gate）。 */
    private static int setHeavenGate(CommandSourceStack source, boolean open) {
        jp.amemaru.lostconnection.tower.sky.SkyService.setGate(source.getServer(), open);
        AdminCommands.log(source, "floor gate " + (open ? "open" : "close"));
        source.sendSuccess(() -> Component.translatable(open ? "commands.amemaru.floor.gate_opened" : "commands.amemaru.floor.gate_closed"), true);
        return 1;
    }

    /** 15階の結び門の結び目を、ひとつともしたことにする（要る数がそろえば開く）。 */
    private static int tieKnot(CommandSourceStack source, int floor, String gate) {
        FloorDef def = FloorDefs.byNumber(floor);
        String pair = "admin:" + source.getServer().overworld().getGameTime();
        if (def == null || def.features().nexus() == null
                || !jp.amemaru.lostconnection.tower.nexus.NexusService.tieAdmin(source.getServer(), def, gate, pair)) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_knots", floor));
            return 0;
        }
        AdminCommands.log(source, "floor knots " + floor + " tie " + gate);
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.knot_tied", gate), true);
        return 1;
    }

    /** 14階のひとつの封印盤を、構えたことにする（4つ目なら封印が解ける）。 */
    private static int armSeal(CommandSourceStack source, int floor, String console) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().bulkhead() == null
                || !jp.amemaru.lostconnection.tower.lab.BulkheadService.armAdmin(source.getServer(), def, console)) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_console", console));
            return 0;
        }
        AdminCommands.log(source, "floor seals " + floor + " arm " + console);
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.console_armed", console), true);
        return 1;
    }

    /** 13階のひとつの記録の欠片を、すべて拾ったことにする（再構成台で再構成すると、記録の文が流れる）。 */
    private static int gatherArchive(CommandSourceStack source, int floor, String record) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().archive() == null
                || !jp.amemaru.lostconnection.tower.archive.ArchiveService.gather(source.getServer(), def, record)) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_record", record));
            return 0;
        }
        AdminCommands.log(source, "floor archive " + floor + " gather " + record);
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.record_gathered", record), true);
        return 1;
    }

    /** 12階のひとつの炉を、鍛え上げたことにする（まわりの人に、その炉の物語を流す）。 */
    private static int forgeFurnace(CommandSourceStack source, int floor, String furnace) {
        FloorDef def = FloorDefs.byNumber(floor);
        java.util.List<net.minecraft.server.level.ServerPlayer> near = new java.util.ArrayList<>();
        if (source.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
            near.add(player);
        }
        if (def == null || def.features().forge() == null
                || !jp.amemaru.lostconnection.tower.forge.ForgeService.forgeNow(source.getServer(), def, furnace, near)) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_furnace", furnace));
            return 0;
        }
        AdminCommands.log(source, "floor forge " + floor + " furnace " + furnace);
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.furnace_forged", furnace), true);
        return 1;
    }

    /** 11階の分かれ道を切り替える（決まった秒だけ）。 */
    private static int switchJunction(CommandSourceStack source, int floor, String junction) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().tracks() == null
                || !jp.amemaru.lostconnection.tower.mine.TrackService.adminSwitch(source.getServer(), def, junction)) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_junction", junction));
            return 0;
        }
        AdminCommands.log(source, "floor tracks " + floor + " switch " + junction);
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.junction_switched", junction), true);
        return 1;
    }

    /** 10階の記憶の灯を、すべてともし、組を開いたことにする。 */
    private static int solveLamps(CommandSourceStack source, int floor) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().memoryLamps() == null) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_lamps", floor));
            return 0;
        }
        jp.amemaru.lostconnection.tower.throne.MemoryLampService.solve(source.getServer(), def);
        int[] count = jp.amemaru.lostconnection.tower.throne.MemoryLampService.count(source.getServer(), def);
        AdminCommands.log(source, "floor lamps " + floor + " solve");
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.lamps_solved", floor, count[0], count[1]), true);
        return 1;
    }

    /** 9階の王家の肖像画を、戻したことにする（group が "" なら、すべて）。 */
    private static int solveLineage(CommandSourceStack source, int floor, String group) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().lineage() == null) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_lineage", floor));
            return 0;
        }
        if (!group.isEmpty() && !group.equals("all") && def.features().lineage().group(group) == null) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_lineage_group", group));
            return 0;
        }
        jp.amemaru.lostconnection.tower.castle.LineageService.solve(source.getServer(), def, group.equals("all") ? "" : group);
        int[] count = jp.amemaru.lostconnection.tower.castle.LineageService.count(source.getServer(), def);
        AdminCommands.log(source, "floor lineage " + floor + " solve " + group);
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.lineage_solved", floor, count[0], count[1]), true);
        return 1;
    }

    private static int openQueen(CommandSourceStack source, int floor) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().lineage() == null || def.features().lineage().queen() == null) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_lineage", floor));
            return 0;
        }
        jp.amemaru.lostconnection.tower.castle.LineageService.openQueenDoor(source.getServer(), def, null);
        AdminCommands.log(source, "floor lineage " + floor + " queen");
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.lineage_queen", floor), true);
        return 1;
    }

    private static int openPassage(CommandSourceStack source, int floor) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().lineage() == null || def.features().lineage().passage() == null) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_lineage", floor));
            return 0;
        }
        jp.amemaru.lostconnection.tower.castle.LineageService.openPassage(source.getServer(), def, -1, null);
        AdminCommands.log(source, "floor lineage " + floor + " passage");
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.lineage_passage", floor), true);
        return 1;
    }

    private static int solveBells(CommandSourceStack source, int floor, String which) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().bells().isEmpty()) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_bells", floor));
            return 0;
        }
        int n = 0;
        for (jp.amemaru.lostconnection.tower.FloorFeatures.BellGroup group : def.features().bells()) {
            if (which.isEmpty() || group.id().equals(which)) {
                jp.amemaru.lostconnection.tower.lake.BellService.solve(source.getServer(), def, group, null);
                n++;
            }
        }
        AdminCommands.log(source, "floor bells " + floor + " solve " + which);
        int count = n;
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.bells_solved", count), true);
        return n;
    }

    /** 7階の光の迷路を解く（maze が "" なら、すべて）。 */
    private static int solveLights(CommandSourceStack source, int floor, String which) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().lightMazes().isEmpty()) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_lights", floor));
            return 0;
        }
        int n = 0;
        for (jp.amemaru.lostconnection.tower.FloorFeatures.LightMaze maze : def.features().lightMazes()) {
            if (which.isEmpty() || maze.id().equals(which)) {
                // 鏡も解き方の向きに回す（光の道が受け石まで届いて見える）
                jp.amemaru.lostconnection.tower.iceforest.LightMazeService.solveByMirrors(source.getServer(), def, maze, null);
                n++;
            }
        }
        AdminCommands.log(source, "floor lights " + floor + " solve " + which);
        int count = n;
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.lights_solved", count), true);
        return n;
    }

    /** 7階の合言葉の扉の印をつける・消す。 */
    private static int passphrase(CommandSourceStack source, int floor, Collection<ServerPlayer> players, boolean done) {
        net.minecraft.resources.ResourceLocation flag = jp.amemaru.lostconnection.tower.iceforest.PassphraseService.flag(floor);
        for (ServerPlayer player : players) {
            PlayerDataCapability.get(player).ifPresent(data -> {
                if (done) {
                    data.getStory().add(flag);
                } else {
                    data.getStory().remove(flag);
                }
                data.markDirty(jp.amemaru.lostconnection.player.PlayerData.SYNC_STORY);
            });
        }
        AdminCommands.log(source, "floor passphrase " + floor + (done ? " done" : " reset") + " x" + players.size());
        source.sendSuccess(() -> Component.translatable(done ? "commands.amemaru.floor.passphrase_done" : "commands.amemaru.floor.passphrase_reset",
                floor, players.size()), true);
        return players.size();
    }

    /** 6階の記憶の氷像を溶かす（statue が "" なら、すべて）。 */
    private static int thawStatues(CommandSourceStack source, int floor, String which) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || def.features().memoryStatues().isEmpty()) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_statues", floor));
            return 0;
        }
        int n = 0;
        for (jp.amemaru.lostconnection.tower.FloorFeatures.MemoryStatue statue : def.features().memoryStatues()) {
            if (which.isEmpty() || statue.id().equals(which)) {
                jp.amemaru.lostconnection.tower.village.VillageService.thaw(source.getServer(), def, statue, null);
                n++;
            }
        }
        AdminCommands.log(source, "floor statues " + floor + " thaw " + which);
        int count = n;
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.statues_thawed", count), true);
        return n;
    }

    private static int openGates(CommandSourceStack source, int floor, String which) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null) {
            source.sendFailure(Component.translatable("commands.amemaru.map.no_floor", floor));
            return 0;
        }
        int opened = 0;
        for (jp.amemaru.lostconnection.tower.FloorFeatures.Floodgate gate : def.features().floodgates()) {
            // 11月30日：all は封印に数える水門だけ（ひとりで回せる水門は、名前で開く）
            if (jp.amemaru.lostconnection.tower.FloorFeatures.DRAIN.equals(gate.id()) || !(which.equals("all") && gate.sealed() || which.equals(gate.id()))
                    || jp.amemaru.lostconnection.tower.waterway.FloodgateService.isOpen(source.getServer(), floor, gate.id())) {
                continue;
            }
            jp.amemaru.lostconnection.tower.waterway.FloodgateService.open(source.getServer(), def, gate, null);
            opened++;
        }
        AdminCommands.log(source, "floor floodgate " + floor + " open " + which);
        int count = opened;
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.floodgates_opened", count), true);
        return opened;
    }

    private static int solveMurals(CommandSourceStack source, int floor) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null) {
            source.sendFailure(Component.translatable("commands.amemaru.map.no_floor", floor));
            return 0;
        }
        int solved = 0;
        for (jp.amemaru.lostconnection.tower.FloorFeatures.Mural mural : def.features().murals()) {
            if (mural.display() || jp.amemaru.lostconnection.tower.temple.TempleService.solved(source.getServer(), floor, mural.id())) {
                continue;
            }
            jp.amemaru.lostconnection.tower.temple.TempleService.solve(source.getServer(), def, mural, null);
            solved++;
        }
        AdminCommands.log(source, "floor murals " + floor + " solve");
        int count = solved;
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.murals_solved", count), true);
        return solved;
    }

    private static int setGuardians(CommandSourceStack source, int floor, Collection<ServerPlayer> players, boolean done) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null) {
            source.sendFailure(Component.translatable("commands.amemaru.map.no_floor", floor));
            return 0;
        }
        List<FloorDef.Guardian> named = TowerService.namedGuardians(def);
        for (ServerPlayer player : players) {
            jp.amemaru.lostconnection.player.PlayerData data = jp.amemaru.lostconnection.player.PlayerDataCapability.get(player).orElse(null);
            if (data == null) {
                continue;
            }
            for (FloorDef.Guardian guardian : named) {
                net.minecraft.resources.ResourceLocation flag = TowerService.guardianFlag(floor, guardian.id());
                if (done) {
                    data.getStory().add(flag);
                } else {
                    data.getStory().remove(flag);
                }
            }
            data.markDirty(jp.amemaru.lostconnection.player.PlayerData.SYNC_STORY);
        }
        AdminCommands.log(source, "floor guardians " + floor + " " + (done ? "done" : "reset"));
        int count = named.size();
        source.sendSuccess(() -> Component.translatable(done ? "commands.amemaru.floor.guardians_done" : "commands.amemaru.floor.guardians_reset",
                count, players.size()), true);
        return players.size();
    }

    private static int tieWoods(CommandSourceStack source, int floor, String woods) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null) {
            source.sendFailure(Component.translatable("commands.amemaru.map.no_floor", floor));
            return 0;
        }
        int tied = 0;
        for (jp.amemaru.lostconnection.tower.FloorFeatures.LostWoods one : def.features().lostWoods()) {
            if ((woods.equals("all") || woods.equals(one.id()))
                    && jp.amemaru.lostconnection.tower.forest.LostWoodsService.adminTie(source.getServer(), floor, one.id())) {
                tied++;
            }
        }
        if (tied == 0) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_woods", woods));
            return 0;
        }
        int count = tied;
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.woods_tied", count), true);
        return tied;
    }

    private static int lightWaypoint(CommandSourceStack source, int floor, int index, Collection<ServerPlayer> players) {
        FloorDef def = FloorDefs.byNumber(floor);
        if (def == null || index < 0 || index >= def.features().waypoints().size()) {
            source.sendFailure(Component.translatable("commands.amemaru.floor.no_waypoint", index + 1));
            return 0;
        }
        jp.amemaru.lostconnection.tower.forest.WaypointService.Data data =
                jp.amemaru.lostconnection.tower.forest.WaypointService.Data.get(source.getServer());
        for (ServerPlayer player : players) {
            data.add(player.getUUID(), floor, index);
        }
        String name = def.features().waypoints().get(index).name();
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.waypoint_lit", name, players.size()), true);
        return players.size();
    }

    private static int listFloors(CommandSourceStack source) {
        ProgressionData progress = ProgressionData.get(source.getServer());
        TowerData tower = TowerData.get(source.getServer());
        source.sendSuccess(() -> Component.translatable("commands.amemaru.floor.list_header", progress.day(), progress.chapter()), false);
        for (int n = 1; n <= FloorDefs.FLOOR_COUNT; n++) {
            FloorDef def = FloorDefs.byNumber(n);
            ProgressionData.FirstKill kill = progress.firstKill(n);
            int floor = n;
            String line = n + "階" + (def != null ? "　" + def.name() : "（定義なし）")
                    + "：" + (progress.isUnlocked(n) ? "ひらいている" : "とじている")
                    + "・" + (tower.isBuilt(n) ? "建てた" : "建てていない")
                    + (progress.blessing(n) > 0 ? "・加護+" + (progress.blessing(n) * 5) + "%" : "")
                    + (kill != null ? "・初撃破：" + String.join("・", kill.members()) : "");
            if (def != null || progress.isUnlocked(n)) {
                source.sendSuccess(() -> Component.literal(line).withStyle(progress.isUnlocked(floor) ? ChatFormatting.AQUA : ChatFormatting.GRAY),
                        false);
            }
        }
        return 1;
    }

    private static int unlock(CommandSourceStack source, int floor) {
        boolean changed = ProgressionService.unlockFloor(source.getServer(), floor, true);
        AdminCommands.log(source, "floor unlock " + floor);
        source.sendSuccess(() -> Component.translatable(changed ? "commands.amemaru.floor.unlocked" : "commands.amemaru.floor.already_open",
                floor), true);
        return changed ? 1 : 0;
    }

    private static int scheduleUnlock(CommandSourceStack source, int floor, double minutes) {
        ProgressionData.Scheduled s = ProgressionService.schedule(source.getServer(), ProgressionData.ScheduleKind.UNLOCK_FLOOR, floor, "",
                minutes);
        AdminCommands.log(source, "floor unlock " + floor + " in " + minutes + " (#" + s.id() + ")");
        source.sendSuccess(() -> Component.translatable("commands.amemaru.schedule.added", s.id()), true);
        return s.id();
    }

    private static int lock(CommandSourceStack source, int floor) {
        boolean changed = ProgressionService.lockFloor(source.getServer(), floor);
        AdminCommands.log(source, "floor lock " + floor);
        source.sendSuccess(() -> Component.translatable(changed ? "commands.amemaru.floor.locked" : "commands.amemaru.floor.already_closed",
                floor), true);
        return changed ? 1 : 0;
    }

    private static int status(CommandSourceStack source, int floor) {
        FloorRuntime runtime = TowerService.runtime(floor);
        if (runtime == null) {
            source.sendFailure(Component.translatable("commands.amemaru.map.no_floor", floor));
            return 0;
        }
        BossRoom room = runtime.bossRoom();
        String text = floor + "階：湧いた敵 " + runtime.spawner().count() + "・ボスの部屋 " + (room == null ? "なし" : room.describe());
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int tp(CommandSourceStack source, int floor, String spot, Collection<ServerPlayer> players) {
        FloorDef def = FloorDefs.byNumber(floor);
        ServerLevel tower = FloorDefs.towerLevel(source.getServer());
        if (def == null || tower == null) {
            source.sendFailure(Component.translatable("commands.amemaru.map.no_floor", floor));
            return 0;
        }
        // 11月25日：enter は、遊ぶ人が門や次の階への円から入ったときと同じ（入口へ移り、初めてなら章題と階の場面が流れる）。
        // entrance は、ただ入口へ移るだけ（場面は流れない）
        if ("enter".equals(spot)) {
            for (ServerPlayer player : players) {
                TowerService.enterFloor(player, def);
            }
            return players.size();
        }
        Vec3 at;
        float yaw = def.entrance().yaw();
        float pitch = 0.0F;
        switch (spot) {
            case "boss" -> {
                if (def.bossRoom() == null) {
                    source.sendFailure(Component.translatable("commands.amemaru.floor.no_boss", floor));
                    return 0;
                }
                FloorDef.BossRoomDef room = def.bossRoom();
                Vec3 seal = Vec3.atCenterOf(room.sealMin()).add(Vec3.atCenterOf(room.sealMax())).scale(0.5);
                Vec3 outward = seal.subtract(room.arenaCenter()).multiply(1, 0, 1).normalize();
                at = def.world(new Vec3(seal.x, room.sealMin().getY(), seal.z).add(outward.scale(4.0)));
                yaw = (float) Math.toDegrees(Math.atan2(outward.x, -outward.z));
            }
            case "center" -> at = def.world(new Vec3(def.sizeX() / 2.0, def.entrance().pos().y + 1, def.sizeZ() / 2.0));
            case "top" -> {
                at = def.world(new Vec3(def.sizeX() / 2.0, def.sizeY() + 90, def.sizeZ() / 2.0));
                pitch = 90.0F;
            }
            default -> {
                jp.amemaru.lostconnection.tower.FloorFeatures features = def.features();
                if (spot.startsWith("woods_") && features.lostWoods(spot.substring("woods_".length())) != null) {
                    FloorDef.Spot entry = features.lostWoods(spot.substring("woods_".length())).entry();
                    at = def.world(entry.pos());
                    yaw = entry.yaw();
                    break;
                }
                if (spot.startsWith("valve_") && spot.length() > "valve_".length() + 2) {
                    // 水門のハンドルの前（ハンドルの向いている方へ2ブロック）
                    String rest = spot.substring("valve_".length());
                    jp.amemaru.lostconnection.tower.FloorFeatures.Floodgate gate = features.floodgate(rest.substring(0, rest.length() - 2));
                    int side = rest.endsWith("_2") ? 1 : 0;
                    if (gate != null) {
                        BlockPos valve = def.world(gate.valves().get(side));
                        at = new Vec3(valve.getX() + 0.5, valve.getY(), valve.getZ() + 2.5);
                        yaw = 180.0F;
                        break;
                    }
                }
                if (spot.startsWith("waypoint")) {
                    int index;
                    try {
                        index = Integer.parseInt(spot.substring("waypoint".length())) - 1;
                    } catch (NumberFormatException e) {
                        index = -1;
                    }
                    if (index < 0 || index >= features.waypoints().size()) {
                        source.sendFailure(Component.translatable("commands.amemaru.floor.no_spot", spot));
                        return 0;
                    }
                    FloorDef.Spot arrive = features.waypoints().get(index).arrive();
                    at = def.world(arrive.pos());
                    yaw = arrive.yaw();
                    break;
                }
                if (spot.startsWith("pillar")) {
                    int index;
                    try {
                        index = Integer.parseInt(spot.substring("pillar".length())) - 1;
                    } catch (NumberFormatException e) {
                        index = -1;
                    }
                    if (index < 0 || index >= def.pillars().size()) {
                        source.sendFailure(Component.translatable("commands.amemaru.floor.no_spot", spot));
                        return 0;
                    }
                    BlockPos p = def.world(def.pillars().get(index).pos());
                    at = new Vec3(p.getX() + 0.5, p.getY(), p.getZ() + 3.5);
                    yaw = 180.0F;
                } else {
                    at = def.world(def.entrance().pos());
                }
            }
        }
        for (ServerPlayer player : players) {
            player.teleportTo(tower, at.x, at.y, at.z, yaw, pitch);
        }
        return players.size();
    }

    // ---------------------------------------------------------------- boss・blessing・announce・schedule

    static LiteralArgumentBuilder<CommandSourceStack> bossCommand() {
        return Commands.literal("boss")
                .then(Commands.literal("respawn")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .executes(ctx -> {
                                    int floor = IntegerArgumentType.getInteger(ctx, "floor");
                                    FloorRuntime runtime = TowerService.runtime(floor);
                                    ServerLevel tower = FloorDefs.towerLevel(ctx.getSource().getServer());
                                    if (runtime == null || runtime.bossRoom() == null || tower == null) {
                                        ctx.getSource().sendFailure(Component.translatable("commands.amemaru.floor.no_boss", floor));
                                        return 0;
                                    }
                                    runtime.bossRoom().forceRespawn(tower);
                                    AdminCommands.log(ctx.getSource(), "boss respawn " + floor);
                                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.boss.respawn", floor), true);
                                    return 1;
                                })))
                // 11月22日：戦いの間に、ボスに技を出させる（技の確かめ用）
                .then(Commands.literal("skill")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.word())
                                        .suggests((ctx, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                                bossSkillNames(IntegerArgumentType.getInteger(ctx, "floor")), builder))
                                        .executes(ctx -> bossSkill(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "name"))))))
                // 11月25日：戦っているボスのHPを、最大HPの何%にするか（段階が変わる演出・追いこんだときの曲の確かめ用）
                .then(Commands.literal("hp")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.argument("percent", IntegerArgumentType.integer(1, 100))
                                        .executes(ctx -> bossHp(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                IntegerArgumentType.getInteger(ctx, "percent"))))))
                // 11月24日：みんなで受ける一撃を、印と演出だけにする（safe）・もとに戻す（normal）。ひとりでの確かめ・CIの写真に
                .then(Commands.literal("share")
                        .then(Commands.literal("safe").executes(ctx -> bossShare(ctx.getSource(), true)))
                        .then(Commands.literal("normal").executes(ctx -> bossShare(ctx.getSource(), false))))
                // 11月28日：参加者全員を狙う技を、ボスが自分で出す（auto）・管理者のコマンドで出させるときだけ（manual）。CIの写真に
                .then(Commands.literal("party")
                        .then(Commands.literal("auto").executes(ctx -> bossParty(ctx.getSource(), true)))
                        .then(Commands.literal("manual").executes(ctx -> bossParty(ctx.getSource(), false))))
                // 12月9日：ボス戦のかんたんモード（確かめ用。ひとりでボスを倒して、倒したあとを確かめる。保存しない）
                .then(Commands.literal("easy")
                        .executes(ctx -> bossEasy(ctx.getSource(), null))
                        .then(Commands.literal("on").executes(ctx -> bossEasy(ctx.getSource(), true)))
                        .then(Commands.literal("off").executes(ctx -> bossEasy(ctx.getSource(), false))));
    }

    private static int bossEasy(CommandSourceStack source, @javax.annotation.Nullable Boolean value) {
        if (value != null) {
            jp.amemaru.lostconnection.tower.BossEasy.set(value);
            AdminCommands.log(source, "boss easy " + (value ? "on" : "off"));
        }
        boolean on = jp.amemaru.lostconnection.tower.BossEasy.on();
        source.sendSuccess(() -> Component.translatable(on ? "commands.amemaru.boss.easy_on" : "commands.amemaru.boss.easy_off"), value != null);
        return on ? 1 : 0;
    }

    private static int bossParty(CommandSourceStack source, boolean auto) {
        jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.partyAuto = auto;
        AdminCommands.log(source, "boss party " + (auto ? "auto" : "manual"));
        source.sendSuccess(() -> Component.translatable(auto ? "commands.amemaru.boss.party_auto" : "commands.amemaru.boss.party_manual"), true);
        return 1;
    }

    private static int bossHp(CommandSourceStack source, int floor, int percent) {
        jp.amemaru.lostconnection.enemy.boss.AmemaruBoss boss = currentBoss(floor);
        if (boss == null) {
            source.sendFailure(Component.translatable("commands.amemaru.boss.none", floor));
            return 0;
        }
        if (boss instanceof jp.amemaru.lostconnection.enemy.boss.GateCore core) {
            // 12月7日（19階）：守護領域の四門は、4つの門の番人のHPをそろえて変える（核のHPは、番人の平均）
            core.setKeepersHp(percent / 100.0);
        } else {
            boss.setEnemyHp(boss.getEnemyMaxHp() * percent / 100.0);
        }
        AdminCommands.log(source, "boss hp " + floor + " " + percent);
        source.sendSuccess(() -> Component.translatable("commands.amemaru.boss.hp", floor, percent), true);
        return 1;
    }

    private static int bossShare(CommandSourceStack source, boolean safe) {
        jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.shareSafe = safe;
        AdminCommands.log(source, "boss share " + (safe ? "safe" : "normal"));
        source.sendSuccess(() -> Component.translatable(safe ? "commands.amemaru.boss.share_safe" : "commands.amemaru.boss.share_normal"), true);
        return 1;
    }

    @javax.annotation.Nullable
    private static jp.amemaru.lostconnection.enemy.boss.AmemaruBoss currentBoss(int floor) {
        FloorRuntime runtime = TowerService.runtime(floor);
        return runtime == null || runtime.bossRoom() == null ? null : runtime.bossRoom().boss();
    }

    private static java.util.List<String> bossSkillNames(int floor) {
        jp.amemaru.lostconnection.enemy.boss.AmemaruBoss boss = currentBoss(floor);
        java.util.List<String> names = new java.util.ArrayList<>(boss != null ? boss.skillNames()
                : jp.amemaru.lostconnection.enemy.boss.Veldhorn.SKILLS);
        // 11月25日：みんなで受ける一撃は、レイドのボスだけ
        if (boss != null && boss.def() != null && boss.def().raid()) {
            names.add("share");
        }
        // 11月28日：参加者全員を狙う技（一斉の印・大技）
        if (boss != null) {
            names.addAll(boss.partyAttackNames());
        }
        return names;
    }

    private static int bossSkill(CommandSourceStack source, int floor, String name) {
        jp.amemaru.lostconnection.enemy.boss.AmemaruBoss boss = currentBoss(floor);
        if (boss == null) {
            source.sendFailure(Component.translatable("commands.amemaru.boss.none", floor));
            return 0;
        }
        // 11月24日：みんなで受ける一撃（敵の定義の技 share）。11月25日からは、レイドのボスだけ（ほかのボスでは出せない）
        // 11月28日：参加者全員を狙う技（volley・nova・nova_out・nova_in・nova_safe）
        boolean party = boss.partyAttackNames().contains(name);
        if (party ? !boss.forcePartyAttack(name) : "share".equals(name) ? !boss.forceShare() : !boss.forceSkill(name)) {
            source.sendFailure(Component.translatable("commands.amemaru.boss.skill_failed", floor, String.join("・", bossSkillNames(floor))));
            return 0;
        }
        AdminCommands.log(source, "boss skill " + floor + " " + name);
        source.sendSuccess(() -> Component.translatable("commands.amemaru.boss.skill", floor, name), true);
        return 1;
    }

    static LiteralArgumentBuilder<CommandSourceStack> blessingCommand() {
        return Commands.literal("blessing")
                .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                        .executes(ctx -> showBlessing(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"))))
                .then(Commands.literal("up")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .executes(ctx -> setBlessing(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                        ProgressionData.get(ctx.getSource().getServer()).blessing(IntegerArgumentType.getInteger(ctx, "floor")) + 1))))
                .then(Commands.literal("set")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.argument("steps", IntegerArgumentType.integer(0, ProgressionData.MAX_BLESSING))
                                        .executes(ctx -> setBlessing(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                IntegerArgumentType.getInteger(ctx, "steps"))))));
    }

    private static int showBlessing(CommandSourceStack source, int floor) {
        int steps = ProgressionData.get(source.getServer()).blessing(floor);
        source.sendSuccess(() -> Component.translatable("commands.amemaru.blessing.info", floor, steps, steps * 5), false);
        return steps;
    }

    private static int setBlessing(CommandSourceStack source, int floor, int steps) {
        ProgressionData data = ProgressionData.get(source.getServer());
        data.setBlessing(floor, steps);
        int now = data.blessing(floor);
        AdminCommands.log(source, "blessing " + floor + " = " + now);
        FloorDef def = FloorDefs.byNumber(floor);
        ProgressionService.broadcast(source.getServer(), Component.translatable("message.amemaru.blessing.changed",
                def != null ? Component.literal(def.title()) : Component.translatable("message.amemaru.floor.number", floor), now * 5),
                jp.amemaru.lostconnection.network.s2c.AnnouncementS2C.Kind.EVENT);
        source.sendSuccess(() -> Component.translatable("commands.amemaru.blessing.info", floor, now, now * 5), true);
        return now;
    }

    static LiteralArgumentBuilder<CommandSourceStack> announceCommand() {
        return Commands.literal("announce")
                .then(Commands.argument("minutes", DoubleArgumentType.doubleArg(0.1, 1440.0))
                        .then(Commands.argument("text", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    ProgressionData.Scheduled s = ProgressionService.schedule(ctx.getSource().getServer(),
                                            ProgressionData.ScheduleKind.ANNOUNCE, 0, StringArgumentType.getString(ctx, "text"),
                                            DoubleArgumentType.getDouble(ctx, "minutes"));
                                    AdminCommands.log(ctx.getSource(), "announce #" + s.id() + " " + s.text());
                                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.schedule.added", s.id()), true);
                                    return s.id();
                                })));
    }

    static LiteralArgumentBuilder<CommandSourceStack> scheduleCommand() {
        return Commands.literal("schedule")
                .then(Commands.literal("list").executes(ctx -> {
                    ProgressionData data = ProgressionData.get(ctx.getSource().getServer());
                    long now = System.currentTimeMillis();
                    if (data.scheduled().isEmpty()) {
                        ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.schedule.none"), false);
                    }
                    for (ProgressionData.Scheduled s : data.scheduled()) {
                        long seconds = Math.max(0, (s.atMillis() - now) / 1000);
                        ctx.getSource().sendSuccess(() -> Component.literal("#" + s.id() + "　")
                                .append(ProgressionService.describe(s)).append("　あと " + seconds / 60 + "分" + seconds % 60 + "秒"), false);
                    }
                    return data.scheduled().size();
                }))
                .then(Commands.literal("cancel")
                        .then(Commands.argument("id", IntegerArgumentType.integer(1))
                                .executes(ctx -> {
                                    int id = IntegerArgumentType.getInteger(ctx, "id");
                                    boolean removed = ProgressionData.get(ctx.getSource().getServer()).cancel(id);
                                    if (removed) {
                                        ProgressionService.broadcastWorldState(ctx.getSource().getServer());
                                        jp.amemaru.lostconnection.tower.TowerHall.update(ctx.getSource().getServer());
                                    }
                                    AdminCommands.log(ctx.getSource(), "schedule cancel " + id);
                                    ctx.getSource().sendSuccess(() -> Component.translatable(removed ? "commands.amemaru.schedule.cancelled"
                                            : "commands.amemaru.schedule.unknown", id), true);
                                    return removed ? 1 : 0;
                                })));
    }

    // ---------------------------------------------------------------- story

    static LiteralArgumentBuilder<CommandSourceStack> storyCommand() {
        return Commands.literal("story")
                .then(Commands.literal("list").executes(ctx -> {
                    StoryState state = StoryState.get(ctx.getSource().getServer());
                    for (StoryEventDef def : StoryEventManager.all()) {
                        ctx.getSource().sendSuccess(() -> Component.literal(def.id() + "　" + def.title() + "（" + def.triggerType()
                                + (state.happened(def.id()) ? "・起きた" : "") + "）"), false);
                    }
                    return StoryEventManager.all().size();
                }))
                .then(Commands.literal("trigger")
                        .then(Commands.argument("event", ResourceLocationArgument.id()).suggests(EVENTS)
                                .executes(ctx -> trigger(ctx.getSource(), ResourceLocationArgument.getId(ctx, "event"),
                                        List.of(ctx.getSource().getPlayerOrException()), false))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> trigger(ctx.getSource(), ResourceLocationArgument.getId(ctx, "event"),
                                                EntityArgument.getPlayers(ctx, "targets"), false)))))
                .then(Commands.literal("replay")
                        .then(Commands.argument("event", ResourceLocationArgument.id()).suggests(EVENTS)
                                .executes(ctx -> trigger(ctx.getSource(), ResourceLocationArgument.getId(ctx, "event"),
                                        List.of(ctx.getSource().getPlayerOrException()), true))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> trigger(ctx.getSource(), ResourceLocationArgument.getId(ctx, "event"),
                                                EntityArgument.getPlayers(ctx, "targets"), true)))))
                .then(Commands.literal("opening")
                        .then(Commands.literal("start").then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> opening(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), "start"))))
                        .then(Commands.literal("skip").then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> opening(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), "skip"))))
                        .then(Commands.literal("reset").then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> opening(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), "reset"))))
                        .then(Commands.literal("status").then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> opening(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), "status")))))
                .then(Commands.literal("wake")
                        .then(Commands.literal("set").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            StoryState.get(ctx.getSource().getServer()).setWake(player.position(), player.getYRot());
                            AdminCommands.log(ctx.getSource(), "story wake set " + player.blockPosition().toShortString());
                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.story.wake_set"), true);
                            return 1;
                        }))
                        .then(Commands.literal("clear").executes(ctx -> {
                            StoryState.get(ctx.getSource().getServer()).setWake(null, 0.0F);
                            AdminCommands.log(ctx.getSource(), "story wake clear");
                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.story.wake_cleared"), true);
                            return 1;
                        }))
                        .then(Commands.literal("tp").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            OpeningService.WakeSpot spot = OpeningService.wakeSpot(player);
                            player.teleportTo(spot.level(), spot.pos().x, spot.pos().y, spot.pos().z, spot.yaw(), 0.0F);
                            return 1;
                        })))
                .then(Commands.literal("firstkill")
                        .then(Commands.literal("clear")
                                .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                        .executes(ctx -> {
                                            int floor = IntegerArgumentType.getInteger(ctx, "floor");
                                            boolean removed = ProgressionData.get(ctx.getSource().getServer()).clearFirstKill(floor);
                                            for (StoryEventDef def : StoryEventManager.all()) {
                                                if ("floor_first_kill".equals(def.triggerType()) && def.triggerFloor() == floor) {
                                                    StoryState.get(ctx.getSource().getServer()).forget(def.id());
                                                }
                                            }
                                            AdminCommands.log(ctx.getSource(), "story firstkill clear " + floor);
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.story.firstkill_cleared",
                                                    floor), true);
                                            return removed ? 1 : 0;
                                        }))));
    }

    private static int trigger(CommandSourceStack source, ResourceLocation id, Collection<ServerPlayer> players, boolean replay) {
        if (StoryEventManager.get(id) == null) {
            source.sendFailure(Component.translatable("commands.amemaru.story.unknown", id.toString()));
            return 0;
        }
        int count = StoryEventManager.adminTrigger(id, players, replay);
        AdminCommands.log(source, "story " + (replay ? "replay " : "trigger ") + id + " x" + count);
        source.sendSuccess(() -> Component.translatable("commands.amemaru.story.played", id.toString(), count), true);
        return count;
    }

    private static int opening(CommandSourceStack source, Collection<ServerPlayer> players, String action) {
        for (ServerPlayer player : players) {
            switch (action) {
                case "start" -> {
                    OpeningService.reset(player);
                    OpeningService.begin(player);
                }
                case "skip" -> OpeningService.skip(player);
                case "reset" -> OpeningService.reset(player);
                default -> {
                    PlayerData data = PlayerDataCapability.get(player).orElse(null);
                    int stage = data == null ? -1 : data.getStory().opening();
                    Component stageText = Component.translatable("commands.amemaru.story.opening.stage." + Math.max(0, Math.min(2, stage)));
                    Component pendingText = OpeningService.isPending(player)
                            ? Component.translatable("commands.amemaru.story.opening.pending") : Component.empty();
                    source.sendSuccess(() -> Component.translatable("commands.amemaru.story.opening_status", player.getDisplayName(), stageText,
                            pendingText), false);
                }
            }
        }
        if (!"status".equals(action)) {
            AdminCommands.log(source, "story opening " + action + " x" + players.size());
            source.sendSuccess(() -> Component.translatable("commands.amemaru.story.opening." + action, players.size()), true);
        }
        return players.size();
    }

    // ---------------------------------------------------------------- flag

    static LiteralArgumentBuilder<CommandSourceStack> flagCommand() {
        return Commands.literal("flag")
                .then(Commands.literal("add")
                        .then(Commands.argument("flag", ResourceLocationArgument.id())
                                .executes(ctx -> flag(ctx.getSource(), ResourceLocationArgument.getId(ctx, "flag"), null, true))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> flag(ctx.getSource(), ResourceLocationArgument.getId(ctx, "flag"),
                                                EntityArgument.getPlayers(ctx, "targets"), true)))))
                .then(Commands.literal("remove")
                        .then(Commands.argument("flag", ResourceLocationArgument.id())
                                .executes(ctx -> flag(ctx.getSource(), ResourceLocationArgument.getId(ctx, "flag"), null, false))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> flag(ctx.getSource(), ResourceLocationArgument.getId(ctx, "flag"),
                                                EntityArgument.getPlayers(ctx, "targets"), false)))))
                .then(Commands.literal("list")
                        .executes(ctx -> {
                            StoryState state = StoryState.get(ctx.getSource().getServer());
                            MutableComponent text = Component.translatable("commands.amemaru.flag.server");
                            for (ResourceLocation id : state.flags()) {
                                text.append(" " + id);
                            }
                            ctx.getSource().sendSuccess(() -> text, false);
                            return state.flags().size();
                        })
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> {
                                    for (ServerPlayer player : EntityArgument.getPlayers(ctx, "targets")) {
                                        PlayerData data = PlayerDataCapability.get(player).orElse(null);
                                        if (data == null) {
                                            continue;
                                        }
                                        MutableComponent text = Component.translatable("commands.amemaru.flag.player", player.getDisplayName());
                                        for (ResourceLocation id : data.getStory().flags()) {
                                            text.append(" " + id);
                                        }
                                        ctx.getSource().sendSuccess(() -> text, false);
                                    }
                                    return 1;
                                })));
    }

    private static int flag(CommandSourceStack source, ResourceLocation flag, Collection<ServerPlayer> players, boolean add) {
        if (players == null) {
            StoryState state = StoryState.get(source.getServer());
            boolean changed = add ? state.add(flag) : state.remove(flag);
            AdminCommands.log(source, "flag " + (add ? "add " : "remove ") + flag + " (server)");
            source.sendSuccess(() -> Component.translatable(changed ? "commands.amemaru.flag.changed" : "commands.amemaru.flag.same",
                    flag.toString()), true);
            return changed ? 1 : 0;
        }
        int count = 0;
        for (ServerPlayer player : players) {
            PlayerData data = PlayerDataCapability.get(player).orElse(null);
            if (data != null && (add ? data.getStory().add(flag) : data.getStory().remove(flag))) {
                count++;
                GuideService.refresh(player, data);
            }
        }
        int changed = count;
        AdminCommands.log(source, "flag " + (add ? "add " : "remove ") + flag + " x" + changed);
        source.sendSuccess(() -> Component.translatable("commands.amemaru.flag.players", flag.toString(), changed), true);
        return changed;
    }

    // ---------------------------------------------------------------- npc

    static LiteralArgumentBuilder<CommandSourceStack> npcCommand() {
        return Commands.literal("npc")
                .then(Commands.literal("place").executes(ctx -> {
                    ServerLevel level = ctx.getSource().getServer().overworld();
                    Optional<BlockPos> origin = CityCommands.builtOrigin(level);
                    if (origin.isEmpty()) {
                        ctx.getSource().sendFailure(Component.translatable("commands.amemaru.npc.no_city"));
                        return 0;
                    }
                    int count = NpcService.spawnAll(level, origin.get());
                    AdminCommands.log(ctx.getSource(), "npc place x" + count);
                    ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.npc.placed", count), true);
                    return count;
                }))
                .then(Commands.literal("list").executes(ctx -> {
                    for (NpcDef def : NpcDefs.all().values()) {
                        String home = def.home() == null ? "—" : def.home().place() + " " + def.home().pos();
                        ctx.getSource().sendSuccess(() -> Component.literal(def.id() + "　" + def.name() + "（" + def.title() + "）　" + home), false);
                    }
                    return NpcDefs.all().size();
                }));
    }

    // ---------------------------------------------------------------- pillars

    static LiteralArgumentBuilder<CommandSourceStack> pillarsCommand() {
        return Commands.literal("pillars")
                .then(Commands.literal("reset")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> pillars(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                EntityArgument.getPlayers(ctx, "targets"), false)))))
                .then(Commands.literal("complete")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> pillars(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                EntityArgument.getPlayers(ctx, "targets"), true)))));
    }

    /** 古代の宝箱を、開けていない形に戻す（11月22日。確かめ用）。 */
    static LiteralArgumentBuilder<CommandSourceStack> chestsCommand() {
        return Commands.literal("chests")
                .then(Commands.literal("reset")
                        .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99)).suggests(FLOORS)
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> {
                                            int floor = IntegerArgumentType.getInteger(ctx, "floor");
                                            Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
                                            for (ServerPlayer player : players) {
                                                PlayerDataCapability.get(player).ifPresent(data -> data.getStory().resetChests(floor));
                                            }
                                            AdminCommands.log(ctx.getSource(), "chests reset " + floor + " x" + players.size());
                                            ctx.getSource().sendSuccess(() -> Component.translatable("commands.amemaru.chests.reset", floor,
                                                    players.size()), true);
                                            return players.size();
                                        }))));
    }

    private static int pillars(CommandSourceStack source, int floor, Collection<ServerPlayer> players, boolean complete) {
        FloorDef def = FloorDefs.byNumber(floor);
        int count = def == null ? 0 : def.pillars().size();
        for (ServerPlayer player : players) {
            PlayerDataCapability.get(player).ifPresent(data -> {
                if (complete) {
                    for (int i = 0; i < count; i++) {
                        data.getStory().activatePillar(floor, i);
                    }
                } else {
                    data.getStory().resetPillars(floor);
                }
                GuideService.refresh(player, data);
            });
        }
        AdminCommands.log(source, "pillars " + (complete ? "complete " : "reset ") + floor + " x" + players.size());
        source.sendSuccess(() -> Component.translatable(complete ? "commands.amemaru.pillars.completed" : "commands.amemaru.pillars.reset",
                floor, players.size()), true);
        return players.size();
    }
}
