package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.economy.Wallet;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.equipment.GearDismantle;
import jp.amemaru.lostconnection.equipment.GearItem;
import jp.amemaru.lostconnection.equipment.GearRules;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.workshop.ModRecipes;
import jp.amemaru.lostconnection.workshop.WorkshopKeeperService;
import jp.amemaru.lostconnection.workshop.WorkshopMenu;
import jp.amemaru.lostconnection.workshop.WorkshopRecipe;
import jp.amemaru.lostconnection.workshop.WorkshopService;
import jp.amemaru.lostconnection.workshop.WorkshopType;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 武器・防具・盾の分解（12月24日のご指示「武器と防具の分解を可能にする」。{@link GearDismantle}）。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DismantleGameTests {
    private static final String EMPTY = "empty3x3x3";

    private DismantleGameTests() {
    }

    /**
     * 工房のレシピで作れる品：レシピの素材の50%（切り捨て）。古代石の剣（苔鉄5・結晶の欠片2）なら、苔鉄2・結晶の欠片1。+6まで
     * 強化した品は、強化に使った素材（苔鉄 1＋2＋…＋6＝21・結晶の欠片 1＋2＋3＝6）の50%（苔鉄10・結晶の欠片3）も戻る。
     */
    @GameTest(template = EMPTY)
    public static void recipeGearReturnsHalf(GameTestHelper helper) {
        GearRules rules = EquipmentDefs.server().rules();
        check(helper, rules.dismantleRecipePercent() == 50 && rules.dismantleDropRepairTimes() == 2 && rules.dismantleEnhancePercent() == 50,
                "分解の決まりが、レシピの50%・修理の素材の2倍・強化の素材の50%ではありません");
        ItemStack sword = gear(helper, "ancient_stone_sword", 0);
        WorkshopRecipe recipe = GearDismantle.recipeFor(helper.getLevel().getServer().getRecipeManager(), sword);
        check(helper, recipe != null && recipe.workshop() == WorkshopType.WEAPON, "古代石の剣のレシピが見つかりません");
        Map<String, Integer> plain = counts(GearDismantle.yield(sword, def(helper, sword), rules, recipe));
        check(helper, plain.equals(Map.of("moss_iron", 2, "crystal_shard", 1)), "古代石の剣の分解で、苔鉄2・結晶の欠片1になりません：" + plain);
        ItemStack enhanced = gear(helper, "ancient_stone_sword", 6);
        Map<String, Integer> more = counts(GearDismantle.yield(enhanced, def(helper, enhanced), rules, recipe));
        check(helper, more.equals(Map.of("moss_iron", 12, "crystal_shard", 4)), "+6の古代石の剣の分解で、苔鉄12・結晶の欠片4になりません：" + more);
        check(helper, GearDismantle.check(sword, def(helper, sword), GearDismantle.yield(sword, def(helper, sword), rules, recipe))
                == GearDismantle.Check.OK, "古代石の剣を分解できません");
        helper.succeed();
    }

    /** レシピのない品（ボスのレア装備）は、修理の素材の2倍。大水門の鍵盾（修理：苔鉄3・結晶の欠片2）なら、苔鉄6・結晶の欠片4。 */
    @GameTest(template = EMPTY)
    public static void dropGearReturnsRepairMaterials(GameTestHelper helper) {
        GearRules rules = EquipmentDefs.server().rules();
        ItemStack shield = gear(helper, "floodgate_key_shield", 0);
        check(helper, GearDismantle.recipeFor(helper.getLevel().getServer().getRecipeManager(), shield) == null,
                "大水門の鍵盾に、工房のレシピがあります（レシピのない品の見本になりません）");
        Map<String, Integer> got = counts(GearDismantle.yield(shield, def(helper, shield), rules, null));
        check(helper, got.equals(Map.of("moss_iron", 6, "crystal_shard", 4)), "大水門の鍵盾の分解で、苔鉄6・結晶の欠片4になりません：" + got);
        check(helper, WorkshopType.ARMOR.accepts(shield) && !WorkshopType.WEAPON.accepts(shield), "盾が防具工房の品になっていません");
        helper.succeed();
    }

    /** 分解できない品：ユニーク装備（祈願の★5）・見た目の装備（零の残光）・何も戻らない品（ギルドの見習いの剣）。 */
    @GameTest(template = EMPTY)
    public static void someGearCannotBeDismantled(GameTestHelper helper) {
        GearRules rules = EquipmentDefs.server().rules();
        for (Object[] one : new Object[][]{{"earth_horn_greatsword", GearDismantle.Check.UNIQUE}, {"zero_afterglow", GearDismantle.Check.COSMETIC},
                {"apprentice_sword", GearDismantle.Check.NOTHING}}) {
            ItemStack stack = gear(helper, (String) one[0], 0);
            EquipmentDef def = def(helper, stack);
            List<ItemStack> yield = GearDismantle.yield(stack, def, rules,
                    GearDismantle.recipeFor(helper.getLevel().getServer().getRecipeManager(), stack));
            GearDismantle.Check check = GearDismantle.check(stack, def, yield);
            check(helper, check == one[1], one[0] + " の分解の判定が " + one[1] + " ではありません：" + check);
        }
        check(helper, GearDismantle.check(new ItemStack(Items.IRON_SWORD), null, List.of()) == GearDismantle.Check.NOT_GEAR,
                "バニラの剣が、分解できない品になっていません");
        helper.succeed();
    }

    /**
     * どのレシピの品も、作るときより多くは戻らない（+0でも+10でも、素材ごとに作る素材＋強化の素材以下）。そして何かは戻る
     * （ユニーク・見た目の装備は除く）。
     */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void neverReturnsMoreThanSpent(GameTestHelper helper) {
        EquipmentDefs.Snapshot snapshot = EquipmentDefs.server();
        GearRules rules = snapshot.rules();
        int checked = 0;
        for (WorkshopRecipe recipe : helper.getLevel().getServer().getRecipeManager().getAllRecipesFor(ModRecipes.WORKSHOP_TYPE.get())) {
            ItemStack result = recipe.result();
            EquipmentDef def = snapshot.get(result);
            if (def == null || !(result.getItem() instanceof GearItem)) {
                continue;
            }
            for (int enhance : new int[]{0, rules.maxEnhance()}) {
                ItemStack stack = result.copy();
                GearData.roll(stack, def, rules, helper.getLevel().random, null, false, null);
                GearData.setEnhance(stack, enhance);
                Map<String, Integer> spent = new HashMap<>();
                recipe.ingredients().forEach(cost -> spent.merge(cost.item().getPath(), cost.count(), Integer::sum));
                for (GearRules.EnhanceCost cost : rules.enhanceCosts(def.generation())) {
                    for (int level = 1; level <= enhance; level++) {
                        spent.merge(cost.item().getPath(), cost.countFor(level), Integer::sum);
                    }
                }
                List<ItemStack> yield = GearDismantle.yield(stack, def, rules, recipe);
                Map<String, Integer> got = counts(yield);
                for (Map.Entry<String, Integer> entry : got.entrySet()) {
                    check(helper, entry.getValue() <= spent.getOrDefault(entry.getKey(), 0),
                            recipe.getId() + " (+" + enhance + ") の分解で、" + entry.getKey() + " が作るときより多く戻ります：" + got + " / " + spent);
                }
                if (!def.cosmetic() && def.rarity() != jp.amemaru.lostconnection.equipment.Rarity.UNIQUE) {
                    check(helper, !yield.isEmpty(), recipe.getId() + " の分解で、何も戻りません");
                }
            }
            checked++;
        }
        check(helper, checked > 500, "レシピの装備が少なすぎます：" + checked);
        helper.succeed();
    }

    /**
     * 作業台の「分解」（生産職でなくてもできる）：台の品が消えて、素材が持ち物に入る。ユニーク装備は分解されず、台に残る。
     * 武器工房には防具を置けない（置けても分解しない）。
     */
    @GameTest(template = EMPTY)
    public static void dismantleAtWorkbench(GameTestHelper helper) {
        FakePlayer player = fake(helper, "dismantle_bench");
        player.getInventory().clearContent();
        WorkshopMenu menu = new WorkshopMenu(0, player.getInventory(), WorkshopType.WEAPON, BlockPos.ZERO);
        menu.getSlot(0).set(gear(helper, "ancient_stone_sword", 6));
        check(helper, WorkshopService.dismantle(player, WorkshopType.WEAPON, menu), "作業台で古代石の剣を分解できません");
        check(helper, menu.workStack().isEmpty(), "分解したのに、台に品が残っています");
        check(helper, count(player, "moss_iron") == 12 && count(player, "crystal_shard") == 4,
                "分解した素材が持ち物に入っていません：苔鉄" + count(player, "moss_iron") + "・結晶の欠片" + count(player, "crystal_shard"));
        ItemStack unique = gear(helper, "earth_horn_greatsword", 0);
        menu.getSlot(0).set(unique);
        check(helper, !WorkshopService.dismantle(player, WorkshopType.WEAPON, menu), "ユニーク装備を分解できてしまいました");
        check(helper, !menu.workStack().isEmpty() && menu.workStack().is(unique.getItem()), "分解できないユニーク装備が、台から消えました");
        menu.getSlot(0).set(ItemStack.EMPTY);
        check(helper, WorkshopService.dismantlePlan(player, WorkshopType.WEAPON, gear(helper, "ancient_stone_cuirass", 0)).check()
                == GearDismantle.Check.NOT_GEAR, "武器工房で防具を分解できることになっています");
        check(helper, WorkshopService.dismantlePlan(player, WorkshopType.ARMOR, gear(helper, "ancient_stone_cuirass", 0)).check()
                == GearDismantle.Check.OK, "防具工房で防具を分解できません");
        player.getInventory().clearContent();
        helper.succeed();
    }

    /** 店主に頼む「分解」：素材は作業台と同じで、手間賃（アクセサリーの分解と同じ300ノット）を払う。足りなければ分解しない。 */
    @GameTest(template = EMPTY)
    public static void keeperDismantleCostsFee(GameTestHelper helper) {
        FakePlayer player = fake(helper, "dismantle_keeper");
        PlayerData data = PlayerDataCapability.get(player).orElseThrow();
        player.getInventory().clearContent();
        long fee = WorkshopKeeperService.rules().dismantleFee();
        check(helper, fee == 300, "分解の手間賃が300ノットではありません：" + fee);
        WorkshopMenu menu = new WorkshopMenu(0, player.getInventory(), WorkshopType.ARMOR, BlockPos.ZERO, 1, "ベルタ", 0L);
        try {
            Wallet.set(player, data, fee - 1, "gametest");
            menu.getSlot(0).set(gear(helper, "floodgate_key_shield", 0));
            check(helper, !WorkshopKeeperService.dismantle(player, menu), "手間賃が足りないのに、店主が分解しました");
            check(helper, !menu.workStack().isEmpty(), "手間賃が足りないのに、台の品が消えました");
            Wallet.set(player, data, 1000, "gametest");
            check(helper, WorkshopKeeperService.dismantle(player, menu), "店主が盾を分解してくれません");
            check(helper, menu.workStack().isEmpty() && data.getKnots() == 1000 - fee, "店主の分解で、台が空にならないか、手間賃が違います："
                    + data.getKnots());
            check(helper, count(player, "moss_iron") == 6 && count(player, "crystal_shard") == 4, "店主の分解の素材が、作業台と違います");
        } finally {
            menu.getSlot(0).set(ItemStack.EMPTY);
            player.getInventory().clearContent();
            Wallet.set(player, data, 0, "gametest");
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- 道具

    private static ItemStack gear(GameTestHelper helper, String id, int enhance) {
        Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id(id));
        check(helper, item != null && item != Items.AIR, "品がありません：" + id);
        ItemStack stack = new ItemStack(item);
        EquipmentDefs.Snapshot snapshot = EquipmentDefs.server();
        EquipmentDef def = snapshot.get(stack);
        check(helper, def != null, "装備の定義がありません：" + id);
        GearData.roll(stack, def, snapshot.rules(), helper.getLevel().random, null, false, null);
        if (enhance > 0) {
            GearData.setEnhance(stack, enhance);
        }
        return stack;
    }

    private static EquipmentDef def(GameTestHelper helper, ItemStack stack) {
        EquipmentDef def = EquipmentDefs.server().get(stack);
        check(helper, def != null, "装備の定義がありません：" + stack);
        return def;
    }

    /** 品の一覧を、IDの名前ごとの数にまとめる。 */
    private static Map<String, Integer> counts(List<ItemStack> stacks) {
        Map<String, Integer> map = new HashMap<>();
        for (ItemStack stack : stacks) {
            ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
            map.merge(key == null ? "?" : key.getPath(), stack.getCount(), Integer::sum);
        }
        return map;
    }

    private static int count(FakePlayer player, String id) {
        Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id(id));
        return item == null ? 0 : WorkshopService.count(player, item);
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        String full = "amt_" + name;
        String profileName = full.substring(0, Math.min(16, full.length()));
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest:" + name).getBytes(StandardCharsets.UTF_8));
        return FakePlayerFactory.get(level, new GameProfile(id, profileName));
    }
}
