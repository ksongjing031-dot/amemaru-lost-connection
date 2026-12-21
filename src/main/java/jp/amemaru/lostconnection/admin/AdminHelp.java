package jp.amemaru.lostconnection.admin;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 12月12日（Phase 9 その4）：{@code /amemaru admin help}（管理者のコマンドの一覧。Phase 0-B 10章の管理者機能の仕上げ）【補完】。
 *
 * <ul>
 *   <li>{@code help}：分類（進行・決戦・催し・物語・プレイヤー・経済・塔と敵・街・管理・確認）ごとに、コマンドの名前を並べる。名前を
 *       押すと {@code help <名前>} が入り、名前に重ねると1行の説明が出る</li>
 *   <li>{@code help <名前>}：そのコマンドの説明と、使い方（引数の形）</li>
 * </ul>
 * 説明は言葉のファイルの {@code commands.amemaru.help.cmd.<名前>}。管理者のコマンドを足したら、ここの表にも足す
 * （GameTest {@code adminHelpCoversAll} が、表にないコマンドを見つける）。運営の手引きは {@code docs/admin_guide.md}。
 */
public final class AdminHelp {
    /** 使い方を出す行の数の上限。 */
    public static final int MAX_USAGE_LINES = 24;

    /** 分類と、その分類のコマンド（出す順）。 */
    public static final Map<String, List<String>> CATEGORIES = categories();

    private AdminHelp() {
    }

    private static Map<String, List<String>> categories() {
        Map<String, List<String>> map = new LinkedHashMap<>();
        map.put("progress", List.of("day", "floor", "announce", "schedule", "blessing", "map", "epilogue"));
        map.put("finale", List.of("finale"));
        map.put("events", List.of("event", "townevent", "raid", "fishing", "casino", "festival", "bell", "board", "project", "donation"));
        map.put("story", List.of("story", "flag", "npc", "quest", "record", "bond", "chronicle"));
        map.put("players", List.of("level", "job", "skill", "money", "title", "unique", "connection", "down", "church", "party", "gacha",
                "gear", "accessory", "production", "fruit", "adventure", "duel", "commission"));
        map.put("economy", List.of("economy", "market", "storage", "shop"));
        map.put("tower", List.of("boss", "enemy", "route", "solo", "pillars", "chests", "dummy"));
        map.put("town", List.of("city"));
        map.put("admin", List.of("backup", "reset", "log", "testmode", "perf", "help"));
        map.put("check", List.of("debug"));
        return map;
    }

    /** 表にあるコマンドの名前（すべて）。 */
    public static List<String> names() {
        List<String> names = new ArrayList<>();
        for (List<String> list : CATEGORIES.values()) {
            names.addAll(list);
        }
        return names;
    }

    /** そのコマンドの分類（表になければ null）。 */
    @Nullable
    public static String categoryOf(String name) {
        for (Map.Entry<String, List<String>> entry : CATEGORIES.entrySet()) {
            if (entry.getValue().contains(name)) {
                return entry.getKey();
            }
        }
        return null;
    }

    public static LiteralArgumentBuilder<CommandSourceStack> helpCommand() {
        return Commands.literal("help")
                .executes(c -> overview(c.getSource()))
                .then(Commands.argument("command", StringArgumentType.word())
                        .suggests((c, builder) -> SharedSuggestionProvider.suggest(names(), builder))
                        .executes(c -> detail(c.getSource(), StringArgumentType.getString(c, "command"))));
    }

    // ---------------------------------------------------------------- help

    private static int overview(CommandSourceStack source) {
        for (Component line : overviewLines()) {
            source.sendSuccess(() -> line, false);
        }
        return 1;
    }

    /** 分類ごとの一覧の行。 */
    public static List<Component> overviewLines() {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("commands.amemaru.help.title").withStyle(ChatFormatting.GOLD));
        for (Map.Entry<String, List<String>> entry : CATEGORIES.entrySet()) {
            MutableComponent line = Component.translatable("commands.amemaru.help.category." + entry.getKey())
                    .withStyle(ChatFormatting.YELLOW).append(Component.literal("：").withStyle(ChatFormatting.GRAY));
            boolean first = true;
            for (String name : entry.getValue()) {
                if (!first) {
                    line.append(Component.literal("・").withStyle(ChatFormatting.DARK_GRAY));
                }
                first = false;
                line.append(Component.literal(name).withStyle(style -> style.withColor(ChatFormatting.WHITE)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/amemaru admin help " + name))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, description(name)))));
            }
            lines.add(line);
        }
        lines.add(Component.translatable("commands.amemaru.help.hint").withStyle(ChatFormatting.GRAY));
        return lines;
    }

    // ---------------------------------------------------------------- help <名前>

    private static int detail(CommandSourceStack source, String name) {
        List<Component> lines = detailLines(source.getServer().getCommands().getDispatcher(), source, name);
        if (lines == null) {
            source.sendFailure(Component.translatable("commands.amemaru.help.unknown", name));
            return 0;
        }
        for (Component line : lines) {
            source.sendSuccess(() -> line, false);
        }
        return 1;
    }

    /** そのコマンドの説明と使い方の行（コマンドがなければ null）。 */
    @Nullable
    public static List<Component> detailLines(CommandDispatcher<CommandSourceStack> dispatcher, CommandSourceStack source, String name) {
        CommandNode<CommandSourceStack> admin = adminNode(dispatcher);
        CommandNode<CommandSourceStack> node = admin == null ? null : admin.getChild(name);
        if (node == null) {
            return null;
        }
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("commands.amemaru.help.detail_title", name).withStyle(ChatFormatting.GOLD));
        lines.add(description(name).copy().withStyle(ChatFormatting.WHITE));
        String prefix = "/amemaru admin " + name;
        List<String> usages = new ArrayList<>();
        if (node.getCommand() != null) {
            usages.add(prefix);
        }
        for (String usage : dispatcher.getSmartUsage(node, source).values()) {
            usages.add(prefix + " " + usage);
        }
        int shown = 0;
        for (String usage : usages) {
            if (shown >= MAX_USAGE_LINES) {
                break;
            }
            shown++;
            lines.add(Component.literal(usage).withStyle(style -> style.withColor(ChatFormatting.AQUA)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, usage.replaceAll("[<\\[].*$", "").trim() + " "))));
        }
        if (usages.size() > shown) {
            lines.add(Component.translatable("commands.amemaru.help.more", usages.size() - shown).withStyle(ChatFormatting.GRAY));
        }
        String category = categoryOf(name);
        if (category != null) {
            lines.add(Component.translatable("commands.amemaru.help.in_category",
                    Component.translatable("commands.amemaru.help.category." + category)).withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    /** {@code /amemaru admin} の節。 */
    @Nullable
    public static CommandNode<CommandSourceStack> adminNode(CommandDispatcher<CommandSourceStack> dispatcher) {
        CommandNode<CommandSourceStack> amemaru = dispatcher.getRoot().getChild("amemaru");
        return amemaru == null ? null : amemaru.getChild("admin");
    }

    /** 1行の説明。 */
    public static Component description(String name) {
        return Component.translatableWithFallback("commands.amemaru.help.cmd." + name, name);
    }
}
