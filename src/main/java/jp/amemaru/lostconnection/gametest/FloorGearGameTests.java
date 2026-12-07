package jp.amemaru.lostconnection.gametest;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearSlot;
import jp.amemaru.lostconnection.equipment.Rarity;
import jp.amemaru.lostconnection.workshop.ModRecipes;
import jp.amemaru.lostconnection.workshop.ProductionRules;
import jp.amemaru.lostconnection.workshop.WorkshopRecipe;
import jp.amemaru.lostconnection.workshop.WorkshopType;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 階ごとの装備（11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう、アクセサリーは章ごとのままにしてください」と、
 * そのときのお答え「1階からそろえる」「今のまま階ごと」）。どの階にも、その階の武器と防具（頭・胴・脚・足）が、どの職業にも
 * そろっている。数えるのは工房で作る品と見習い装備（ボスのレア・祈願の品は数えない）。シリーズを作ったら {@link #floors()} に足す。
 */
@GameTestHolder(AmemaruMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FloorGearGameTests {
    private static final String EMPTY = "empty3x3x3";
    private static final String[] JOBS = {"knight", "wizard", "healer", "archer", "rogue", "monk"};
    private static final GearSlot[] SLOTS = {GearSlot.WEAPON, GearSlot.HEAD, GearSlot.CHEST, GearSlot.LEGS, GearSlot.FEET};

    private FloorGearGameTests() {
    }

    /** 階 → その階の品の名前のはじめ（1階の武器は見習い装備、防具は草原シリーズ）。 */
    static Map<Integer, List<String>> floors() {
        Map<Integer, List<String>> map = new LinkedHashMap<>();
        map.put(1, List.of("apprentice_", "grassland_"));
        map.put(2, List.of("ancient_stone_"));
        map.put(3, List.of("ryumon_"));
        map.put(4, List.of("prayer_stone_"));
        map.put(5, List.of("brass_"));
        map.put(6, List.of("frost_silver_"));
        map.put(7, List.of("ice_antler_"));
        map.put(8, List.of("silent_ice_"));
        map.put(9, List.of("guard_ice_"));
        map.put(10, List.of("aurora_ice_"));
        map.put(11, List.of("scorch_steel_"));
        map.put(12, List.of("forged_iron_"));
        map.put(13, List.of("porcelain_"));
        map.put(14, List.of("halo_"));
        map.put(15, List.of("stargazer_"));
        map.put(16, List.of("skyglow_"));
        map.put(17, List.of("dewbloom_"));
        map.put(18, List.of("oathgold_"));
        map.put(19, List.of("lightvein_"));
        // 12月7日：20階の暁光シリーズ
        map.put(20, List.of("dawnlight_"));
        return map;
    }

    @GameTest(template = EMPTY)
    public static void everyFloorHasGearForEveryJob(GameTestHelper helper) {
        EquipmentDefs.Snapshot gear = EquipmentDefs.server();
        for (Map.Entry<Integer, List<String>> floor : floors().entrySet()) {
            for (String job : JOBS) {
                ResourceLocation jobId = AmemaruMod.id(job);
                Set<GearSlot> slots = EnumSet.noneOf(GearSlot.class);
                for (EquipmentDef def : gear.equipment().values()) {
                    String path = def.id().getPath();
                    boolean mine = def.jobs().isEmpty() || def.jobs().contains(jobId);
                    if (!def.rare() && mine && floor.getValue().stream().anyMatch(path::startsWith)) {
                        slots.add(def.slot());
                    }
                }
                for (GearSlot slot : SLOTS) {
                    check(helper, slots.contains(slot), floor.getKey() + "階の装備に、" + job + " の「" + slot.id() + "」がありません");
                }
            }
        }
        helper.succeed();
    }

    /** 1階の草原シリーズ（防具。重鎧・法衣・軽装の3系統）：Lv3・コモン・第1世代で、防具工房で作れる。 */
    @GameTest(template = EMPTY)
    public static void grasslandArmorIsCraftable(GameTestHelper helper) {
        EquipmentDefs.Snapshot gear = EquipmentDefs.server();
        List<WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager().getAllRecipesFor(ModRecipes.WORKSHOP_TYPE.get());
        String[][] families = {
                {"knight", "grassland_helm", "grassland_cuirass", "grassland_greaves", "grassland_sabatons"},
                {"wizard,healer", "grassland_hat", "grassland_robe", "grassland_skirt", "grassland_slippers"},
                {"archer,rogue,monk", "grassland_cap", "grassland_vest", "grassland_leggings", "grassland_shoes"}};
        for (String[] family : families) {
            for (int k = 1; k < family.length; k++) {
                String name = family[k];
                EquipmentDef def = gear.get(AmemaruMod.id(name));
                check(helper, def != null, name + " の定義がありません");
                check(helper, def.requiredLevel() == 3 && def.rarity() == Rarity.COMMON && def.generation() == 1 && !def.rare(),
                        name + " が、Lv3・コモン・第1世代の工房の品ではありません");
                check(helper, def.slot() == SLOTS[k], name + " の場所が違います：" + def.slot().id());
                for (String job : family[0].split(",")) {
                    check(helper, def.jobs().contains(AmemaruMod.id(job)), name + " を " + job + " が着られません");
                }
                check(helper, def.jobs().size() == family[0].split(",").length, name + " を、ほかの系統の職業が着られます");
                check(helper, recipes.stream().anyMatch(r -> r.getId().getPath().endsWith(name) && r.workshop() == WorkshopType.ARMOR),
                        name + " を、防具工房で作れません");
            }
        }
        helper.succeed();
    }

    /** 4階の祈り石シリーズ（Lv18・第1世代）。 */
    @GameTest(template = EMPTY)
    public static void prayerStoneSeriesIsComplete(GameTestHelper helper) {
        checkSeries(helper, "prayer_stone", 18, 1);
        helper.succeed();
    }

    /** 5階の真鍮シリーズ（Lv21・第1世代）。 */
    @GameTest(template = EMPTY)
    public static void brassSeriesIsComplete(GameTestHelper helper) {
        checkSeries(helper, "brass", 21, 1);
        helper.succeed();
    }

    /** 7階の氷角シリーズ（Lv28・第2世代）。 */
    @GameTest(template = EMPTY)
    public static void iceAntlerSeriesIsComplete(GameTestHelper helper) {
        checkSeries(helper, "ice_antler", 28, 2);
        helper.succeed();
    }

    /** 8階の静氷シリーズ（Lv32・第2世代）。 */
    @GameTest(template = EMPTY)
    public static void silentIceSeriesIsComplete(GameTestHelper helper) {
        checkSeries(helper, "silent_ice", 32, 2);
        helper.succeed();
    }

    /** 9階の近衛氷シリーズ（Lv36・第2世代）。 */
    @GameTest(template = EMPTY)
    public static void guardIceSeriesIsComplete(GameTestHelper helper) {
        checkSeries(helper, "guard_ice", 36, 2);
        helper.succeed();
    }

    /** 10階のオーロラ氷シリーズ（Lv40・第2世代）。これで1〜10階のどの階にも、その階の武器と防具がそろった。 */
    @GameTest(template = EMPTY)
    public static void auroraIceSeriesIsComplete(GameTestHelper helper) {
        checkSeries(helper, "aurora_ice", 40, 2);
        check(helper, floors().keySet().containsAll(List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)),
                "1〜10階のすべての階が、階ごとの装備の表にありません：" + floors().keySet());
        helper.succeed();
    }

    /**
     * 12月1日：11階の灼鋼シリーズ（Lv44・第3世代）。11階からの武器は、職業ごとに一段豪華な形（GeckoLib で描く。11月30日のご指示）。
     * 11階のボスのレア「掘削の拳」は、工房では作れず、掘削機兵が4%で落とす。
     */
    @GameTest(template = EMPTY)
    public static void scorchSteelSeriesIsComplete(GameTestHelper helper) {
        checkSeries(helper, "scorch_steel", 44, 3);
        for (String w : List.of("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets", "drill_fist")) {
            String name = w.equals("drill_fist") ? w : "scorch_steel_" + w;
            Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id(name));
            check(helper, item instanceof jp.amemaru.lostconnection.item.GeoWeaponItem,
                    name + " が、GeckoLib で描く武器（回る・浮かぶ部品のある形）になっていません");
        }
        List<WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager().getAllRecipesFor(ModRecipes.WORKSHOP_TYPE.get());
        check(helper, recipes.stream().noneMatch(r -> r.getId().getPath().endsWith("drill_fist")), "掘削の拳を工房で作れます（ボスのレア）");
        jp.amemaru.lostconnection.enemy.EnemyDef borer = jp.amemaru.lostconnection.enemy.EnemyDefs.get(AmemaruMod.id("grand_borer"));
        check(helper, borer != null && borer.rare().stream().anyMatch(r -> r.item().equals(AmemaruMod.id("drill_fist"))
                && Math.abs(r.chance() - 4.0) < 1.0e-6), "掘削機兵が、掘削の拳を4%で落としません");
        helper.succeed();
    }

    /**
     * 12月1日：12階の鍛鉄シリーズ（Lv48・第3世代）。武器は職業ごとに一段豪華な形（GeckoLib）。12階のボスのレア「炉心の槌剣」は、
     * 工房では作れず、炉心の巨人が4%で落とす（大剣の持ち方のナイトの武器）。
     */
    @GameTest(template = EMPTY)
    public static void forgedIronSeriesIsComplete(GameTestHelper helper) {
        checkSeries(helper, "forged_iron", 48, 3);
        for (String w : List.of("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets", "core_hammer_sword")) {
            String name = w.equals("core_hammer_sword") ? w : "forged_iron_" + w;
            Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id(name));
            check(helper, item instanceof jp.amemaru.lostconnection.item.GeoWeaponItem,
                    name + " が、GeckoLib で描く武器（回る・浮かぶ部品のある形）になっていません");
        }
        List<WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager().getAllRecipesFor(ModRecipes.WORKSHOP_TYPE.get());
        check(helper, recipes.stream().noneMatch(r -> r.getId().getPath().endsWith("core_hammer_sword")), "炉心の槌剣を工房で作れます（ボスのレア）");
        jp.amemaru.lostconnection.enemy.EnemyDef heart = jp.amemaru.lostconnection.enemy.EnemyDefs.get(AmemaruMod.id("forgeheart"));
        check(helper, heart != null && heart.rare().stream().anyMatch(r -> r.item().equals(AmemaruMod.id("core_hammer_sword"))
                && Math.abs(r.chance() - 4.0) < 1.0e-6), "炉心の巨人が、炉心の槌剣を4%で落としません");
        check(helper, floors().keySet().containsAll(List.of(11, 12)), "11階・12階が、階ごとの装備の表にありません：" + floors().keySet());
        helper.succeed();
    }

    /**
     * 12月1日：13階の白磁シリーズ（Lv52・第3世代）。武器は職業ごとに一段豪華な形（GeckoLib）。13階のボスのレア「記録者の眼鏡」は、
     * 工房では作れず、記録管理機アーキビストが4%で落とす（頭の防具。どの職業でもかけられる。見た目は geo/armor/recorder_glasses）。
     */
    @GameTest(template = EMPTY)
    public static void porcelainSeriesIsComplete(GameTestHelper helper) {
        checkSeries(helper, "porcelain", 52, 3);
        for (String w : List.of("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")) {
            Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id("porcelain_" + w));
            check(helper, item instanceof jp.amemaru.lostconnection.item.GeoWeaponItem,
                    "porcelain_" + w + " が、GeckoLib で描く武器（回る・浮かぶ部品のある形）になっていません");
        }
        List<WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager().getAllRecipesFor(ModRecipes.WORKSHOP_TYPE.get());
        check(helper, recipes.stream().noneMatch(r -> r.getId().getPath().endsWith("recorder_glasses")), "記録者の眼鏡を工房で作れます（ボスのレア）");
        jp.amemaru.lostconnection.enemy.EnemyDef boss = jp.amemaru.lostconnection.enemy.EnemyDefs.get(AmemaruMod.id("archivist"));
        check(helper, boss != null && boss.rare().stream().anyMatch(r -> r.item().equals(AmemaruMod.id("recorder_glasses"))
                && Math.abs(r.chance() - 4.0) < 1.0e-6), "記録管理機が、記録者の眼鏡を4%で落としません");
        Item glasses = ForgeRegistries.ITEMS.getValue(AmemaruMod.id("recorder_glasses"));
        check(helper, glasses instanceof jp.amemaru.lostconnection.item.AmemaruArmorItem armor && "recorder_glasses".equals(armor.series())
                && armor.getEquipmentSlot() == net.minecraft.world.entity.EquipmentSlot.HEAD, "記録者の眼鏡が、頭にかける防具（見た目は recorder_glasses）になっていません");
        check(helper, floors().keySet().containsAll(List.of(11, 12, 13)), "11〜13階が、階ごとの装備の表にありません：" + floors().keySet());
        helper.succeed();
    }

    /**
     * 12月1日：14階の蒼環シリーズ（Lv56・第3世代）。武器は職業ごとに一段豪華な形（GeckoLib）。14階のボスのレア「同期の弓」は、
     * 工房では作れず、同期体の集合コーラスが3%で落とす（アーチャーの弓。GeckoLib で描く）。
     */
    @GameTest(template = EMPTY)
    public static void haloSeriesIsComplete(GameTestHelper helper) {
        checkSeries(helper, "halo", 56, 3);
        for (String w : List.of("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets", "sync_bow")) {
            String name = w.equals("sync_bow") ? w : "halo_" + w;
            Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id(name));
            check(helper, item instanceof jp.amemaru.lostconnection.item.GeoWeaponItem,
                    name + " が、GeckoLib で描く武器（回る・浮かぶ部品のある形）になっていません");
        }
        List<WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager().getAllRecipesFor(ModRecipes.WORKSHOP_TYPE.get());
        check(helper, recipes.stream().noneMatch(r -> r.getId().getPath().endsWith("sync_bow")), "同期の弓を工房で作れます（ボスのレア）");
        jp.amemaru.lostconnection.enemy.EnemyDef boss = jp.amemaru.lostconnection.enemy.EnemyDefs.get(AmemaruMod.id("chorus"));
        check(helper, boss != null && boss.rare().stream().anyMatch(r -> r.item().equals(AmemaruMod.id("sync_bow"))
                && Math.abs(r.chance() - 3.0) < 1.0e-6), "同期体の集合コーラスが、同期の弓を3%で落としません");
        Item bow = ForgeRegistries.ITEMS.getValue(AmemaruMod.id("sync_bow"));
        TagKey<Item> archer = TagKey.create(Registries.ITEM, AmemaruMod.id("weapons/archer"));
        check(helper, bow != null && bow.builtInRegistryHolder().is(archer), "同期の弓が、アーチャーの武器のタグに入っていません");
        check(helper, floors().keySet().containsAll(List.of(11, 12, 13, 14)), "11〜14階が、階ごとの装備の表にありません：" + floors().keySet());
        helper.succeed();
    }

    /**
     * 12月1日：15階の星見シリーズ（Lv60・第3世代）。武器は職業ごとに一段豪華な形（GeckoLib）。15階のボスのレア「断ち鋏の双剣」
     * （ローグの双剣。GeckoLib で描く）と「結び直しの外套」（どの職業も着られる胴の防具。見た目は geo/armor/retie_mantle）は、
     * 工房では作れず、断絶の執行者が3%ずつで落とす（Phase 0-A 20章）。
     */
    @GameTest(template = EMPTY)
    public static void stargazerSeriesIsComplete(GameTestHelper helper) {
        checkSeries(helper, "stargazer", 60, 3);
        for (String w : List.of("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets", "severing_shears")) {
            String name = w.equals("severing_shears") ? w : "stargazer_" + w;
            Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id(name));
            check(helper, item instanceof jp.amemaru.lostconnection.item.GeoWeaponItem,
                    name + " が、GeckoLib で描く武器（回る・浮かぶ部品のある形）になっていません");
        }
        List<WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager().getAllRecipesFor(ModRecipes.WORKSHOP_TYPE.get());
        jp.amemaru.lostconnection.enemy.EnemyDef boss = jp.amemaru.lostconnection.enemy.EnemyDefs.get(AmemaruMod.id("executor"));
        for (String rare : List.of("severing_shears", "retie_mantle")) {
            check(helper, recipes.stream().noneMatch(r -> r.getId().getPath().endsWith(rare)), rare + " を工房で作れます（ボスのレア）");
            check(helper, boss != null && boss.rare().stream().anyMatch(r -> r.item().equals(AmemaruMod.id(rare))
                    && Math.abs(r.chance() - 3.0) < 1.0e-6), "断絶の執行者が、" + rare + " を3%で落としません");
        }
        Item shears = ForgeRegistries.ITEMS.getValue(AmemaruMod.id("severing_shears"));
        TagKey<Item> rogue = TagKey.create(Registries.ITEM, AmemaruMod.id("weapons/rogue"));
        check(helper, shears != null && shears.builtInRegistryHolder().is(rogue), "断ち鋏の双剣が、ローグの武器のタグに入っていません");
        Item mantle = ForgeRegistries.ITEMS.getValue(AmemaruMod.id("retie_mantle"));
        check(helper, mantle instanceof jp.amemaru.lostconnection.item.AmemaruArmorItem armor && "retie_mantle".equals(armor.series())
                && armor.getEquipmentSlot() == net.minecraft.world.entity.EquipmentSlot.CHEST,
                "結び直しの外套が、胴に着る防具（見た目は retie_mantle）になっていません");
        check(helper, floors().keySet().containsAll(List.of(11, 12, 13, 14, 15)), "11〜15階が、階ごとの装備の表にありません：" + floors().keySet());
        helper.succeed();
    }

    /**
     * 12月6日：16階の天輝シリーズ（Lv64・第4世代。第4章のはじめ）。武器は職業ごとに一段豪華な形（GeckoLib）。16階のボスのレア
     * 「双翼の外套」（どの職業も着られる胴の防具。見た目は geo/armor/twin_wing_mantle）は、工房では作れず、天門の双翼が3%で落とす
     * （Phase 0-A 21章）。熟練度は第4章の上限（10）まで。
     */
    @GameTest(template = EMPTY)
    public static void skyglowSeriesIsComplete(GameTestHelper helper) {
        checkSeries(helper, "skyglow", 64, 4);
        for (String w : List.of("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")) {
            Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id("skyglow_" + w));
            check(helper, item instanceof jp.amemaru.lostconnection.item.GeoWeaponItem,
                    "skyglow_" + w + " が、GeckoLib で描く武器（回る・浮かぶ部品のある形）になっていません");
        }
        List<WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager().getAllRecipesFor(ModRecipes.WORKSHOP_TYPE.get());
        check(helper, recipes.stream().noneMatch(r -> r.getId().getPath().endsWith("twin_wing_mantle")), "双翼の外套を工房で作れます（ボスのレア）");
        jp.amemaru.lostconnection.enemy.EnemyDef boss = jp.amemaru.lostconnection.enemy.EnemyDefs.get(AmemaruMod.id("heaven_wing"));
        check(helper, boss != null && boss.rare().stream().anyMatch(r -> r.item().equals(AmemaruMod.id("twin_wing_mantle"))
                && Math.abs(r.chance() - 3.0) < 1.0e-6), "天門の双翼が、双翼の外套を3%で落としません");
        Item mantle = ForgeRegistries.ITEMS.getValue(AmemaruMod.id("twin_wing_mantle"));
        check(helper, mantle instanceof jp.amemaru.lostconnection.item.AmemaruArmorItem armor && "twin_wing_mantle".equals(armor.series())
                && armor.getEquipmentSlot() == net.minecraft.world.entity.EquipmentSlot.CHEST,
                "双翼の外套が、胴に着る防具（見た目は twin_wing_mantle）になっていません");
        check(helper, ProductionRules.current().cap(4) == 10, "第4章の熟練度の上限が10ではありません：" + ProductionRules.current().cap(4));
        check(helper, floors().keySet().containsAll(List.of(11, 12, 13, 14, 15, 16)), "11〜16階が、階ごとの装備の表にありません：" + floors().keySet());
        helper.succeed();
    }

    /**
     * 12月7日：17階の露花シリーズ（Lv68・第4世代）。武器は職業ごとに一段豪華な形（GeckoLib）。17階のボスのレア「庭守りの剪定鋏」
     * （モンクの籠手。GeckoLib で描く。攻撃のたびに少し回復）は、工房では作れず、庭守りの人形ハナモリが3%で落とす（Phase 0-A 21章）。
     */
    @GameTest(template = EMPTY)
    public static void dewbloomSeriesIsComplete(GameTestHelper helper) {
        checkSeries(helper, "dewbloom", 68, 4);
        for (String w : List.of("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets", "keeper_shears")) {
            String name = w.equals("keeper_shears") ? w : "dewbloom_" + w;
            Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id(name));
            check(helper, item instanceof jp.amemaru.lostconnection.item.GeoWeaponItem,
                    name + " が、GeckoLib で描く武器（回る・揺れる・咲く部品のある形）になっていません");
        }
        List<WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager().getAllRecipesFor(ModRecipes.WORKSHOP_TYPE.get());
        check(helper, recipes.stream().noneMatch(r -> r.getId().getPath().endsWith("keeper_shears")), "庭守りの剪定鋏を工房で作れます（ボスのレア）");
        jp.amemaru.lostconnection.enemy.EnemyDef boss = jp.amemaru.lostconnection.enemy.EnemyDefs.get(AmemaruMod.id("hanamori"));
        check(helper, boss != null && boss.rare().stream().anyMatch(r -> r.item().equals(AmemaruMod.id("keeper_shears"))
                && Math.abs(r.chance() - 3.0) < 1.0e-6), "庭守りの人形ハナモリが、庭守りの剪定鋏を3%で落としません");
        Item shears = ForgeRegistries.ITEMS.getValue(AmemaruMod.id("keeper_shears"));
        TagKey<Item> monk = TagKey.create(Registries.ITEM, AmemaruMod.id("weapons/monk"));
        check(helper, shears != null && shears.builtInRegistryHolder().is(monk), "庭守りの剪定鋏が、モンクの武器のタグに入っていません");
        check(helper, floors().keySet().containsAll(List.of(11, 12, 13, 14, 15, 16, 17)), "11〜17階が、階ごとの装備の表にありません：" + floors().keySet());
        helper.succeed();
    }

    /**
     * 12月7日：18階の誓金シリーズ（Lv72・第4世代）。武器は職業ごとに一段豪華な形（GeckoLib）。18階のボスのレア「問いの法衣」
     * （どの職業も着られる胴の防具。見た目は geo/armor/question_robe。魔力とロスト耐性が上がる）は、工房では作れず、問いかけの像が
     * 3%で落とす（Phase 0-A 21章）。
     */
    @GameTest(template = EMPTY)
    public static void oathgoldSeriesIsComplete(GameTestHelper helper) {
        checkSeries(helper, "oathgold", 72, 4);
        for (String w : List.of("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")) {
            Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id("oathgold_" + w));
            check(helper, item instanceof jp.amemaru.lostconnection.item.GeoWeaponItem,
                    "oathgold_" + w + " が、GeckoLib で描く武器（揺れる・めぐる・灯る部品のある形）になっていません");
        }
        List<WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager().getAllRecipesFor(ModRecipes.WORKSHOP_TYPE.get());
        check(helper, recipes.stream().noneMatch(r -> r.getId().getPath().endsWith("question_robe")), "問いの法衣を工房で作れます（ボスのレア）");
        jp.amemaru.lostconnection.enemy.EnemyDef boss = jp.amemaru.lostconnection.enemy.EnemyDefs.get(AmemaruMod.id("inquirer"));
        check(helper, boss != null && boss.rare().stream().anyMatch(r -> r.item().equals(AmemaruMod.id("question_robe"))
                && Math.abs(r.chance() - 3.0) < 1.0e-6), "問いかけの像が、問いの法衣を3%で落としません");
        Item robe = ForgeRegistries.ITEMS.getValue(AmemaruMod.id("question_robe"));
        check(helper, robe instanceof jp.amemaru.lostconnection.item.AmemaruArmorItem armor && "question_robe".equals(armor.series())
                && armor.getEquipmentSlot() == net.minecraft.world.entity.EquipmentSlot.CHEST,
                "問いの法衣が、胴に着る防具（見た目は question_robe）になっていません");
        check(helper, floors().keySet().containsAll(List.of(11, 12, 13, 14, 15, 16, 17, 18)), "11〜18階が、階ごとの装備の表にありません：" + floors().keySet());
        helper.succeed();
    }

    /**
     * 12月7日：19階の光脈シリーズ（Lv76・第4世代）。武器は職業ごとに一段豪華な形（GeckoLib）。19階のボスのレア「四門の印」
     * （お守り。全ステータスが少し上がる〈all_stats 4%〉）は、工房では作れず、4つの門の番人がそれぞれ3%で落とす（Phase 0-A 21章）。
     */
    @GameTest(template = EMPTY)
    public static void lightveinSeriesIsComplete(GameTestHelper helper) {
        checkSeries(helper, "lightvein", 76, 4);
        for (String w : List.of("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")) {
            Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id("lightvein_" + w));
            check(helper, item instanceof jp.amemaru.lostconnection.item.GeoWeaponItem,
                    "lightvein_" + w + " が、GeckoLib で描く武器（揺れる・めぐる・灯る部品のある形）になっていません");
        }
        List<WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager().getAllRecipesFor(ModRecipes.WORKSHOP_TYPE.get());
        check(helper, recipes.stream().noneMatch(r -> r.getId().getPath().endsWith("four_gate_seal")), "四門の印を工房で作れます（ボスのレア）");
        for (String keeper : List.of("sever_keeper", "oblivion_keeper", "silence_keeper", "null_keeper")) {
            jp.amemaru.lostconnection.enemy.EnemyDef def = jp.amemaru.lostconnection.enemy.EnemyDefs.get(AmemaruMod.id(keeper));
            check(helper, def != null && def.rare().stream().anyMatch(r -> r.item().equals(AmemaruMod.id("four_gate_seal"))
                    && Math.abs(r.chance() - 3.0) < 1.0e-6), keeper + " が、四門の印を3%で落としません");
        }
        jp.amemaru.lostconnection.accessory.AccessoryDef seal = jp.amemaru.lostconnection.accessory.AccessoryDefs.all()
                .get(AmemaruMod.id("four_gate_seal"));
        check(helper, seal != null && seal.slot() == jp.amemaru.lostconnection.accessory.AccessorySlot.CHARM && seal.generation() == 4
                && seal.floor() == 19 && seal.rarity() == jp.amemaru.lostconnection.equipment.Rarity.EPIC
                && seal.effects().stream().anyMatch(e -> e.type() == jp.amemaru.lostconnection.equipment.SpecialEffect.Type.ALL_STATS
                && Math.abs(e.percent() - 4.0) < 1.0e-6), "四門の印が、19階のエピックのお守り（全ステータス +4%）になっていません");
        check(helper, floors().keySet().containsAll(List.of(11, 12, 13, 14, 15, 16, 17, 18, 19)),
                "11〜19階が、階ごとの装備の表にありません：" + floors().keySet());
        helper.succeed();
    }

    /**
     * 12月7日：20階の暁光シリーズ（Lv80・第4世代）。武器は職業ごとに一段豪華な形（GeckoLib）。20階の記念品「零の残光」（Phase 0-A
     * 20章「NULL → 全員に記念品（見た目の装備「零の残光」）」）は、頭の見た目の装備（ステータスなし・どの職業も・Lv1・壊れない・
     * 取引できない）で、工房では作れない。ひとりに1つだけ渡り、受け取った人の名前が刻まれる。
     */
    @GameTest(template = EMPTY)
    public static void dawnlightSeriesIsComplete(GameTestHelper helper) {
        checkSeries(helper, "dawnlight", 80, 4);
        for (String w : List.of("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")) {
            Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id("dawnlight_" + w));
            check(helper, item instanceof jp.amemaru.lostconnection.item.GeoWeaponItem,
                    "dawnlight_" + w + " が、GeckoLib で描く武器（揺れる・めぐる・灯る部品のある形）になっていません");
        }
        EquipmentDef keepsake = EquipmentDefs.server().get(jp.amemaru.lostconnection.tower.finale.ZeroAfterglow.ITEM);
        check(helper, keepsake != null && keepsake.cosmetic() && keepsake.stats().isEmpty() && keepsake.slot() == GearSlot.HEAD
                && keepsake.jobs().isEmpty() && keepsake.requiredLevel() == 1 && keepsake.durability() == 0
                && keepsake.binding() == EquipmentDef.Binding.BOUND, "零の残光が、頭の見た目の装備（ステータスなし・どの職業も・Lv1・壊れない・取引できない）ではありません");
        check(helper, ForgeRegistries.ITEMS.getValue(keepsake.id()) instanceof jp.amemaru.lostconnection.item.AmemaruArmorItem armor
                && armor.series().equals("zero_afterglow"), "零の残光が、頭に着る防具（見た目は zero_afterglow）になっていません");
        List<WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager().getAllRecipesFor(ModRecipes.WORKSHOP_TYPE.get());
        check(helper, recipes.stream().noneMatch(r -> r.getId().getPath().endsWith("zero_afterglow")), "零の残光を工房で作れます（記念品）");
        net.minecraftforge.common.util.FakePlayer player = net.minecraftforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("amemaru-gametest-afterglow".getBytes(
                        java.nio.charset.StandardCharsets.UTF_8)), "amg_afterglow"));
        jp.amemaru.lostconnection.player.PlayerData data = jp.amemaru.lostconnection.player.PlayerDataCapability.get(player).orElse(null);
        check(helper, data != null, "記念品のテストの人のデータがありません");
        data.getStory().remove(jp.amemaru.lostconnection.tower.finale.ZeroAfterglow.RECEIVED);
        player.getInventory().clearContent();
        try {
            check(helper, jp.amemaru.lostconnection.tower.finale.ZeroAfterglow.give(player), "零の残光が渡りません");
            check(helper, !jp.amemaru.lostconnection.tower.finale.ZeroAfterglow.give(player), "零の残光が、2つ渡りました");
            net.minecraft.world.item.ItemStack got = net.minecraft.world.item.ItemStack.EMPTY;
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                if (player.getInventory().getItem(i).is(ForgeRegistries.ITEMS.getValue(keepsake.id()))) {
                    got = player.getInventory().getItem(i);
                }
            }
            net.minecraft.nbt.CompoundTag tag = got.getTagElement(jp.amemaru.lostconnection.tower.finale.ZeroAfterglow.TAG);
            check(helper, tag != null && tag.getString("name").equals("amg_afterglow") && !tag.getString("date").isEmpty(),
                    "零の残光に、受け取った人の名前と日付が刻まれていません");
        } finally {
            data.getStory().remove(jp.amemaru.lostconnection.tower.finale.ZeroAfterglow.RECEIVED);
            player.getInventory().clearContent();
        }
        check(helper, floors().keySet().containsAll(List.of(11, 12, 13, 14, 15, 16, 17, 18, 19, 20)),
                "11〜20階が、階ごとの装備の表にありません：" + floors().keySet());
        helper.succeed();
    }

    /**
     * 階ごとの工房のシリーズ（6職業の武器7・盾1・防具一式24。tools/datagen/floor_gear.py）：決まったレベル・コモン・世代で、
     * 職業ごとの品がそろい、武器は職業の武器のタグに入り、工房で作れる。第2世代は、別の生産職の部品を使う。
     * 要る熟練度は、その階の章の上限（世代と同じ章。第1章は3・第2章は5）をこえない（その階にいるうちに作れる）。
     */
    static void checkSeries(GameTestHelper helper, String prefix, int level, int generation) {
        EquipmentDefs.Snapshot gear = EquipmentDefs.server();
        List<WorkshopRecipe> recipes = helper.getLevel().getServer().getRecipeManager().getAllRecipesFor(ModRecipes.WORKSHOP_TYPE.get());
        String[][] weapons = {{"sword", "knight"}, {"greatsword", "knight"}, {"staff", "wizard"}, {"bell_staff", "healer"},
                {"bow", "archer"}, {"daggers", "rogue"}, {"gauntlets", "monk"}, {"shield", "knight"}};
        String[][] armor = {{"knight", "helm", "cuirass", "greaves", "sabatons"}, {"wizard", "hat", "robe", "legwear", "shoes"},
                {"healer", "hood", "robe", "legwear", "shoes"}, {"archer", "cap", "jerkin", "leggings", "boots"},
                {"rogue", "mask", "garb", "leggings", "tabi"}, {"monk", "headband", "gi", "hakama", "sandals"}};
        for (String[] w : weapons) {
            String name = prefix + "_" + w[0];
            boolean shield = w[0].equals("shield");
            checkItem(helper, gear, recipes, name, shield ? GearSlot.OFFHAND : GearSlot.WEAPON, w[1], level, generation,
                    shield ? WorkshopType.ARMOR : WorkshopType.WEAPON);
            if (!shield) {
                Item item = ForgeRegistries.ITEMS.getValue(AmemaruMod.id(name));
                TagKey<Item> tag = TagKey.create(Registries.ITEM, AmemaruMod.id("weapons/" + w[1]));
                check(helper, item != null && item.builtInRegistryHolder().is(tag), name + " が、" + w[1] + " の武器のタグに入っていません");
            }
        }
        for (String[] a : armor) {
            for (int k = 1; k <= 4; k++) {
                checkItem(helper, gear, recipes, prefix + "_" + a[0] + "_" + a[k], SLOTS[k], a[0], level, generation, WorkshopType.ARMOR);
            }
        }
    }

    private static void checkItem(GameTestHelper helper, EquipmentDefs.Snapshot gear, List<WorkshopRecipe> recipes, String name, GearSlot slot,
                                  String job, int level, int generation, WorkshopType workshop) {
        EquipmentDef def = gear.get(AmemaruMod.id(name));
        check(helper, def != null, name + " の定義がありません");
        check(helper, def.slot() == slot && def.jobs().equals(List.of(AmemaruMod.id(job))),
                name + " の場所か職業が違います：" + def.slot().id() + "・" + def.jobs());
        check(helper, def.requiredLevel() == level && def.generation() == generation && def.rarity() == Rarity.COMMON && !def.rare(),
                name + " が、Lv" + level + "・第" + generation + "世代・コモンの工房の品ではありません");
        WorkshopRecipe recipe = recipes.stream().filter(r -> r.getId().getPath().equals("workshop/" + name)
                || r.getId().getPath().endsWith("/" + name) || r.getId().getPath().equals(name)).findFirst().orElse(null);
        check(helper, recipe != null && recipe.workshop() == workshop, name + " を、" + workshop.id() + " の工房で作れません");
        int cap = ProductionRules.current().cap(generation);
        check(helper, recipe.mastery() <= cap, name + " の熟練度（" + recipe.mastery() + "）が、第" + generation + "章の上限（" + cap
                + "）より高く、その階にいるうちに作れません");
        if (generation >= 2) {
            ResourceLocation part = AmemaruMod.id(workshop == WorkshopType.WEAPON ? "crystal_filigree" : "reinforcement_fitting");
            check(helper, recipe.ingredients().stream().anyMatch(c -> c.item().equals(part)),
                    name + " に、別の生産職の部品（" + part + "）がありません");
        }
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
