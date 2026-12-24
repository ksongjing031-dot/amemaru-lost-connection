package jp.amemaru.lostconnection.equipment;

import jp.amemaru.lostconnection.workshop.ModRecipes;
import jp.amemaru.lostconnection.workshop.WorkshopRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 武器・防具・盾の分解（12月24日のご指示「武器と防具の分解を可能にする」）。武器工房（武器）・防具工房（防具と盾）の「分解」のタブで、
 * 台に置いた品を素材に戻す。アクセサリーの分解（装飾工房）と同じく、生産職でなくてもでき、取り消せないので2回押して確かめる。
 * 工房の店主に頼むときは、アクセサリーの分解と同じ手間賃を払う。サーバーとクライアント（画面の「戻る素材」）で同じ計算をする。
 *
 * <p>戻る素材【補完】（装備の共通の決まり {@code gear_rules} の {@code dismantle}）：</p>
 * <ul>
 *   <li>工房のレシピで作れる品：そのレシピの素材の {@code recipe_percent}%（初期値50%。端数は切り捨て。いちばん多い素材は少なくとも1つ）</li>
 *   <li>レシピのない品（ボスのレア装備・カジノの景品など）：修理の素材の {@code drop_repair_times} 倍（初期値2倍）</li>
 *   <li>強化した品：強化に使った素材（+1から今の段まで）の {@code enhance_percent}%（初期値50%。切り捨て）を足す</li>
 *   <li>12月24日のご回答（「ガチャで出るユニーク武器が自分の役職では使い道がない」へ「工房で分解できるようにする」）：祈願の★5
 *       （ガチャ限のユニーク武器。{@link #gachaFloor}）は分解でき、{@code gacha_unique} の素材（結晶の欠片・残響の欠片・揺らぎの結晶・
 *       留め糸。世代ごとに増える）が戻る</li>
 *   <li>分解できない品：ほかのユニーク装備（ワールドで一つの品・物語の品など）、見た目の装備（20階の記念品「零の残光」）、
 *       何も戻らない品（ギルドが貸す見習い装備など。レシピも修理の素材もない）</li>
 * </ul>
 * <p>作るときより多くの素材が戻ることはない（どれも半分以下。店で売っている装備もない）。</p>
 */
public final class GearDismantle {
    /** 祈願の★5のシリーズの名前（「1階の祈願」〜「20階の祈願」。tools/datagen/build_gacha.py が書く）。 */
    private static final Pattern GACHA_SERIES = Pattern.compile("^(\\d+)階の祈願$");

    private GearDismantle() {
    }

    /**
     * 祈願の★5（ガチャ限のユニーク武器）なら、その祈願の階（1〜）。ほかの品なら0。ユニークで、シリーズが「N階の祈願」の品
     * （シリーズはクライアントにも届くので、画面でも同じに見分けられる）。
     */
    public static int gachaFloor(@Nullable EquipmentDef def) {
        if (def == null || def.rarity() != Rarity.UNIQUE || def.series() == null) {
            return 0;
        }
        Matcher matcher = GACHA_SERIES.matcher(def.series());
        if (!matcher.matches()) {
            return 0;
        }
        try {
            return Math.max(0, Integer.parseInt(matcher.group(1)));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** 祈願の★5（ガチャ限のユニーク武器）か。 */
    public static boolean isGachaUnique(@Nullable EquipmentDef def) {
        return gachaFloor(def) > 0;
    }

    /** 分解できるか（できないなら、その訳）。 */
    public enum Check {
        OK(""),
        NOT_GEAR("message.amemaru.workshop.wrong_item"),
        UNIQUE("message.amemaru.workshop.dismantle_unique"),
        COSMETIC("message.amemaru.workshop.dismantle_cosmetic"),
        NOTHING("message.amemaru.workshop.dismantle_nothing");

        private final String messageKey;

        Check(String messageKey) {
            this.messageKey = messageKey;
        }

        /** 分解できない訳の文の言語キー（OK なら空）。 */
        public String messageKey() {
            return messageKey;
        }
    }

    /** その品を作る工房のレシピ（なければ null）。 */
    @Nullable
    public static WorkshopRecipe recipeFor(@Nullable RecipeManager manager, ItemStack stack) {
        if (manager == null || stack.isEmpty()) {
            return null;
        }
        Item item = stack.getItem();
        for (WorkshopRecipe recipe : manager.getAllRecipesFor(ModRecipes.WORKSHOP_TYPE.get())) {
            if (recipe.result().is(item)) {
                return recipe;
            }
        }
        return null;
    }

    /** 分解で戻る素材（重ねられる数ごとに分けた品の一覧。何も戻らなければ空）。 */
    public static List<ItemStack> yield(ItemStack stack, EquipmentDef def, GearRules rules, @Nullable WorkshopRecipe recipe) {
        Map<ResourceLocation, Integer> counts = new LinkedHashMap<>();
        if (isGachaUnique(def)) {
            // 12月24日：祈願の★5は、世代ごとに決まった上等の素材（レシピも修理の素材も見ない）
            for (GearRules.GachaYield one : rules.dismantleGachaUnique()) {
                add(counts, one.item(), one.countFor(def.generation()));
            }
        } else if (recipe != null) {
            int percent = rules.dismantleRecipePercent();
            EquipmentDef.Cost most = null;
            for (EquipmentDef.Cost cost : recipe.ingredients()) {
                add(counts, cost.item(), cost.count() * percent / 100);
                if (most == null || cost.count() > most.count()) {
                    most = cost;
                }
            }
            // いちばん多い素材は、少なくとも1つ（1つずつの素材だけのレシピでも、何かは戻るように）
            if (most != null && percent > 0 && counts.getOrDefault(most.item(), 0) <= 0) {
                counts.put(most.item(), 1);
            }
        } else {
            for (EquipmentDef.Cost cost : def.repair()) {
                add(counts, cost.item(), cost.count() * rules.dismantleDropRepairTimes());
            }
        }
        int enhance = Math.min(GearData.enhance(stack), rules.maxEnhance());
        if (enhance > 0 && rules.dismantleEnhancePercent() > 0) {
            for (GearRules.EnhanceCost cost : rules.enhanceCosts(def.generation())) {
                int spent = 0;
                for (int level = 1; level <= enhance; level++) {
                    spent += cost.countFor(level);
                }
                add(counts, cost.item(), spent * rules.dismantleEnhancePercent() / 100);
            }
        }
        List<ItemStack> list = new ArrayList<>();
        for (Map.Entry<ResourceLocation, Integer> entry : counts.entrySet()) {
            Item item = ForgeRegistries.ITEMS.getValue(entry.getKey());
            if (item == null || item == Items.AIR) {
                continue;
            }
            int left = entry.getValue();
            while (left > 0) {
                int size = Math.min(left, item.getMaxStackSize());
                list.add(new ItemStack(item, size));
                left -= size;
            }
        }
        return list;
    }

    /** 分解できるか（{@code yield} は {@link #yield} の結果）。 */
    public static Check check(ItemStack stack, @Nullable EquipmentDef def, List<ItemStack> yield) {
        if (def == null || stack.isEmpty() || !(stack.getItem() instanceof GearItem)) {
            return Check.NOT_GEAR;
        }
        if (def.cosmetic()) {
            return Check.COSMETIC;
        }
        // 12月24日：ユニークのうち、祈願の★5だけは分解できる
        if (!isGachaUnique(def) && (def.rarity() == Rarity.UNIQUE || GearData.rarity(stack, def) == Rarity.UNIQUE)) {
            return Check.UNIQUE;
        }
        return yield.isEmpty() ? Check.NOTHING : Check.OK;
    }

    private static void add(Map<ResourceLocation, Integer> counts, ResourceLocation item, int count) {
        if (count > 0) {
            counts.merge(item, count, Integer::sum);
        }
    }
}
