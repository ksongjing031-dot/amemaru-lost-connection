package jp.amemaru.lostconnection.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.block.ShopCounterBlockEntity;
import jp.amemaru.lostconnection.casino.CasinoRules;
import jp.amemaru.lostconnection.casino.GamblerService;
import jp.amemaru.lostconnection.casino.parlor.ParlorHints;
import jp.amemaru.lostconnection.casino.parlor.ParlorRules;
import jp.amemaru.lostconnection.casino.parlor.ParlorService;
import jp.amemaru.lostconnection.core.data.DefinitionException;
import jp.amemaru.lostconnection.core.registry.ModBlocks;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.core.registry.ModItems;
import jp.amemaru.lostconnection.economy.MarketPrices;
import jp.amemaru.lostconnection.economy.ShopDef;
import jp.amemaru.lostconnection.economy.ShopDefs;
import jp.amemaru.lostconnection.economy.ShopService;
import jp.amemaru.lostconnection.economy.StorageMenu;
import jp.amemaru.lostconnection.economy.Wallet;
import jp.amemaru.lostconnection.npc.NpcDef;
import jp.amemaru.lostconnection.npc.NpcDefs;
import jp.amemaru.lostconnection.npc.NpcEntity;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.story.DialogueDef;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.DialogueManager;
import jp.amemaru.lostconnection.story.StoryAction;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 12月21日：設計書にいたのに街にいなかったNPC（倉庫番ハーヴィ・雑貨屋のマルタ・市場監督フィン・教会の見習いティナ・療養所の
 * マルグリット・商店街のほかの12軒の店の人・ギルドの酒場の主人）と、カジノの前の「酒に飲まれたギャンブラー」・度数の高いお酒。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TownNpcGameTests {
    private static final String EMPTY = "empty3x3x3";
    /** 商店街の13軒と店の人（店の定義の npc）。 */
    private static final Map<String, String> SHOP_KEEPERS = Map.ofEntries(Map.entry("general", "marta"), Map.entry("bakery", "hanna"),
            Map.entry("greengrocer", "tomas"), Map.entry("apothecary", "rosalie"), Map.entry("tools", "gordon"), Map.entry("lights", "luca"),
            Map.entry("cloth", "sophie"), Map.entry("butcher", "boris"), Map.entry("books", "hermann"), Map.entry("leather", "nico"),
            Map.entry("flowers", "lene"), Map.entry("hardware", "oscar"), Map.entry("tea", "yasmina"));

    private TownNpcGameTests() {
    }

    // ================================================================ 街に置いたNPC

    /**
     * 設計書（Phase 0-A 7章の施設の表・8章「補完したNPC」）の施設の担当が、決めてあった名前・肩書きで街に立ち、いつもの会話から
     * その施設を開ける。商店街の13軒の店の人は、店の定義の npc になっていて、会話から店の画面を開ける。立つ所は重ならない。
     */
    @GameTest(template = EMPTY)
    public static void designDocNpcsStandInTown(GameTestHelper helper) {
        expectNpc(helper, "harvey", "ハーヴィ", "倉庫番", "storage");
        expectNpc(helper, "marta", "マルタ", "雑貨屋の店主", "shop");
        expectNpc(helper, "fin", "フィン", "市場監督", "free_market");
        expectNpc(helper, "tina", "ティナ", "教会の見習い", "church_apprentice");
        expectNpc(helper, "marguerite", "マルグリット", "療養所の人", "sanatorium");
        expectNpc(helper, "gustav", "グスタフ", "ギルドの酒場の主人", "guild_tavern");
        expectNpc(helper, "gambler", "酒に飲まれたギャンブラー", "カジノの前の常連", "casino_front");
        check(helper, opens(helper, "harvey/default", "amemaru:open_storage", "access", "box")
                && opens(helper, "harvey/default", "amemaru:open_storage", "access", "receive"), "ハーヴィの会話から、倉庫を開けません");
        check(helper, opens(helper, "fin/default", "amemaru:open_market", null, null)
                && opens(helper, "fin/default", "amemaru:open_donation", null, null), "フィンの会話から、取引所か露店の寄付を開けません");
        check(helper, opens(helper, "tina/default", "amemaru:open_replay", null, null), "ティナの会話から、これまでの記録を開けません");
        for (Map.Entry<String, String> entry : SHOP_KEEPERS.entrySet()) {
            ShopDef shop = ShopDefs.get(AmemaruMod.id(entry.getKey()));
            NpcDef keeper = NpcDefs.get(AmemaruMod.id(entry.getValue()));
            check(helper, shop != null && keeper != null && AmemaruMod.id(entry.getValue()).equals(shop.npc())
                    && !shop.keeper().isBlank() && shop.keeper().startsWith(keeper.name()) && keeper.hasRole("shop")
                    && keeper.home() != null && "conelia".equals(keeper.home().place()), entry.getKey() + " の店の人がいません");
            check(helper, opens(helper, entry.getValue() + "/default", "amemaru:open_shop", "shop", "amemaru:" + entry.getKey()),
                    entry.getValue() + " の会話から、" + entry.getKey() + " の店を開けません");
        }
        check(helper, "マルタ・ポム".equals(ShopDefs.get(AmemaruMod.id("general")).keeper()), "雑貨屋の店主の名前が、Phase 0-A のとおりではありません");
        // 立つ所が重ならない（街に立つ全員）。街に立つ人は30〜40人（7章「NPCとして置くのは代表の30〜40人」）
        Set<String> spots = new HashSet<>();
        int standing = 0;
        for (NpcDef def : NpcDefs.all().values()) {
            if (def.home() == null || !"conelia".equals(def.home().place())) {
                continue;
            }
            standing++;
            Vec3 p = def.home().pos();
            String key = Math.floor(p.x) + "," + Math.floor(p.y) + "," + Math.floor(p.z);
            check(helper, spots.add(key), def.name() + " の立つ所が、ほかのNPCと重なっています：" + key);
        }
        check(helper, standing >= 30 && standing <= 40, "街に立つNPCが30〜40人ではありません：" + standing);
        // マルグリットは、エンディングまで娘のことを言わない（12章の情報公開の管理表）
        DialogueDef usual = DialogueDefs.get(AmemaruMod.id("marguerite/default"));
        check(helper, usual != null && usual.conditions().flagsAny().isEmpty(), "マルグリットのいつもの会話がありません");
        for (DialogueDef.Node node : usual.nodes().values()) {
            check(helper, !node.text().contains("娘") && !node.text().contains("母"), "マルグリットが、エンディングの前に娘のことを言います");
        }
        DialogueDef after = DialogueDefs.get(AmemaruMod.id("marguerite/after"));
        check(helper, after != null && after.priority() > usual.priority()
                && after.conditions().flagsAny().contains(AmemaruMod.id("ch4/epilogue")), "エンディングのあとのマルグリットの会話がありません");
        helper.succeed();
    }

    /** 店の人のいる店は、カウンターの呼び鈴の近くでも、店の人の近くでも買える。どちらからも離れると買えない。 */
    @GameTest(template = EMPTY)
    public static void shopOpensFromCounterOrKeeper(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ResourceLocation bakery = AmemaruMod.id("bakery");
        ShopDef def = ShopDefs.get(bakery);
        check(helper, def != null && AmemaruMod.id("hanna").equals(def.npc()), "パン屋の店の人がいません");
        FakePlayer p = fake(helper, "shopkeep");
        PlayerData data = data(p);
        p.getInventory().clearContent();
        Wallet.set(p, data, 1000, "gametest");
        long price = def.sells().get(0).price();
        // 店の人（ハンナ）の近く：カウンターのない所（会話から開いた画面）でも買える
        NpcEntity hanna = npc(helper, "hanna", new Vec3(0.5, 1.0, 0.5));
        BlockPos at = hanna.blockPosition();
        try {
            check(helper, ShopService.buy(p, at, bakery, 0, 1) == ShopService.Result.OK && data.getKnots() == 1000 - price,
                    "店の人の近くで買えません：" + data.getKnots());
            hanna.discard();
            check(helper, ShopService.buy(p, at, bakery, 0, 1) == ShopService.Result.TOO_FAR && data.getKnots() == 1000 - price,
                    "店の人がいないのに、会話から開いた画面で買えました");
        } finally {
            hanna.discard();
        }
        // カウンターの呼び鈴（店の人がいなくても）
        BlockPos rel = new BlockPos(2, 2, 2);
        helper.setBlock(rel, ModBlocks.SHOP_COUNTER.get().defaultBlockState());
        BlockPos pos = helper.absolutePos(rel);
        ((ShopCounterBlockEntity) level.getBlockEntity(pos)).setShop(bakery);
        check(helper, ShopService.buy(p, pos, bakery, 0, 1) == ShopService.Result.OK && data.getKnots() == 1000 - 2 * price,
                "店の人がいないと、カウンターから買えません");
        check(helper, ShopService.buy(p, pos, AmemaruMod.id("tools"), 0, 1) == ShopService.Result.NO_SHOP, "カウンターと違う店で買えました");
        Vec3 here = p.position();
        p.moveTo(here.x + 40.0, here.y, here.z, 0.0F, 0.0F);
        check(helper, ShopService.buy(p, pos, bakery, 0, 1) == ShopService.Result.TOO_FAR, "カウンターから離れても買えます");
        p.getInventory().clearContent();
        Wallet.set(p, data, 0, "gametest");
        helper.succeed();
    }

    /** 倉庫番ハーヴィの窓口：会話の処理で倉庫の画面が開き、ハーヴィから離れると閉じる。ハーヴィがいなければ開かない。 */
    @GameTest(template = EMPTY)
    public static void harveyOpensStorage(GameTestHelper helper) {
        FakePlayer p = fake(helper, "harvey");
        NpcEntity harvey = npc(helper, "harvey", new Vec3(0.5, 1.0, 0.5));
        try {
            JsonObject params = new JsonObject();
            params.addProperty("access", "box");
            new StoryAction("amemaru:open_storage", params).run(p, null);
            check(helper, !(p.containerMenu instanceof StorageMenu), "ハーヴィがいないのに、倉庫の画面が開きました");
            new StoryAction("amemaru:open_storage", params).run(p, harvey);
            check(helper, p.containerMenu instanceof StorageMenu menu && menu.stillValid(p), "ハーヴィの窓口から、倉庫の画面が開きません");
            Vec3 here = p.position();
            p.moveTo(here.x + 30.0, here.y, here.z, 0.0F, 0.0F);
            check(helper, !p.containerMenu.stillValid(p), "ハーヴィから離れても、倉庫の画面が使えます");
            p.closeContainer();
        } finally {
            harvey.discard();
        }
        // 窓口の種類の誤りは、定義を読むときに知らせる
        JsonArray bad = new JsonArray();
        JsonObject action = new JsonObject();
        action.addProperty("type", "amemaru:open_storage");
        action.addProperty("access", "vault");
        bad.add(action);
        boolean rejected = false;
        try {
            StoryAction.parseList(bad);
        } catch (DefinitionException e) {
            rejected = true;
        }
        check(helper, rejected, "倉庫の窓口の種類の誤りを、定義を読むときに知らせません");
        helper.succeed();
    }

    // ================================================================ 酒に飲まれたギャンブラー

    /**
     * 度数の高いお酒：ギルドの酒場の主人グスタフが 500 ノットで売る（12月21日の2回目のご指示「度数の高いお酒はグスタフからの購入に
     * 変更する」）。グスタフとの会話から店が開く。茶と香辛料ほか、ほかの店では売らない。相場の基準価格は売値の80%。
     */
    @GameTest(template = EMPTY)
    public static void strongLiquorSoldByGustav(GameTestHelper helper) {
        ShopDef tavern = ShopDefs.get(AmemaruMod.id("guild_tavern"));
        check(helper, tavern != null && "ギルドの酒場".equals(tavern.name()) && "グスタフ".equals(tavern.keeper())
                && AmemaruMod.id("gustav").equals(tavern.npc()) && tavern.buys().isEmpty(), "ギルドの酒場の店がありません");
        ShopDef.Entry liquor = tavern.sells().stream().filter(e -> e.item().equals(AmemaruMod.id("strong_liquor"))).findFirst().orElse(null);
        check(helper, liquor != null && liquor.price() == 500, "グスタフが、度数の高いお酒を500ノットで売っていません");
        check(helper, opens(helper, "gustav/default", "amemaru:open_shop", "shop", "amemaru:guild_tavern"),
                "グスタフの会話から、ギルドの酒場の店を開けません");
        check(helper, MarketPrices.base(new ItemStack(ModItems.STRONG_LIQUOR.get())) == 400, "度数の高いお酒の基準価格が、売値の80%ではありません");
        for (ShopDef def : ShopDefs.all().values()) {
            if (def != tavern) {
                check(helper, def.sells().stream().noneMatch(e -> e.item().equals(AmemaruMod.id("strong_liquor"))),
                        "グスタフのほかの店で、度数の高いお酒を売っています：" + def.id());
            }
        }
        helper.succeed();
    }

    /**
     * 度数の高いお酒を1本渡すごとに、その日の当たり台のヒントが1つ進む（①島 ②島の番号のどちらの半分か ③台番号のおしまいの数字）。
     * 3つで1台に決まる。1人1日3本まで。2本目からは、1本目に選んだ台のこと（あとで設定が変わっても）。お酒がなければ受け取らない。
     */
    @GameTest(template = EMPTY)
    public static void gamblerHintsLeadToTheBestMachine(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ParlorRules rules = CasinoRules.current().parlor();
        List<Integer> towers = numbers(rules, "b1");
        List<Integer> forests = numbers(rules, "b2");
        check(helper, towers.size() >= 8 && !forests.isEmpty(), "地下の島「輝きの塔」「結び目の森」の台がありません");
        int target = towers.get(7);
        int other = forests.get(0);
        FakePlayer p = fake(helper, "gambler");
        ProgressionData progression = ProgressionData.get(server);
        int originalDay = progression.day();
        GamblerService.forgetForTest(server, p.getUUID());
        try {
            progression.setDay(Math.max(originalDay, CasinoRules.current().openDay()));
            // その日いちばん出る台を、管理者の釘でつくる（1,000円で40回転。ボーダーの倍）
            check(helper, ParlorService.setSetting(server, target, 0, 40.0), "台の釘を決められません");
            ParlorHints.Pick best = ParlorHints.best(server);
            check(helper, best != null && best.no() == target && best.payout() > ParlorHints.HOT && "b1".equals(best.island()),
                    "いちばん出る台が、当たり台に選ばれません：" + (best == null ? "なし" : best.no()));
            check(helper, !GamblerService.closed(server), "カジノが開いているのに、ギャンブラーが話しません");

            p.getInventory().clearContent();
            check(helper, !flag(p, "has_liquor") && !GamblerService.drink(p, null) && GamblerService.heardToday(p) == 0,
                    "お酒を持っていないのに、ヒントをもらえました");
            p.getInventory().add(new ItemStack(ModItems.STRONG_LIQUOR.get(), 4));
            check(helper, flag(p, "has_liquor") && !flag(p, "heard"), "お酒を持っている様子がわかりません");
            check(helper, GamblerService.drink(p, null) && GamblerService.heardToday(p) == 1 && GamblerService.liquorCount(p.getInventory()) == 3,
                    "1本目のお酒を受け取りません");
            String first = DialogueManager.fill(p, "{gambler_hint}");
            check(helper, first.contains(best.islandName()) && first.equals(GamblerService.hint(best, 1)), "1本目のヒントが島の名前ではありません：" + first);
            check(helper, DialogueManager.fill(p, "{gambler_more}").equals(net.minecraft.network.chat.Component.translatable("gambler.amemaru.more")
                    .getString()), "続きがあることを言いません");
            // あとで別の台がもっと出るようになっても、話は1本目の台のまま
            check(helper, ParlorService.setSetting(server, other, 0, 60.0), "もう1つの台の釘を決められません");
            check(helper, GamblerService.drink(p, null) && GamblerService.machineForTest(server, p.getUUID()) == target, "2本目で台が変わりました");
            String second = DialogueManager.fill(p, "{gambler_hint}");
            int index = towers.indexOf(target);
            boolean low = index < (towers.size() + 1) / 2;
            check(helper, second.equals(GamblerService.hint(ParlorHints.of(server, target), 2)) && second.contains(low ? "若い" : "大きい"),
                    "2本目のヒントが、島の番号の半分ではありません：" + second);
            check(helper, GamblerService.drink(p, null) && GamblerService.heardToday(p) == 3 && flag(p, "told_all"), "3本目を受け取りません");
            String third = DialogueManager.fill(p, "{gambler_hint}");
            check(helper, third.contains("「" + (target % 10) + "」"), "3本目のヒントが、台番号のおしまいの数字ではありません：" + third);
            // ②と③で1台に決まる
            List<Integer> matches = new ArrayList<>();
            for (int i = 0; i < towers.size(); i++) {
                boolean half = i < (towers.size() + 1) / 2;
                if (half == low && towers.get(i) % 10 == target % 10) {
                    matches.add(towers.get(i));
                }
            }
            check(helper, matches.size() == 1 && matches.get(0) == target, "3つのヒントで1台に決まりません：" + matches);
            String recap = DialogueManager.fill(p, "{gambler_recap}");
            check(helper, recap.contains(best.islandName()) && recap.contains("「" + (target % 10) + "」"), "今日のヒントのまとめが違います：" + recap);
            check(helper, DialogueManager.fill(p, "{gambler_more}").equals(net.minecraft.network.chat.Component.translatable("gambler.amemaru.last")
                    .getString()), "聞き終えたことを言いません");
            // 4本目は受け取らない（お酒は減らない）
            check(helper, !GamblerService.drink(p, null) && GamblerService.liquorCount(p.getInventory()) == 1, "1日に4本目を受け取りました");
            DialogueDef chosen = DialogueDefs.choose(p, GamblerService.NPC);
            check(helper, chosen != null && chosen.id().equals(AmemaruMod.id("gambler/told_all")), "聞き終えたあとの会話になりません");
            // カジノの開く前は、お酒を受け取らない
            progression.setDay(Math.max(0, CasinoRules.current().openDay() - 1));
            GamblerService.forgetForTest(server, p.getUUID());
            check(helper, GamblerService.closed(server) && !GamblerService.drink(p, null) && GamblerService.liquorCount(p.getInventory()) == 1,
                    "カジノの開く前に、お酒を受け取りました");
            DialogueDef closed = DialogueDefs.choose(p, GamblerService.NPC);
            check(helper, closed != null && closed.id().equals(AmemaruMod.id("gambler/closed")), "カジノの開く前の会話になりません");
        } finally {
            progression.setDay(originalDay);
            ParlorService.unforceForTest(server, target);
            ParlorService.unforceForTest(server, other);
            GamblerService.forgetForTest(server, p.getUUID());
            p.getInventory().clearContent();
        }
        helper.succeed();
    }

    /** ギャンブラーのヒントの言葉は、どの島の名前でも吹き出し（60字）に収まる。 */
    @GameTest(template = EMPTY)
    public static void gamblerLinesFitTheBubble(GameTestHelper helper) {
        ParlorRules rules = CasinoRules.current().parlor();
        check(helper, !rules.islands().isEmpty(), "地下遊技場の島がありません");
        for (ParlorRules.Island island : rules.islands()) {
            for (boolean low : new boolean[]{true, false}) {
                for (double payout : new double[]{90.0, 102.0, 120.0}) {
                    ParlorHints.Pick pick = new ParlorHints.Pick(10, island.id(), island.name(), island.newFloor(), payout, low, 0);
                    for (int step = 1; step <= GamblerService.MAX_HINTS; step++) {
                        String hint = GamblerService.hint(pick, step);
                        String recap = GamblerService.recap(pick, step);
                        check(helper, DialogueDef.length(hint) <= 60 && DialogueDef.length(recap) <= 60 && !hint.contains("gambler.amemaru"),
                                "ヒントの言葉が長すぎるか、言葉がありません：" + hint + " / " + recap);
                    }
                }
            }
        }
        helper.succeed();
    }

    // ================================================================ 共通

    private static void expectNpc(GameTestHelper helper, String id, String name, String title, String role) {
        NpcDef def = NpcDefs.get(AmemaruMod.id(id));
        check(helper, def != null && name.equals(def.name()) && title.equals(def.title()) && def.hasRole(role) && def.home() != null
                && "conelia".equals(def.home().place()) && def.appears() == null, id + " が、街の決めてあった所に立っていません");
        check(helper, DialogueDefs.get(AmemaruMod.id(id + "/default")) != null, id + " のいつもの会話がありません");
    }

    /** その会話の選択肢に、その処理（key が value のもの）があるか。 */
    private static boolean opens(GameTestHelper helper, String dialogue, String type, String key, String value) {
        DialogueDef def = DialogueDefs.get(AmemaruMod.id(dialogue));
        if (def == null) {
            throw new GameTestAssertException("会話がありません：" + dialogue);
        }
        for (DialogueDef.Node node : def.nodes().values()) {
            for (DialogueDef.Choice choice : node.choices()) {
                for (StoryAction action : choice.actions()) {
                    if (type.equals(action.type()) && (key == null
                            || (action.params().has(key) && value.equals(action.params().get(key).getAsString())))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean flag(ServerPlayer player, String what) {
        Boolean value = GamblerService.flag(player.server, player, AmemaruMod.id("gambler/" + what));
        return value != null && value;
    }

    private static List<Integer> numbers(ParlorRules rules, String island) {
        List<Integer> out = new ArrayList<>();
        for (ParlorRules.Machine m : rules.machinesOf(island)) {
            out.add(m.no());
        }
        out.sort(Integer::compare);
        return out;
    }

    private static NpcEntity npc(GameTestHelper helper, String id, Vec3 rel) {
        ServerLevel level = helper.getLevel();
        NpcEntity npc = ModEntities.NPC.get().create(level);
        if (npc == null) {
            throw new GameTestAssertException("NPCを作れません");
        }
        npc.setNpcId(AmemaruMod.id(id));
        Vec3 at = helper.absoluteVec(rel);
        npc.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        level.addFreshEntity(npc);
        return npc;
    }

    private static PlayerData data(ServerPlayer player) {
        return PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        helper.assertTrue(condition, message);
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "am21_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-1221:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }
}
