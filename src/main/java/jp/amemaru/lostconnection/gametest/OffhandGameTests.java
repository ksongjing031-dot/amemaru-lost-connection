package jp.amemaru.lostconnection.gametest;

import com.mojang.authlib.GameProfile;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.ShieldRules;
import jp.amemaru.lostconnection.economy.MarketService;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.equipment.GearDismantle;
import jp.amemaru.lostconnection.equipment.GearEffects;
import jp.amemaru.lostconnection.equipment.GearService;
import jp.amemaru.lostconnection.equipment.GearSlot;
import jp.amemaru.lostconnection.equipment.SpecialEffect;
import jp.amemaru.lostconnection.item.OffhandItem;
import jp.amemaru.lostconnection.job.GaugeService;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.player.StatType;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** 1月2日のご指示（左手の品・ゆかりの小物の効果・ナイトの誓気）の自動テスト（docs/phase9_0102_offhand.md）。 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OffhandGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final String[] CRAFTED = {"bronze_fan", "silent_ice_fan", "forged_iron_fan", "skyglow_fan", "bronze_censer",
            "silent_ice_censer", "forged_iron_censer", "skyglow_censer", "bronze_mirror", "silent_ice_mirror", "forged_iron_mirror",
            "skyglow_mirror"};
    private static final String[] GIFTS = {"keepsake_lilia", "keepsake_gard", "keepsake_doran", "keepsake_serena", "keepsake_ernesto",
            "keepsake_noa", "memento_monument", "memento_great_forge", "memento_garland"};

    private OffhandGameTests() {
    }

    /** 21の品：だれでも使える左手の品で、効果がある。作る12は工房で作れて分解できる。もらう9は取引できず、壊れず、レベルで伸びる。 */
    @GameTest(template = EMPTY)
    public static void offhandItemsHaveEffects(GameTestHelper helper) {
        for (String id : CRAFTED) {
            ItemStack stack = gear(helper, id);
            EquipmentDef def = EquipmentDefs.server().get(stack);
            check(helper, stack.getItem() instanceof OffhandItem && def.slot() == GearSlot.OFFHAND && def.jobs().isEmpty()
                    && !def.effects().isEmpty() && def.durability() > 0, "左手の品の定義がちがいます：" + id);
            check(helper, GearDismantle.recipeFor(helper.getLevel().getServer().getRecipeManager(), stack) != null, "工房で作れません：" + id);
            check(helper, MarketService.category(stack) == MarketService.Category.ARMOR, "フリーマーケットの分類がちがいます：" + id);
        }
        for (String id : GIFTS) {
            ItemStack stack = gear(helper, id);
            EquipmentDef def = EquipmentDefs.server().get(stack);
            check(helper, stack.getItem() instanceof OffhandItem && def.scales() && !def.effects().isEmpty() && def.durability() == 0
                    && def.binding() == EquipmentDef.Binding.BOUND, "もらう小物の定義がちがいます：" + id);
            for (StatType type : def.stats().keySet()) {
                // 値は整数に丸める（元が0より大きければ1以上）ので、表の値は5倍・出る値は大きくなることを確かめる
                double low = GearData.value(stack, type, def, EquipmentDefs.server().rules(), 10);
                double high = GearData.value(stack, type, def, EquipmentDefs.server().rules(), 50);
                check(helper, low > 0 && high > low
                        && Math.abs(def.stat(type, 50) - def.stat(type, 10) * 5.0) < 1.0E-6, "レベルに合わせて伸びません：" + id + " " + low + "・" + high);
            }
        }
        helper.succeed();
    }

    /** 弓（両手持ち）といっしょでも、左手の品のステータスと効果が出る。盾は今までどおり効かない。手から離すと消える。盾としては構えられない。 */
    @GameTest(template = EMPTY)
    public static void offhandWorksWithTwoHandedWeapons(GameTestHelper helper) {
        FakePlayer player = fake(helper, "offhand");
        PlayerData data = data(helper, player);
        ItemStack gard = gear(helper, "keepsake_gard");
        ItemStack shield = gear(helper, "apprentice_shield");
        try {
            player.setItemInHand(InteractionHand.MAIN_HAND, gear(helper, "apprentice_bow"));
            player.setItemInHand(InteractionHand.OFF_HAND, gard);
            check(helper, GearService.activeGear(player).contains(gard), "弓といっしょだと、ゆかりの小物が効きません");
            check(helper, GearEffects.active(player, data).stream().anyMatch(e -> e.type() == SpecialEffect.Type.PAIR_GUARD),
                    "ゆかりの小物の効果が出ません");
            check(helper, !ShieldRules.isShield(gard), "ゆかりの小物を盾として構えられます");
            player.setItemInHand(InteractionHand.OFF_HAND, shield);
            check(helper, !GearService.activeGear(player).contains(shield), "弓といっしょなのに、盾が効いています");
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            check(helper, GearEffects.active(player, data).stream().noneMatch(e -> e.type() == SpecialEffect.Type.PAIR_GUARD),
                    "手から離しても、効果が残っています");
        } finally {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        }
        helper.succeed();
    }

    /** 誓気：通常の攻撃を当てると3たまる（同じ振りで何体に当たっても1回分。スキルではたまらない）。 */
    @GameTest(template = EMPTY)
    public static void oathFillsByAttacking(GameTestHelper helper) {
        FakePlayer player = fake(helper, "oath_hit");
        PlayerData data = data(helper, player);
        ResourceLocation job = data.getCombatJob();
        try {
            data.setCombatJob(AmemaruMod.id("knight"));
            data.setGauge(0);
            long now = helper.getLevel().getGameTime();
            GaugeService.onHit(player, data, now, true, false);
            GaugeService.onHit(player, data, now, true, false);
            check(helper, Math.abs(data.getGauge() - 3.0) < 1.0E-6, "1回の振りで、誓気が3たまりません：" + data.getGauge());
            GaugeService.onHit(player, data, now + 10, true, true);
            check(helper, Math.abs(data.getGauge() - 3.0) < 1.0E-6, "スキルの攻撃で、誓気がたまりました：" + data.getGauge());
            GaugeService.onHit(player, data, now + 20, true, false);
            check(helper, Math.abs(data.getGauge() - 6.0) < 1.0E-6, "次の振りで、誓気がたまりません：" + data.getGauge());
        } finally {
            data.setGauge(0);
            data.setCombatJob(job);
            GaugeService.forget(player.getUUID());
        }
        helper.succeed();
    }

    private static ItemStack gear(GameTestHelper helper, String id) {
        Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id(id));
        check(helper, item != null && item != Items.AIR, "品がありません：" + id);
        ItemStack stack = new ItemStack(item);
        EquipmentDefs.Snapshot snapshot = EquipmentDefs.server();
        EquipmentDef def = snapshot.get(stack);
        check(helper, def != null, "装備の定義がありません：" + id);
        GearData.roll(stack, def, snapshot.rules(), helper.getLevel().random, null, false, null);
        return stack;
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static FakePlayer fake(GameTestHelper helper, String name) {
        UUID id = UUID.nameUUIDFromBytes(("amemaru-gametest:" + name).getBytes(StandardCharsets.UTF_8));
        return FakePlayerFactory.get(helper.getLevel(), new GameProfile(id, "amt_" + name));
    }

    private static PlayerData data(GameTestHelper helper, FakePlayer player) {
        return PlayerDataCapability.get(player).orElseThrow(() -> new IllegalStateException("no player data"));
    }
}
