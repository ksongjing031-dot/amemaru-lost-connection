package jp.amemaru.lostconnection.workshop;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryData;
import jp.amemaru.lostconnection.accessory.AccessoryDef;
import jp.amemaru.lostconnection.accessory.AccessoryDefs;
import jp.amemaru.lostconnection.accessory.AccessoryItem;
import jp.amemaru.lostconnection.accessory.AccessoryRoller;
import jp.amemaru.lostconnection.accessory.AccessoryRules;
import jp.amemaru.lostconnection.accessory.AccessoryService;
import jp.amemaru.lostconnection.core.config.ServerConfig;
import jp.amemaru.lostconnection.economy.KnotTransfer;
import jp.amemaru.lostconnection.economy.MarketPrices;
import jp.amemaru.lostconnection.economy.Wallet;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.equipment.GearItem;
import jp.amemaru.lostconnection.equipment.GearRules;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.KeeperQuoteS2C;
import jp.amemaru.lostconnection.network.s2c.SpecialMomentS2C;
import jp.amemaru.lostconnection.npc.NpcDef;
import jp.amemaru.lostconnection.npc.NpcEntity;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * 工房の店主に作業を頼む（12月20日のご指示「三つの店主から各作業台と同じように作業をしてもらえるようにする。作業をしてもらうには
 * ノットが掛かる（かなり高めでよい）」）。武器工房のドラン・防具工房のベルタ・装飾工房のオーレリアン。
 *
 * <ul>
 *   <li>店主に話しかけて「作業を頼みたい」を選ぶと、その工房の作業台と同じ画面が「店主に頼む」形で開く（会話の処理
 *       {@code amemaru:open_workshop}）。武器・防具は「作る・強化・修理・分解」（12月24日：分解を足した）、アクセサリーは
 *       「作る・厳選・強化・分解」</li>
 *   <li>生産職でなくても頼める。素材は作業台と同じ（修理はその系統の生産職と同じ量）で、そのほかに手間賃のノットを払う
 *       （{@link ProductionRules.Keeper}）</li>
 *   <li>作れるのは、今の章の熟練度の上限（第1章3・第2章5・第3章8・第4章10）までのレシピ【補完】（作業台で生産職の人が作れる品と
 *       同じ。先の章の品を早く作れないように）。大成功はなく、頼んだ人の熟練度もたまらない。作った品は「〇〇作」（店主の名前）になる</li>
 *   <li>Phase 0-A 20章「NPCの修理は高めで、生産職のプレイヤーに頼むと安く、コネクションも増える」のとおり、店主の仕事は高く、
 *       コネクションも増えない（作り手・直した人がプレイヤーでないため。厳選の回数や、作った数にも数えない）</li>
 * </ul>
 */
public final class WorkshopKeeperService {
    private WorkshopKeeperService() {
    }

    // ---------------------------------------------------------------- 画面

    /** 店主に頼む画面を開く（会話の処理 {@code amemaru:open_workshop}）。 */
    public static boolean open(ServerPlayer player, @Nullable NpcEntity npc, @Nullable WorkshopType type) {
        double reach = ServerConfig.WORKSHOP_REACH.get();
        if (type == null || npc == null || !npc.isAlive() || npc.distanceToSqr(player) > reach * reach) {
            player.displayClientMessage(Component.translatable("message.amemaru.keeper.too_far").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        NpcDef def = npc.def();
        String name = def == null ? npc.getName().getString() : def.name();
        int entity = npc.getId();
        BlockPos pos = npc.blockPosition();
        NetworkHooks.openScreen(player, new SimpleMenuProvider(
                (id, inventory, opener) -> new WorkshopMenu(id, inventory, type, pos, entity, name, 0L),
                Component.translatable("screen.amemaru.keeper.title", name, Component.translatable(type.translationKey()))),
                buf -> WorkshopMenu.writeOpenData(buf, type, pos, entity, name, 0L));
        if (player.containerMenu instanceof WorkshopMenu menu && menu.keeper()) {
            sendFullQuote(player, menu);
        }
        return true;
    }

    /** 店主が作れるレシピの熟練度の上限（今の章の熟練度の上限）。 */
    public static int craftCap(MinecraftServer server) {
        return ProductionRules.current().cap(ProgressionData.currentChapter(server));
    }

    // ---------------------------------------------------------------- 手間賃

    public static ProductionRules.Keeper rules() {
        return ProductionRules.current().keeper();
    }

    /** そのレシピを作ってもらう手間賃。 */
    public static long craftFee(WorkshopRecipe recipe) {
        return rules().craftFee(MarketPrices.base(recipe.result()));
    }

    /** 台の武器・防具を1段強化してもらう手間賃（強化できなければ −1）。 */
    public static long enhanceFee(ItemStack stack) {
        EquipmentDefs.Snapshot snapshot = EquipmentDefs.server();
        EquipmentDef def = snapshot.get(stack);
        if (def == null || def.cosmetic() || !(stack.getItem() instanceof GearItem) || GearData.enhance(stack) >= snapshot.rules().maxEnhance()) {
            return -1L;
        }
        return rules().enhanceFee(MarketPrices.base(stack), GearData.enhance(stack) + 1);
    }

    /** 台の武器・防具を直してもらう手間賃（直すところがなければ −1）。 */
    public static long repairFee(ItemStack stack) {
        EquipmentDef def = EquipmentDefs.server().get(stack);
        if (def == null || def.durability() <= 0) {
            return -1L;
        }
        int missing = def.durability() - GearData.durability(stack, def);
        if (missing <= 0) {
            return -1L;
        }
        return rules().repairFee(MarketPrices.base(stack), (double) missing / def.durability());
    }

    /** 画面を開いたときの見積もり（作る手間賃をすべてのレシピの分と、台の品の分）。 */
    public static void sendFullQuote(ServerPlayer player, WorkshopMenu menu) {
        CompoundTag tag = workQuote(player, menu);
        CompoundTag craft = new CompoundTag();
        for (WorkshopRecipe recipe : player.server.getRecipeManager().getAllRecipesFor(ModRecipes.WORKSHOP_TYPE.get())) {
            if (recipe.workshop() == menu.type()) {
                craft.putLong(recipe.getId().toString(), craftFee(recipe));
            }
        }
        tag.put("craft", craft);
        ModNetwork.sendTo(player, new KeeperQuoteS2C(tag));
    }

    /** 台の品の見積もり（強化・修理・分解の手間賃）。台の品が変わったときと、頼んだあとに送る。 */
    public static void sendWorkQuote(ServerPlayer player, WorkshopMenu menu) {
        ModNetwork.sendTo(player, new KeeperQuoteS2C(workQuote(player, menu)));
    }

    private static CompoundTag workQuote(ServerPlayer player, WorkshopMenu menu) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("cap", craftCap(player.server));
        ItemStack stack = menu.workStack();
        if (menu.type() != WorkshopType.ACCESSORY && !stack.isEmpty() && menu.type().accepts(stack)) {
            long enhance = enhanceFee(stack);
            if (enhance >= 0) {
                tag.putLong("enhance", enhance);
            }
            long repair = repairFee(stack);
            if (repair >= 0) {
                tag.putLong("repair", repair);
            }
            // 12月24日：分解できる品なら、分解の手間賃（アクセサリーの分解と同じ）
            if (WorkshopService.dismantlePlan(player, menu.type(), stack).check() == jp.amemaru.lostconnection.equipment.GearDismantle.Check.OK) {
                tag.putLong("dismantle", rules().dismantleFee());
            }
        }
        return tag;
    }

    // ---------------------------------------------------------------- 作る

    /** 店主にレシピの品を作ってもらう（素材と手間賃を払う）。 */
    public static boolean craft(ServerPlayer player, WorkshopType type, String keeper, ResourceLocation recipeId) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        Optional<? extends Recipe<?>> found = player.server.getRecipeManager().byKey(recipeId);
        if (data == null || found.isEmpty() || !(found.get() instanceof WorkshopRecipe recipe) || recipe.workshop() != type) {
            return false;
        }
        int cap = craftCap(player.server);
        if (recipe.mastery() > cap) {
            fail(player, "message.amemaru.keeper.over_cap", keeper, cap);
            return false;
        }
        if (!WorkshopService.hasAll(player, recipe.ingredients(), 1.0)) {
            fail(player, "message.amemaru.workshop.need_materials");
            return false;
        }
        long fee = craftFee(recipe);
        if (Wallet.balance(data) < fee) {
            fail(player, "message.amemaru.keeper.need_knots", KnotTransfer.format(fee));
            return false;
        }
        WorkshopService.consumeAll(player, recipe.ingredients(), 1.0);
        Wallet.pay(player, data, fee, "keeper_craft");

        ItemStack result = recipe.result();
        if (result.getItem() instanceof GearItem) {
            EquipmentDefs.Snapshot snapshot = EquipmentDefs.server();
            EquipmentDef def = snapshot.get(result);
            if (def != null) {
                GearData.roll(result, def, snapshot.rules(), player.getRandom(), recipe.rarity(), false, null);
                GearData.setCrafterName(result, keeper);
            }
        } else if (result.getItem() instanceof AccessoryItem) {
            AccessoryDef def = AccessoryDefs.get(result);
            if (def != null) {
                AccessoryRoller.roll(result, def, AccessoryRules.current(), player.getRandom(), false, null, 0);
                AccessoryData.setCrafterName(result, keeper);
            }
        }
        ItemStack shown = result.copy();
        if (!player.getInventory().add(result)) {
            player.drop(result, false);
        }
        ModNetwork.sendTo(player, new SpecialMomentS2C(SpecialMomentS2C.Kind.CRAFTED, shown));
        player.displayClientMessage(Component.translatable("message.amemaru.keeper.crafted", keeper, shown.getHoverName(),
                KnotTransfer.format(fee)).withStyle(ChatFormatting.GREEN), false);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS,
                0.8F, 0.9F);
        if (shown.getItem() instanceof AccessoryItem) {
            AccessoryService.checkPerfect(player, shown);
        }
        AmemaruMod.LOGGER.info("[amemaru][keeper] {} asked {} to craft {} ({} knots)", player.getGameProfile().getName(), keeper,
                recipeId, fee);
        return true;
    }

    // ---------------------------------------------------------------- 強化・修理

    /** 店主に、台の武器・防具を1段強化してもらう（失敗しない。素材は作業台と同じ）。アクセサリーは厳選の強化（{@code RefineService}）。 */
    public static boolean enhance(ServerPlayer player, WorkshopType type, String keeper, ItemStack stack) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null || stack.isEmpty()) {
            return false;
        }
        if (type == WorkshopType.ACCESSORY || stack.getItem() instanceof AccessoryItem) {
            return jp.amemaru.lostconnection.accessory.RefineService.enhance(player, stack, true)
                    == jp.amemaru.lostconnection.accessory.RefineService.Outcome.DONE;
        }
        EquipmentDefs.Snapshot snapshot = EquipmentDefs.server();
        EquipmentDef def = snapshot.get(stack);
        if (def == null || !type.accepts(stack)) {
            fail(player, "message.amemaru.workshop.wrong_item");
            return false;
        }
        if (def.cosmetic()) {
            fail(player, "message.amemaru.workshop.cosmetic");
            return false;
        }
        GearRules gearRules = snapshot.rules();
        if (GearData.enhance(stack) >= gearRules.maxEnhance()) {
            fail(player, "message.amemaru.workshop.max_enhance");
            return false;
        }
        List<EquipmentDef.Cost> cost = WorkshopService.enhanceCost(stack, def, gearRules);
        if (!WorkshopService.hasAll(player, cost, 1.0)) {
            fail(player, "message.amemaru.workshop.need_materials");
            return false;
        }
        long fee = enhanceFee(stack);
        if (fee < 0 || Wallet.balance(data) < fee) {
            fail(player, "message.amemaru.keeper.need_knots", KnotTransfer.format(Math.max(0L, fee)));
            return false;
        }
        WorkshopService.consumeAll(player, cost, 1.0);
        Wallet.pay(player, data, fee, "keeper_enhance");
        GearData.ensureRolled(stack, def, gearRules, player.getRandom());
        GearData.setEnhance(stack, GearData.enhance(stack) + 1);
        ModNetwork.sendTo(player, new SpecialMomentS2C(SpecialMomentS2C.Kind.ENHANCED, stack.copy()));
        player.displayClientMessage(Component.translatable("message.amemaru.keeper.enhanced", keeper, stack.getHoverName(),
                KnotTransfer.format(fee)).withStyle(ChatFormatting.GREEN), false);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.6F, 1.1F);
        data.invalidateStats();
        return true;
    }

    /** 店主に、台の武器・防具の耐久を最大まで直してもらう（素材はその系統の生産職と同じ量）。 */
    public static boolean repair(ServerPlayer player, WorkshopType type, String keeper, ItemStack stack) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null || stack.isEmpty()) {
            return false;
        }
        EquipmentDef def = EquipmentDefs.server().get(stack);
        if (def == null || !type.accepts(stack)) {
            fail(player, "message.amemaru.workshop.wrong_item");
            return false;
        }
        if (def.durability() <= 0 || GearData.durability(stack, def) >= def.durability()) {
            fail(player, "message.amemaru.workshop.no_repair");
            return false;
        }
        List<EquipmentDef.Cost> cost = WorkshopService.repairCost(stack, def, 1.0);
        if (!WorkshopService.hasAll(player, cost, 1.0)) {
            fail(player, "message.amemaru.workshop.need_materials");
            return false;
        }
        long fee = repairFee(stack);
        if (fee < 0 || Wallet.balance(data) < fee) {
            fail(player, "message.amemaru.keeper.need_knots", KnotTransfer.format(Math.max(0L, fee)));
            return false;
        }
        WorkshopService.consumeAll(player, cost, 1.0);
        Wallet.pay(player, data, fee, "keeper_repair");
        GearData.setDurability(stack, def, def.durability());
        ModNetwork.sendTo(player, new SpecialMomentS2C(SpecialMomentS2C.Kind.REPAIRED, stack.copy()));
        player.displayClientMessage(Component.translatable("message.amemaru.keeper.repaired", keeper, stack.getHoverName(),
                KnotTransfer.format(fee)).withStyle(ChatFormatting.GREEN), false);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 0.8F, 0.9F);
        data.invalidateStats();
        return true;
    }

    // ---------------------------------------------------------------- 分解（12月24日）

    /**
     * 店主に、台の武器・防具・盾を分解してもらう（戻る素材は作業台と同じ。手間賃はアクセサリーの分解と同じ）。アクセサリーは
     * 厳選の分解（{@code RefineService}）。
     */
    public static boolean dismantle(ServerPlayer player, WorkshopMenu menu) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        ItemStack stack = menu.workStack();
        if (data == null || stack.isEmpty()) {
            return false;
        }
        if (menu.type() == WorkshopType.ACCESSORY || stack.getItem() instanceof AccessoryItem) {
            return jp.amemaru.lostconnection.accessory.RefineService.dismantle(player, menu)
                    == jp.amemaru.lostconnection.accessory.RefineService.Outcome.DONE;
        }
        WorkshopService.DismantlePlan plan = WorkshopService.dismantlePlan(player, menu.type(), stack);
        if (plan.check() != jp.amemaru.lostconnection.equipment.GearDismantle.Check.OK) {
            fail(player, plan.check().messageKey());
            return false;
        }
        long fee = rules().dismantleFee();
        if (!Wallet.pay(player, data, fee, "keeper_dismantle")) {
            fail(player, "message.amemaru.keeper.need_knots", KnotTransfer.format(fee));
            return false;
        }
        WorkshopService.giveDismantled(player, menu, plan.yield(), menu.keeperName(), fee);
        return true;
    }

    private static void fail(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable(key, args).withStyle(ChatFormatting.RED), true);
    }
}
