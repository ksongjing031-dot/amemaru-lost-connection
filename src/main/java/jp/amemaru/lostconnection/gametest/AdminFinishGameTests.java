package jp.amemaru.lostconnection.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.admin.AdminHelp;
import jp.amemaru.lostconnection.admin.EconomyCommands;
import jp.amemaru.lostconnection.economy.MarketData;
import jp.amemaru.lostconnection.economy.MarketPrices;
import jp.amemaru.lostconnection.economy.MarketService;
import jp.amemaru.lostconnection.tower.FloorBuild;
import jp.amemaru.lostconnection.tower.FloorDefs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 12月12日（Phase 9 その4）：管理者機能の仕上げ（Phase 0-B 10章）。
 *
 * <ul>
 *   <li>{@code /amemaru admin help}：管理者のコマンドがすべて一覧の表にあり、表のコマンドがすべてあり、説明と分類の言葉がそろっている</li>
 *   <li>{@code map build floor all}：すべての階を順に建てる順番待ちと、止める</li>
 *   <li>{@code market price}：品ごとの相場の確認と変更（10章「相場の確認と変更」）</li>
 * </ul>
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AdminFinishGameTests {
    private static final String EMPTY = "empty3x3x3";

    private AdminFinishGameTests() {
    }

    /**
     * 管理者のコマンド（{@code /amemaru admin} の下）と、一覧の表（{@link AdminHelp#CATEGORIES}）が同じ。説明と分類の言葉が
     * ja_jp.json にある。{@code help}・{@code help finale} が動き、ないコマンドでは失敗する。
     */
    @GameTest(template = EMPTY)
    public static void adminHelpCoversAll(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        CommandDispatcher<CommandSourceStack> dispatcher = server.getCommands().getDispatcher();
        CommandNode<CommandSourceStack> admin = AdminHelp.adminNode(dispatcher);
        check(admin != null, "/amemaru admin がありません");
        Set<String> registered = new HashSet<>();
        for (CommandNode<CommandSourceStack> child : admin.getChildren()) {
            registered.add(child.getName());
        }
        List<String> listed = AdminHelp.names();
        Set<String> unique = new HashSet<>(listed);
        check(unique.size() == listed.size(), "一覧の表に同じコマンドが二度あります");
        List<String> missing = new ArrayList<>();
        for (String name : registered) {
            if (!unique.contains(name)) {
                missing.add(name);
            }
        }
        check(missing.isEmpty(), "一覧の表にない管理者のコマンドがあります：" + missing);
        List<String> extra = new ArrayList<>();
        for (String name : unique) {
            if (!registered.contains(name)) {
                extra.add(name);
            }
        }
        check(extra.isEmpty(), "一覧の表に、ないコマンドがあります：" + extra);
        JsonObject lang = lang();
        for (String category : AdminHelp.CATEGORIES.keySet()) {
            check(lang.has("commands.amemaru.help.category." + category), "分類の言葉がありません：" + category);
        }
        for (String name : listed) {
            check(lang.has("commands.amemaru.help.cmd." + name), "説明の言葉がありません：" + name);
        }
        check(AdminHelp.overviewLines().size() == AdminHelp.CATEGORIES.size() + 2, "一覧の行の数が違います");
        CommandSourceStack source = server.createCommandSourceStack().withLevel(helper.getLevel()).withSuppressedOutput();
        List<Component> finale = AdminHelp.detailLines(dispatcher, source, "finale");
        check(finale != null && finale.size() >= 5, "help finale の行が足りません：" + (finale == null ? "なし" : finale.size()));
        check(AdminHelp.detailLines(dispatcher, source, "no_such_command") == null, "ないコマンドの使い方が出ました");
        check(server.getCommands().performPrefixedCommand(source, "amemaru admin help") == 1, "/amemaru admin help が動きません");
        check(server.getCommands().performPrefixedCommand(source, "amemaru admin help finale") == 1, "/amemaru admin help finale が動きません");
        check(server.getCommands().performPrefixedCommand(source, "amemaru admin help no_such_command") == 0, "ないコマンドの help が通りました");
        helper.succeed();
    }

    /**
     * {@code map build floor all}：すべての階を順番待ちに入れ、{@code stop} で空になる（CI では建てない）。動いていないときの
     * {@code stop} は失敗する。
     */
    @GameTest(template = EMPTY)
    public static void adminBuildAllQueue(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        CommandSourceStack source = server.createCommandSourceStack().withLevel(helper.getLevel()).withSuppressedOutput();
        check(FloorBuild.queued() == 0, "前の順番待ちが残っています：" + FloorBuild.queued());
        int queued = FloorBuild.buildAll(source, false);
        int stopped;
        try {
            if (FloorDefs.towerLevel(server) == null) {
                check(queued == 0, "塔がないのに順番待ちに入りました");
            } else {
                check(queued == FloorDefs.all().size(), "すべての階が順番待ちに入りません：" + queued + " / " + FloorDefs.all().size());
                check(FloorBuild.queued() == queued, "順番待ちの数が違います：" + FloorBuild.queued());
                check(FloorBuild.buildAll(source, false) == 0, "順番待ちの間に、もう一度始められました");
            }
        } finally {
            // CI で階を建てはじめないよう、かならず止める（次の秒の頭で、順番待ちから建てはじめるため）
            stopped = FloorBuild.queued() > 0 ? FloorBuild.stopAll(source) : 0;
        }
        check(stopped == queued, "止めた数が違います：" + stopped + " / " + queued);
        check(FloorBuild.queued() == 0, "止めても順番待ちが残っています：" + FloorBuild.queued());
        check(FloorBuild.stopAll(source) == 0, "動いていないのに止められました");
        helper.succeed();
    }

    /**
     * {@code market price <品> [倍率]}：基準価格・倍率・いまの相場・フリマの値段の幅（相場の50〜200%）。倍率を決めると相場が変わり、
     * 1 で戻る。ない品は失敗する。
     */
    @GameTest(template = EMPTY)
    public static void adminMarketPrice(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        CommandSourceStack source = server.createCommandSourceStack().withLevel(helper.getLevel()).withSuppressedOutput();
        ResourceLocation id = new ResourceLocation(AmemaruMod.MOD_ID, "ancient_stone");
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(id));
        long base = MarketPrices.base(stack);
        check(base > 0, "古代石に相場がありません");
        MarketData data = MarketData.get(server);
        String key = MarketService.priceKey(stack);
        double before = data.factor(key);
        try {
            check(EconomyCommands.marketPrice(source, id, null) == 1, "相場を見られません");
            check(EconomyCommands.marketPrice(source, id, 1.5) == 1, "相場を変えられません");
            check(Math.abs(data.factor(key) - 1.5) < 1.0E-9, "倍率が変わりません：" + data.factor(key));
            long reference = MarketService.reference(server, stack);
            check(reference == Math.max(1L, Math.round(base * 1.5)), "相場が倍率どおりではありません：" + reference);
            long[] range = MarketService.range(reference);
            check(range[0] <= reference && reference <= range[1], "相場が値段の幅に入りません");
            check(EconomyCommands.marketPrice(source, id, 1.0) == 1, "倍率を戻せません");
            check(!data.factors().containsKey(key), "倍率1でも記録が残っています");
            check(server.getCommands().performPrefixedCommand(source, "amemaru admin market price amemaru:ancient_stone") == 1,
                    "/amemaru admin market price が動きません");
            check(EconomyCommands.marketPrice(source, new ResourceLocation(AmemaruMod.MOD_ID, "no_such_item"), null) == 0, "ない品で通りました");
        } finally {
            data.setFactor(key, before);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 共通

    /** Mod の中の ja_jp.json（サーバーには言葉が読みこまれていないことがあるので、ファイルから読む）。 */
    static JsonObject lang() {
        try (InputStream in = AdminFinishGameTests.class.getResourceAsStream("/assets/" + AmemaruMod.MOD_ID + "/lang/ja_jp.json")) {
            check(in != null, "ja_jp.json がありません");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new GameTestAssertException("ja_jp.json を読めません：" + e);
        }
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
