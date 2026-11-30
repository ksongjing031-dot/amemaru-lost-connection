package jp.amemaru.lostconnection.admin;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.RouteService;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nullable;

/**
 * 管理者：道中の仕組み（11月30日。{@link RouteService}）。
 *
 * <ul>
 *   <li>{@code /amemaru admin route <階>}：今日のできごとの場所（出ているか）と、日替わりの湧く所が今日どれか</li>
 *   <li>{@code /amemaru admin route <階> spawn <名前>}：できごとの敵（はぐれた子・光を帯びた狼）を、今日の場所にすぐ出す</li>
 *   <li>{@code /amemaru admin route <階> summon <名前>}：できごとの敵を、自分の足もとにすぐ出す（確かめ・CIの写真）</li>
 *   <li>{@code /amemaru admin route <階> stance}：いちばん近く（32ブロック）の群れの長に、自分の方へ角の構えをさせる（確かめ・CIの写真）</li>
 * </ul>
 */
public final class RouteCommands {
    private RouteCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> routeCommand() {
        return Commands.literal("route")
                .then(Commands.argument("floor", IntegerArgumentType.integer(1, 99))
                        .executes(ctx -> status(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor")))
                        .then(Commands.literal("spawn")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .executes(ctx -> spawn(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                StringArgumentType.getString(ctx, "id"), false))))
                        .then(Commands.literal("summon")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .executes(ctx -> spawn(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                StringArgumentType.getString(ctx, "id"), true))))
                        .then(Commands.literal("start")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .executes(ctx -> startDefense(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "floor"),
                                                StringArgumentType.getString(ctx, "id")))))
                        .then(Commands.literal("stance").executes(ctx -> stance(ctx.getSource()))));
    }

    /** 11月30日（4階）：防衛のできごとを始める（祭壇の右クリックと同じ。手に持った供え物も使う）。 */
    private static int startDefense(CommandSourceStack source, int number, String id) {
        FloorDef def = floor(source, number);
        if (def == null) {
            return 0;
        }
        ServerLevel tower = FloorDefs.towerLevel(source.getServer());
        for (jp.amemaru.lostconnection.tower.FloorRoute.Defense defense : def.features().route().defenses()) {
            if (defense.id().equals(id) && tower != null) {
                net.minecraft.server.level.ServerPlayer player = source.getEntity() instanceof net.minecraft.server.level.ServerPlayer p ? p : null;
                if (!jp.amemaru.lostconnection.tower.RouteService.startDefense(tower, def, defense, player)) {
                    source.sendFailure(Component.translatable("commands.amemaru.route.start_failed", id));
                    return 0;
                }
                AdminCommands.log(source, "route " + number + " start " + id);
                source.sendSuccess(() -> Component.translatable("commands.amemaru.route.started", id), true);
                return 1;
            }
        }
        source.sendFailure(Component.translatable("commands.amemaru.route.unknown", id));
        return 0;
    }

    private static int stance(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        net.minecraft.world.phys.Vec3 at = source.getPosition();
        jp.amemaru.lostconnection.enemy.Tsunomofu best = null;
        double bestDistance = 32.0 * 32.0;
        for (jp.amemaru.lostconnection.enemy.Tsunomofu mob : level.getEntitiesOfClass(jp.amemaru.lostconnection.enemy.Tsunomofu.class,
                new net.minecraft.world.phys.AABB(at, at).inflate(32.0))) {
            double distance = mob.distanceToSqr(at);
            // 構えの途中・よろめいている群れの長は飛ばす（ほかに構えられる群れの長がいれば、そちら）
            if (mob.isAlive() && mob.def() != null && mob.def().skills().containsKey("horn_stance") && !mob.hornStancing() && !mob.staggered()
                    && distance < bestDistance) {
                best = mob;
                bestDistance = distance;
            }
        }
        if (best == null || !best.startHornStance(level, at)) {
            source.sendFailure(Component.translatable("commands.amemaru.route.stance_failed"));
            return 0;
        }
        AdminCommands.log(source, "route stance");
        source.sendSuccess(() -> Component.translatable("commands.amemaru.route.stance"), true);
        return 1;
    }

    @Nullable
    private static FloorDef floor(CommandSourceStack source, int number) {
        FloorDef def = FloorDefs.byNumber(number);
        if (def == null || !def.features().route().active()) {
            source.sendFailure(Component.translatable("commands.amemaru.route.none", number));
            return null;
        }
        return def;
    }

    private static int status(CommandSourceStack source, int number) {
        FloorDef def = floor(source, number);
        ServerLevel tower = FloorDefs.towerLevel(source.getServer());
        if (def == null || tower == null) {
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.amemaru.route.status", number).withStyle(ChatFormatting.GOLD), false);
        for (String line : RouteService.status(tower, def)) {
            source.sendSuccess(() -> Component.literal("  " + line).withStyle(ChatFormatting.GRAY), false);
        }
        return 1;
    }

    private static int spawn(CommandSourceStack source, int number, String id, boolean here) {
        FloorDef def = floor(source, number);
        ServerLevel tower = FloorDefs.towerLevel(source.getServer());
        if (def == null || tower == null) {
            return 0;
        }
        BlockPos at = here ? BlockPos.containing(source.getPosition()) : null;
        AmemaruMob mob = RouteService.spawnNow(tower, def, id, at);
        if (mob == null) {
            source.sendFailure(Component.translatable("commands.amemaru.route.spawn_failed", id));
            return 0;
        }
        AdminCommands.log(source, "route " + number + (here ? " summon " : " spawn ") + id);
        BlockPos pos = mob.blockPosition();
        source.sendSuccess(() -> Component.translatable("commands.amemaru.route.spawned", id, pos.toShortString()), true);
        return 1;
    }
}
