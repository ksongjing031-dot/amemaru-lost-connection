package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryDef;
import jp.amemaru.lostconnection.accessory.AccessoryDefs;
import jp.amemaru.lostconnection.accessory.AccessoryRoller;
import jp.amemaru.lostconnection.accessory.AccessoryRules;
import jp.amemaru.lostconnection.accessory.RefineService;
import jp.amemaru.lostconnection.core.config.ServerConfig;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.economy.KnotTransfer;
import jp.amemaru.lostconnection.economy.MarketPrices;
import jp.amemaru.lostconnection.economy.Wallet;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.guild.GuildCounters;
import jp.amemaru.lostconnection.npc.NpcDef;
import jp.amemaru.lostconnection.npc.NpcDefs;
import jp.amemaru.lostconnection.npc.NpcEntity;
import jp.amemaru.lostconnection.player.AdventureData;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.story.DialogueDef;
import jp.amemaru.lostconnection.story.DialogueDefs;
import jp.amemaru.lostconnection.story.DialogueManager;
import jp.amemaru.lostconnection.story.StoryAction;
import jp.amemaru.lostconnection.workshop.ProductionRules;
import jp.amemaru.lostconnection.workshop.WorkshopKeeperService;
import jp.amemaru.lostconnection.workshop.WorkshopMenu;
import jp.amemaru.lostconnection.workshop.WorkshopRecipe;
import jp.amemaru.lostconnection.workshop.WorkshopService;
import jp.amemaru.lostconnection.workshop.WorkshopType;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 12月20日：生産職の変更は4日目からノットがかかる・工房の店主（ドラン・ベルタ・オーレリアン）に、手間賃を払って作業を頼む。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WorkshopKeeperGameTests {
    private static final String EMPTY = "empty3x3x3";

    private WorkshopKeeperGameTests() {
    }

    // ================================================================ 生産職の変更

    /** 最初の1回はいつでも無料。3日目までは変えるのも無料。4日目からは config のノット（10,000）を払う。足りなければ変わらない。 */
    @GameTest(template = EMPTY)
    public static void productionChangeCostsKnotsFromDay4(GameTestHelper helper) {
        FakePlayer maker = fake(helper, "pc_maker");
        PlayerData data = data(maker);
        AdventureData adventure = data.getAdventure();
        adventure.setProductionJob(null);
        ProgressionData progression = ProgressionData.get(helper.getLevel().getServer());
        int originalDay = progression.day();
        int freeUntil = ServerConfig.JOB_CHANGE_FREE_UNTIL_DAY.get();
        long fee = ServerConfig.PRODUCTION_CHANGE_KNOTS.get();
        try {
            progression.setDay(freeUntil + 5);
            Wallet.set(maker, data, 0, "gametest");
            WorkshopService.ChangeRule first = WorkshopService.changeRule(maker, data);
            check(helper, first.first() && first.free(), "最初に生産職を選ぶのが、無料ではありません");
            check(helper, WorkshopService.chooseJob(maker, WorkshopType.WEAPON), "4日目より後に、最初の生産職へノットなしでなれません");

            progression.setDay(freeUntil);
            check(helper, WorkshopService.changeRule(maker, data).free(), "3日目までの変更が無料ではありません");
            check(helper, WorkshopService.chooseJob(maker, WorkshopType.ARMOR) && data.getKnots() == 0, "3日目までに、無料で変えられません");

            progression.setDay(freeUntil + 1);
            WorkshopService.ChangeRule rule = WorkshopService.changeRule(maker, data);
            check(helper, !rule.first() && fee > 0 && rule.fee() == fee, "4日目の変更の費用が " + fee + " ノットではありません：" + rule.fee());
            Wallet.set(maker, data, fee - 1, "gametest");
            check(helper, !WorkshopService.chooseJob(maker, WorkshopType.ACCESSORY), "ノットが足りないのに、生産職を変えられました");
            check(helper, AmemaruMod.id("armorsmith").equals(adventure.productionJob()) && data.getKnots() == fee - 1,
                    "変えられなかったのに、生産職かノットが変わりました");
            Wallet.set(maker, data, fee + 7, "gametest");
            int changes = adventure.productionChanges();
            check(helper, WorkshopService.chooseJob(maker, WorkshopType.ACCESSORY), "ノットがあるのに、生産職を変えられません");
            check(helper, AmemaruMod.id("jeweler").equals(adventure.productionJob()) && data.getKnots() == 7
                    && adventure.productionChanges() == changes + 1, "装飾師になっていない・ノットが払われていない・変えた回数が増えていません："
                    + adventure.productionJob() + "・" + data.getKnots());
            check(helper, !WorkshopService.chooseJob(maker, WorkshopType.ACCESSORY) && data.getKnots() == 7, "同じ生産職を選んで、ノットが減りました");
        } finally {
            progression.setDay(originalDay);
        }
        helper.succeed();
    }

    /** 12月20日の2回目：リリアの「職業を変えたい」で、4日目からの「転職の証」とノット（config の額）を言う。 */
    @GameTest(template = EMPTY)
    public static void liliaTellsTheJobChangeFee(GameTestHelper helper) {
        String fee = KnotTransfer.format(ServerConfig.JOB_CHANGE_KNOTS.get());
        check(helper, DialogueManager.fillFees("{job_change_knots}ノット").equals(fee + "ノット")
                && DialogueManager.fillFees("{production_change_knots}").equals(KnotTransfer.format(ServerConfig.PRODUCTION_CHANGE_KNOTS.get())),
                "台詞の {job_change_knots}・{production_change_knots} に、config の額が入りません");
        for (String id : List.of("lilia/welcome", "lilia/forgot", "lilia/forgot_name", "lilia/forgot_face", "lilia/forgot_more")) {
            DialogueDef talk = DialogueDefs.get(AmemaruMod.id(id));
            DialogueDef.Node ask = talk == null ? null : talk.node("j1");
            DialogueDef.Node cost = talk == null ? null : talk.node("j2");
            check(helper, ask != null && "j2".equals(ask.next()) && cost != null && cost.text().contains("転職の証")
                    && cost.text().contains("{job_change_knots}") && !DialogueManager.fillFees(cost.text()).contains("{") && cost.hasChoices(),
                    id + " で、リリアが4日目からの転職の証とノットを言いません");
        }
        helper.succeed();
    }

    // ================================================================ 店主に頼む

    /** 作る：生産職でなくても頼める。素材と手間賃（基準価格×1.5、最低500）を払う。作り手は店主（UUIDなし）、大成功なし、熟練度はたまらない。 */
    @GameTest(template = EMPTY)
    public static void keeperCraftsForKnots(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        FakePlayer buyer = fake(helper, "kp_buyer");
        PlayerData data = data(buyer);
        AdventureData adventure = data.getAdventure();
        adventure.setProductionJob(null);
        buyer.getInventory().clearContent();
        ProgressionData progression = ProgressionData.get(server);
        int originalDay = progression.day();
        try {
            progression.setDay(1);
            WorkshopRecipe sword = recipe(server, "workshop/ancient_stone_sword");
            long fee = WorkshopKeeperService.craftFee(sword);
            check(helper, MarketPrices.base(sword.result()) == 500 && fee == 750, "古代石の剣（基準価格500）の手間賃が750ノットではありません：" + fee);
            check(helper, WorkshopKeeperService.craftCap(server) == ProductionRules.current().cap(1), "店主が作れる熟練度が、第1章の上限ではありません");
            int crafted = adventure.crafted();
            int exp = adventure.masteryExp(AmemaruMod.id("weaponsmith"));
            give(buyer, "moss_iron", 5);
            give(buyer, "crystal_shard", 2);
            Wallet.set(buyer, data, fee - 1, "gametest");
            check(helper, !WorkshopKeeperService.craft(buyer, WorkshopType.WEAPON, "ドラン", sword.getId()), "手間賃が足りないのに、作ってもらえました");
            check(helper, count(buyer, "moss_iron") == 5 && data.getKnots() == fee - 1, "作ってもらえなかったのに、素材かノットが減りました");
            Wallet.set(buyer, data, fee + 3, "gametest");
            check(helper, WorkshopKeeperService.craft(buyer, WorkshopType.WEAPON, "ドラン", sword.getId()), "生産職でなくても、ドランに作ってもらえません");
            check(helper, count(buyer, "moss_iron") == 0 && count(buyer, "crystal_shard") == 0 && data.getKnots() == 3,
                    "素材（苔鉄5・結晶の欠片2）と手間賃が払われていません：" + data.getKnots());
            ItemStack made = find(buyer, "ancient_stone_sword");
            check(helper, !made.isEmpty() && GearData.isRolled(made) && "ドラン".equals(GearData.crafterName(made)) && GearData.crafterId(made) == null
                    && !GearData.isGreat(made), "作った剣が「ドラン作」（作り手のUUIDなし・大成功なし）になっていません：" + GearData.crafterName(made));
            check(helper, adventure.productionJob() == null && adventure.crafted() == crafted
                    && adventure.masteryExp(AmemaruMod.id("weaponsmith")) == exp, "頼んだ人の生産職・作った数・熟練度が変わりました");

            // 今の章の熟練度の上限（第1章は3）より上のレシピは、作ってもらえない
            WorkshopRecipe frost = recipe(server, "workshop/frost_silver_sword");
            check(helper, frost.mastery() > WorkshopKeeperService.craftCap(server), "霜銀の剣の熟練度が、第1章の上限より上ではありません");
            Wallet.set(buyer, data, 1_000_000, "gametest");
            check(helper, !WorkshopKeeperService.craft(buyer, WorkshopType.WEAPON, "ドラン", frost.getId()) && data.getKnots() == 1_000_000,
                    "第1章で、熟練度の上限より上の品を作ってもらえました");
            // ほかの工房のレシピは頼めない
            check(helper, !WorkshopKeeperService.craft(buyer, WorkshopType.ARMOR, "ベルタ", sword.getId()), "防具工房で、武器を作ってもらえました");
        } finally {
            progression.setDay(originalDay);
        }
        helper.succeed();
    }

    /**
     * 強化・修理：作業台では武器職人でないと強化できないが、店主には頼める。強化の手間賃は 基準価格×0.1×次の段（最低200）、修理は
     * 基準価格×0.5×減った割合（最低100）。修理の素材は生産職と同じ量。
     */
    @GameTest(template = EMPTY)
    public static void keeperEnhancesAndRepairs(GameTestHelper helper) {
        FakePlayer owner = fake(helper, "kp_owner");
        PlayerData data = data(owner);
        data.getAdventure().setProductionJob(null);
        owner.getInventory().clearContent();
        EquipmentDefs.Snapshot snapshot = EquipmentDefs.server();
        EquipmentDef def = snapshot.get(AmemaruMod.id("ancient_stone_sword"));
        if (def == null) {
            throw new GameTestAssertException("古代石の剣の定義がありません");
        }
        ItemStack sword = new ItemStack(item("ancient_stone_sword"));
        GearData.roll(sword, def, snapshot.rules(), RandomSource.create(5L), null, false, null);

        give(owner, "moss_iron", 1);
        check(helper, !WorkshopService.enhance(owner, WorkshopType.WEAPON, sword) && GearData.enhance(sword) == 0,
                "武器職人でないのに、作業台で強化できました");
        long enhanceFee = WorkshopKeeperService.enhanceFee(sword);
        check(helper, enhanceFee == 200, "+1の強化の手間賃が200ノット（いちばん安いとき）ではありません：" + enhanceFee);
        Wallet.set(owner, data, enhanceFee - 1, "gametest");
        check(helper, !WorkshopKeeperService.enhance(owner, WorkshopType.WEAPON, "ドラン", sword) && GearData.enhance(sword) == 0,
                "手間賃が足りないのに、強化してもらえました");
        Wallet.set(owner, data, enhanceFee, "gametest");
        check(helper, WorkshopKeeperService.enhance(owner, WorkshopType.WEAPON, "ドラン", sword) && GearData.enhance(sword) == 1,
                "ドランに+1へ強化してもらえません");
        check(helper, count(owner, "moss_iron") == 0 && data.getKnots() == 0, "強化の素材（苔鉄1）と手間賃が払われていません");
        GearData.setEnhance(sword, 9);
        check(helper, WorkshopKeeperService.enhanceFee(sword) == 500, "+10の強化の手間賃が500ノット（500×0.1×10）ではありません："
                + WorkshopKeeperService.enhanceFee(sword));
        GearData.setEnhance(sword, 1);

        GearData.setDurability(sword, def, def.durability() / 2);
        long repairFee = WorkshopKeeperService.repairFee(sword);
        check(helper, repairFee == 125, "半分の修理の手間賃が125ノット（500×0.5×0.5）ではありません：" + repairFee);
        give(owner, "moss_iron", 1);
        Wallet.set(owner, data, repairFee - 1, "gametest");
        check(helper, !WorkshopKeeperService.repair(owner, WorkshopType.WEAPON, "ドラン", sword), "手間賃が足りないのに、直してもらえました");
        Wallet.set(owner, data, repairFee, "gametest");
        check(helper, WorkshopKeeperService.repair(owner, WorkshopType.WEAPON, "ドラン", sword) && GearData.durability(sword, def) == def.durability(),
                "ドランに直してもらえません");
        check(helper, count(owner, "moss_iron") == 0 && data.getKnots() == 0, "修理の素材（生産職と同じ苔鉄1）と手間賃が払われていません");
        check(helper, WorkshopKeeperService.repairFee(sword) < 0 && !WorkshopKeeperService.repair(owner, WorkshopType.WEAPON, "ドラン", sword),
                "直すところがないのに、直してもらえました");
        check(helper, !WorkshopKeeperService.enhance(owner, WorkshopType.ARMOR, "ベルタ", sword), "防具工房で、武器を強化してもらえました");
        helper.succeed();
    }

    /** アクセサリー：店主の振り直しは、ふだんのノット×1.5（少なくとも＋200。値引きなし）で、厳選の回数に数えない。分解は手間賃300。 */
    @GameTest(template = EMPTY)
    public static void keeperRefinesAccessories(GameTestHelper helper) {
        FakePlayer owner = fake(helper, "kp_jewel");
        PlayerData data = data(owner);
        data.getAdventure().setProductionJob(null);
        owner.getInventory().clearContent();
        AccessoryRules rules = AccessoryRules.current();
        ItemStack ring = ring(rules, RandomSource.create(7L), 2);
        long normal = RefineService.quote(owner, ring, false).getCompound("values").getLong("knots");
        long keeper = RefineService.quote(owner, ring, true).getCompound("values").getLong("knots");
        check(helper, normal == 800 && keeper == 1200, "振り直しの費用が、ふだん800・店主1,200ノットではありません：" + normal + "・" + keeper);
        check(helper, RefineService.quote(owner, ring, true).getBoolean("keeper")
                && RefineService.quote(owner, ring, true).getLong("dismantleFee") == 300, "店主の見積もりに、分解の手間賃（300）がありません");

        long rerolls = data.getGuild().counter(GuildCounters.REROLLS);
        give(owner, "echo_fragment", 3);
        Wallet.set(owner, data, keeper - 1, "gametest");
        check(helper, RefineService.reroll(owner, ring, false, true) == RefineService.Outcome.NEED_KNOTS, "ノットが足りないのに、振り直してもらえました");
        Wallet.set(owner, data, keeper, "gametest");
        check(helper, RefineService.reroll(owner, ring, false, true) == RefineService.Outcome.DONE && data.getKnots() == 0
                && count(owner, "echo_fragment") == 0, "店主に振り直してもらえない、または費用が払われていません：" + data.getKnots());
        check(helper, data.getGuild().counter(GuildCounters.REROLLS) == rerolls, "店主の振り直しが、自分の厳選の回数に数えられました");

        WorkshopMenu menu = new WorkshopMenu(0, owner.getInventory(), WorkshopType.ACCESSORY, helper.absolutePos(BlockPos.ZERO), 0,
                "オーレリアン", 0L);
        menu.getSlot(0).set(ring);
        Wallet.set(owner, data, 299, "gametest");
        check(helper, RefineService.dismantle(owner, menu) == RefineService.Outcome.NEED_KNOTS && !menu.workStack().isEmpty(),
                "手間賃が足りないのに、分解してもらえました");
        Wallet.set(owner, data, 300, "gametest");
        check(helper, RefineService.dismantle(owner, menu) == RefineService.Outcome.DONE && menu.workStack().isEmpty() && data.getKnots() == 0,
                "オーレリアンに分解してもらえない、または手間賃が払われていません");
        helper.succeed();
    }

    /** 店主に頼む画面は、店主がいて近くにいるあいだだけ使える（作業台はなくてよい）。店主がいなければ開かない。 */
    @GameTest(template = EMPTY)
    public static void keeperMenuNeedsTheKeeperNearby(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = fake(helper, "kp_near");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        NpcEntity berta = ModEntities.NPC.get().create(level);
        if (berta == null) {
            throw new GameTestAssertException("NPCを作れません");
        }
        berta.setNpcId(AmemaruMod.id("berta"));
        Vec3 npcAt = helper.absoluteVec(new Vec3(0.5, 1.0, 0.5));
        berta.moveTo(npcAt.x, npcAt.y, npcAt.z, 0.0F, 0.0F);
        level.addFreshEntity(berta);
        try {
            WorkshopMenu menu = new WorkshopMenu(0, player.getInventory(), WorkshopType.ARMOR, berta.blockPosition(), berta.getId(), "ベルタ", 0L);
            check(helper, menu.keeper() && "ベルタ".equals(menu.keeperName()) && menu.stillValid(player), "ベルタの近くで、頼む画面が使えません");
            player.moveTo(at.x + 40.0, at.y, at.z, 0.0F, 0.0F);
            check(helper, !menu.stillValid(player), "ベルタから離れても、頼む画面が使えます");
            player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
            berta.discard();
            check(helper, !menu.stillValid(player), "ベルタがいないのに、頼む画面が使えます");
            check(helper, !WorkshopKeeperService.open(player, null, WorkshopType.ARMOR), "店主がいないのに、頼む画面が開きました");
            WorkshopMenu bench = new WorkshopMenu(0, player.getInventory(), WorkshopType.ARMOR, helper.absolutePos(new BlockPos(1, 1, 1)));
            check(helper, !bench.keeper() && !bench.stillValid(player), "作業台がないのに、作業台の画面が使えます");
        } finally {
            berta.discard();
        }
        helper.succeed();
    }

    /** 三人の店主：街の工房に立ち、いつもの会話から、その工房の作業を頼める（ドランは最初の会話からも）。 */
    @GameTest(template = EMPTY)
    public static void keepersStandInTheirWorkshops(GameTestHelper helper) {
        Map<String, String> keepers = Map.of("doran", "weapon", "berta", "armor", "aurelian", "accessory");
        for (Map.Entry<String, String> entry : keepers.entrySet()) {
            NpcDef def = NpcDefs.get(AmemaruMod.id(entry.getKey()));
            check(helper, def != null && def.home() != null && "conelia".equals(def.home().place()) && def.hasRole(entry.getValue() + "_workshop"),
                    entry.getKey() + " が、街の工房に立つ店主になっていません");
            DialogueDef talk = DialogueDefs.get(AmemaruMod.id(entry.getKey() + "/default"));
            check(helper, talk != null && opensWorkshop(talk, entry.getValue()), entry.getKey() + " のいつもの会話から、作業を頼めません");
        }
        DialogueDef first = DialogueDefs.get(AmemaruMod.id("doran/first"));
        DialogueDef usual = DialogueDefs.get(AmemaruMod.id("doran/default"));
        check(helper, first != null && usual != null && opensWorkshop(first, "weapon") && first.priority() > usual.priority(),
                "ドランの最初の会話が、いつもの会話より先に出ない、または作業を頼めません");
        for (String id : new String[]{"doran/twin_strike_wait", "doran/sword_need_smith"}) {
            DialogueDef story = DialogueDefs.get(AmemaruMod.id(id));
            check(helper, story != null && opensWorkshop(story, "weapon"), id + "（いつもの会話の代わりに出る間）から、作業を頼めません");
        }
        NpcDef berta = NpcDefs.get(AmemaruMod.id("berta"));
        NpcDef aurelian = NpcDefs.get(AmemaruMod.id("aurelian"));
        check(helper, berta != null && "ベルタ".equals(berta.name()) && "防具工房の親方".equals(berta.title())
                && aurelian != null && "オーレリアン".equals(aurelian.name()) && "装飾工房の主".equals(aurelian.title()),
                "ベルタ・オーレリアンの名前か肩書きが、Phase 0-A のとおりではありません");
        helper.succeed();
    }

    // ================================================================ 共通

    private static boolean opensWorkshop(DialogueDef dialogue, String workshop) {
        for (DialogueDef.Node node : dialogue.nodes().values()) {
            for (DialogueDef.Choice choice : node.choices()) {
                for (StoryAction action : choice.actions()) {
                    if ("amemaru:open_workshop".equals(action.type()) && action.params().has("workshop")
                            && workshop.equals(action.params().get("workshop").getAsString())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static WorkshopRecipe recipe(MinecraftServer server, String path) {
        Optional<? extends Recipe<?>> found = server.getRecipeManager().byKey(AmemaruMod.id(path));
        if (found.isEmpty() || !(found.get() instanceof WorkshopRecipe recipe)) {
            throw new GameTestAssertException("工房のレシピがありません：" + path);
        }
        return recipe;
    }

    private static ItemStack ring(AccessoryRules rules, RandomSource random, int subs) {
        ItemStack stack = new ItemStack(item("moss_iron_battle_ring"));
        AccessoryDef def = AccessoryDefs.get(item("moss_iron_battle_ring"));
        if (def == null) {
            throw new GameTestAssertException("アクセサリーの定義が見つかりません");
        }
        AccessoryRoller.roll(stack, def, rules, random, false, null, subs);
        return stack;
    }

    private static Item item(String path) {
        ResourceLocation id = AmemaruMod.id(path);
        Item item = ForgeRegistries.ITEMS.getValue(id);
        if (item == null || !id.equals(ForgeRegistries.ITEMS.getKey(item))) {
            throw new GameTestAssertException("アイテムが見つかりません：" + path);
        }
        return item;
    }

    private static void give(ServerPlayer player, String path, int count) {
        player.getInventory().add(new ItemStack(item(path), count));
    }

    private static int count(ServerPlayer player, String path) {
        return WorkshopService.count(player, item(path));
    }

    private static ItemStack find(ServerPlayer player, String path) {
        Item item = item(path);
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static PlayerData data(ServerPlayer player) {
        return PlayerDataCapability.get(player).orElseThrow(() -> new GameTestAssertException("プレイヤーデータが付いていません"));
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        helper.assertTrue(condition, message);
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "am20_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest-1220:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(id, profileName));
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }
}
