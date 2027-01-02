package jp.amemaru.lostconnection.core.registry;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.item.ItemManifest;
import jp.amemaru.lostconnection.item.ResetItem;
import jp.amemaru.lostconnection.item.TrainingDummyItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * アイテムの登録。
 *
 * <p>装備・アクセサリー・素材・結晶果は、Modに同梱した {@code amemaru/item_types.json} から起動時に登録する
 * （{@link ItemManifest}。Phase 0-B 4.3）。数値はデータパックの装備・アクセサリーの定義から読む。
 * そのほかのアイテム（やり直しのアイテム・転職の証・訓練人形・ブロック・敵を呼ぶ卵）は、ここに直接書く。</p>
 */
public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, AmemaruMod.MOD_ID);

    /** 同梱のJSONから登録した装備・アクセサリー・素材・結晶果。 */
    public static final ItemManifest MANIFEST = ItemManifest.load(ITEMS);

    // ---- 見習い装備（Phase 2。今は同梱のJSONから登録する装備の一つ）
    public static final RegistryObject<Item> APPRENTICE_SWORD = MANIFEST.get("apprentice_sword");
    public static final RegistryObject<Item> APPRENTICE_GREATSWORD = MANIFEST.get("apprentice_greatsword");
    public static final RegistryObject<Item> APPRENTICE_SHIELD = MANIFEST.get("apprentice_shield");
    public static final RegistryObject<Item> APPRENTICE_STAFF = MANIFEST.get("apprentice_staff");

    // ---- コードから使う素材
    public static final RegistryObject<Item> CRYSTAL_SHARD = MANIFEST.get("crystal_shard");

    // ---- やり直し・転職
    public static final RegistryObject<Item> FORGET_WATER = ITEMS.register("forget_water", () ->
            new ResetItem(ResetItem.Kind.STATS, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> BLANK_OATH = ITEMS.register("blank_oath", () ->
            new ResetItem(ResetItem.Kind.SKILLS, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> JOB_CHANGE_TOKEN = ITEMS.register("job_change_token", () ->
            new Item(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    // 12月21日：度数の高いお酒（ギルドの酒場の主人グスタフが売る。カジノの前の「酒に飲まれたギャンブラー」に渡すと、その日の当たり台のヒント）
    public static final RegistryObject<Item> STRONG_LIQUOR = ITEMS.register("strong_liquor", () ->
            new jp.amemaru.lostconnection.item.StrongLiquorItem(new Item.Properties().stacksTo(16)));

    // ---- 訓練と施設
    public static final RegistryObject<Item> TRAINING_DUMMY = ITEMS.register("training_dummy", () ->
            new TrainingDummyItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> OATH_CRYSTAL = ITEMS.register("oath_crystal", () ->
            new BlockItem(ModBlocks.OATH_CRYSTAL.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> WEAPON_WORKBENCH = ITEMS.register("weapon_workbench", () ->
            new BlockItem(ModBlocks.WEAPON_WORKBENCH.get(), new Item.Properties()));
    public static final RegistryObject<Item> ARMOR_WORKBENCH = ITEMS.register("armor_workbench", () ->
            new BlockItem(ModBlocks.ARMOR_WORKBENCH.get(), new Item.Properties()));
    public static final RegistryObject<Item> ACCESSORY_WORKBENCH = ITEMS.register("accessory_workbench", () ->
            new BlockItem(ModBlocks.ACCESSORY_WORKBENCH.get(), new Item.Properties()));

    // ---- Phase 5：塔の階・大結晶・街の家のブロック（管理者・建築係が置く）
    public static final RegistryObject<Item> TOWER_PILLAR = ITEMS.register("tower_pillar", () ->
            new BlockItem(ModBlocks.TOWER_PILLAR.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> FLOOR_SEAL = ITEMS.register("floor_seal", () ->
            new BlockItem(ModBlocks.FLOOR_SEAL.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> TOWER_SWITCH = ITEMS.register("tower_switch", () ->
            new BlockItem(ModBlocks.TOWER_SWITCH.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> TOWER_GATE = ITEMS.register("tower_gate", () ->
            new BlockItem(ModBlocks.TOWER_GATE.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> TOWER_CHEST = ITEMS.register("tower_chest", () ->
            new BlockItem(ModBlocks.TOWER_CHEST.get(), new Item.Properties().rarity(Rarity.RARE)));

    // Phase 8 その1：2階の仕掛けのブロック（管理者が置き直すとき用）
    public static final RegistryObject<Item> FOREST_BELL = ITEMS.register("forest_bell", () ->
            new BlockItem(ModBlocks.FOREST_BELL.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> KNOT_POST = ITEMS.register("knot_post", () ->
            new BlockItem(ModBlocks.KNOT_POST.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> WAYPOINT = ITEMS.register("waypoint", () ->
            new BlockItem(ModBlocks.WAYPOINT.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> TRAVEL_STONE = ITEMS.register("travel_stone", () ->
            new BlockItem(ModBlocks.TRAVEL_STONE.get(), new Item.Properties().rarity(Rarity.RARE)));
    // Phase 8 その2：3階の仕掛けのブロック
    public static final RegistryObject<Item> FLOODGATE_VALVE = ITEMS.register("floodgate_valve", () ->
            new BlockItem(ModBlocks.FLOODGATE_VALVE.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> STORAGE_ACCESS = ITEMS.register("storage_access", () ->
            new BlockItem(ModBlocks.STORAGE_ACCESS.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> SHOP_COUNTER = ITEMS.register("shop_counter", () ->
            new BlockItem(ModBlocks.SHOP_COUNTER.get(), new Item.Properties().rarity(Rarity.RARE)));
    /** 市場の手帳（Phase 6）：右クリックで、街のどこからでも取引所の画面を開く。ギルドの受付（リリア）でもらえる */
    public static final RegistryObject<Item> MARKET_NOTEBOOK = ITEMS.register("market_notebook", () ->
            new jp.amemaru.lostconnection.item.MarketNotebookItem(new Item.Properties().stacksTo(1)));
    /** 記録帳（Phase 6 その3）：見つけた古代記録と、階ごとの収集率。エルネストから受け取る */
    public static final RegistryObject<Item> RECORD_BOOK = ITEMS.register("record_book", () ->
            new jp.amemaru.lostconnection.item.RecordBookItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    /** NPCゆかりの小物（Phase 6 その3。親密度4「親友」で受け取る。1月2日から、左手に持つと効果が出る） */
    public static final RegistryObject<Item> KEEPSAKE_LILIA = keepsake("keepsake_lilia");
    public static final RegistryObject<Item> KEEPSAKE_GARD = keepsake("keepsake_gard");
    public static final RegistryObject<Item> KEEPSAKE_DORAN = keepsake("keepsake_doran");
    public static final RegistryObject<Item> KEEPSAKE_SERENA = keepsake("keepsake_serena");
    public static final RegistryObject<Item> KEEPSAKE_ERNESTO = keepsake("keepsake_ernesto");
    public static final RegistryObject<Item> KEEPSAKE_NOA = keepsake("keepsake_noa");
    /** 12月21日：週ごとの全員納品の記念品（Phase 0-A 15章。達すると全員に配る。1月2日から、左手に持つと効果が出る） */
    public static final RegistryObject<Item> MEMENTO_MONUMENT = memento("memento_monument");
    public static final RegistryObject<Item> MEMENTO_GREAT_FORGE = memento("memento_great_forge");
    public static final RegistryObject<Item> MEMENTO_GARLAND = memento("memento_garland");
    public static final RegistryObject<Item> LOST_BLANK = ITEMS.register("lost_blank", () ->
            new BlockItem(ModBlocks.LOST_BLANK.get(), new Item.Properties()));
    public static final RegistryObject<Item> MEMORY_STONE = ITEMS.register("memory_stone", () ->
            new BlockItem(ModBlocks.MEMORY_STONE.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> HOUSE_DOOR_SPRUCE = ITEMS.register("house_door_spruce", () ->
            new net.minecraft.world.item.DoubleHighBlockItem(ModBlocks.HOUSE_DOOR_SPRUCE.get(), new Item.Properties()));
    public static final RegistryObject<Item> HOUSE_DOOR_DARK_OAK = ITEMS.register("house_door_dark_oak", () ->
            new net.minecraft.world.item.DoubleHighBlockItem(ModBlocks.HOUSE_DOOR_DARK_OAK.get(), new Item.Properties()));

    // ---- 敵を呼ぶ卵（管理者・建築係が置く。Phase 3）
    public static final RegistryObject<Item> TSUNOMOFU_SPAWN_EGG = ITEMS.register("tsunomofu_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.TSUNOMOFU, 0xF3EBDD, 0xB58A5C, new Item.Properties()));
    public static final RegistryObject<Item> ISHIKURE_SOLDIER_SPAWN_EGG = ITEMS.register("ishikure_soldier_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.ISHIKURE_SOLDIER, 0x8C8A7E, 0x6FB3A8, new Item.Properties()));
    public static final RegistryObject<Item> CRYSTAL_BEE_SPAWN_EGG = ITEMS.register("crystal_bee_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.CRYSTAL_BEE, 0x8FD3FF, 0xE8C15A, new Item.Properties()));
    public static final RegistryObject<Item> KAKEKIBA_WOLF_SPAWN_EGG = ITEMS.register("kakekiba_wolf_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.KAKEKIBA_WOLF, 0x5B6270, 0xF4F7FB, new Item.Properties()));
    // Phase 8 その1：2階の敵
    public static final RegistryObject<Item> MAYOI_BI_SPAWN_EGG = ITEMS.register("mayoi_bi_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.MAYOI_BI, 0xFFF2B0, 0x9FE0C8, new Item.Properties()));
    public static final RegistryObject<Item> JUHIHEI_SPAWN_EGG = ITEMS.register("juhihei_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.JUHIHEI, 0x6B4E32, 0x6E8E3A, new Item.Properties()));
    public static final RegistryObject<Item> POKODAKE_SPAWN_EGG = ITEMS.register("pokodake_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.POKODAKE, 0xB0503A, 0xE8E0C8, new Item.Properties()));
    public static final RegistryObject<Item> HAKAGE_KITSUNE_SPAWN_EGG = ITEMS.register("hakage_kitsune_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.HAKAGE_KITSUNE, 0x3E5A2E, 0xC86E2E, new Item.Properties()));

    // Phase 8 その2：3階の敵
    public static final RegistryObject<Item> SUIMON_NEZUMI_SPAWN_EGG = ITEMS.register("suimon_nezumi_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.SUIMON_NEZUMI, 0x6E6A66, 0xC9A27E, new Item.Properties()));
    public static final RegistryObject<Item> YODOMI_SLIME_SPAWN_EGG = ITEMS.register("yodomi_slime_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.YODOMI_SLIME, 0x3E5A55, 0x7FB3A6, new Item.Properties()));
    public static final RegistryObject<Item> SOUJIKIHEI_SPAWN_EGG = ITEMS.register("soujikihei_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.SOUJIKIHEI, 0x8A6A3A, 0x4FA3B8, new Item.Properties()));
    public static final RegistryObject<Item> KIBA_NAMAZU_SPAWN_EGG = ITEMS.register("kiba_namazu_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.KIBA_NAMAZU, 0x3B4A3E, 0xE8E0C8, new Item.Properties()));
    public static final RegistryObject<Item> HYDRAM_SPAWN_EGG = ITEMS.register("hydram_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.HYDRAM, 0x6B7A86, 0x48C8FF, new Item.Properties()));

    // 11月24日：4階の敵
    public static final RegistryObject<Item> SILENT_STATUE_SPAWN_EGG = ITEMS.register("silent_statue_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.SILENT_STATUE, 0xD8D3C4, 0x7E786C, new Item.Properties()));
    public static final RegistryObject<Item> PRAYER_ECHO_SPAWN_EGG = ITEMS.register("prayer_echo_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.PRAYER_ECHO, 0xF4EEDC, 0xDCBC64, new Item.Properties()));
    public static final RegistryObject<Item> CRYSTAL_BEETLE_SPAWN_EGG = ITEMS.register("crystal_beetle_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.CRYSTAL_BEETLE, 0x2A3442, 0x97C3C9, new Item.Properties()));
    public static final RegistryObject<Item> BROKEN_BEAST_SPAWN_EGG = ITEMS.register("broken_beast_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.BROKEN_BEAST, 0xE0DACB, 0xDCBC64, new Item.Properties()));
    public static final RegistryObject<Item> CANTARE_SPAWN_EGG = ITEMS.register("cantare_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.CANTARE, 0xF4EEDC, 0x8478C0, new Item.Properties()));
    public static final RegistryObject<Item> WATCHER_SPAWN_EGG = ITEMS.register("watcher_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.WATCHER, 0xE8D9A8, 0xC8342C, new Item.Properties()));
    public static final RegistryObject<Item> SENTINEL_SPAWN_EGG = ITEMS.register("sentinel_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.SENTINEL, 0xD8D4C8, 0x3E8C6E, new Item.Properties()));
    public static final RegistryObject<Item> REPAIR_DRONE_SPAWN_EGG = ITEMS.register("repair_drone_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.REPAIR_DRONE, 0xA07A3C, 0x5CE0A4, new Item.Properties()));
    public static final RegistryObject<Item> ANCIENT_GUARDIAN_SPAWN_EGG = ITEMS.register("ancient_guardian_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.ANCIENT_GUARDIAN, 0xE6E2D6, 0x4CD69A, new Item.Properties()));
    // 11月25日：6階「凍結した村」
    public static final RegistryObject<Item> FROST_WOLF_SPAWN_EGG = ITEMS.register("frost_wolf_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.FROST_WOLF, 0xE6F0F8, 0x7A8EA6, new Item.Properties()));
    public static final RegistryObject<Item> STATUE_ECHO_SPAWN_EGG = ITEMS.register("statue_echo_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.STATUE_ECHO, 0xD6E8F6, 0x9CC8E8, new Item.Properties()));
    public static final RegistryObject<Item> FROST_BIRD_SPAWN_EGG = ITEMS.register("frost_bird_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.FROST_BIRD, 0xF2F7FC, 0x5A8EBA, new Item.Properties()));
    public static final RegistryObject<Item> FROST_BEAR_SPAWN_EGG = ITEMS.register("frost_bear_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.FROST_BEAR, 0xD0E0EE, 0x2A344A, new Item.Properties()));
    public static final RegistryObject<Item> ORDO_SPAWN_EGG = ITEMS.register("ordo_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.ORDO, 0x2A3A62, 0x9FD8FF, new Item.Properties()));
    // 11月25日：7階
    public static final RegistryObject<Item> MIMIC_SPAWN_EGG = ITEMS.register("mimic_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.MIMIC, 0xE8EEF5, 0x8C9AAE, new Item.Properties()));
    public static final RegistryObject<Item> ICE_STAG_SPAWN_EGG = ITEMS.register("ice_stag_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.ICE_STAG, 0xB6CADC, 0x9CC8E8, new Item.Properties()));
    public static final RegistryObject<Item> ICICLE_BAT_SPAWN_EGG = ITEMS.register("icicle_bat_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.ICICLE_BAT, 0x2A344A, 0xBEDDF4, new Item.Properties()));
    public static final RegistryObject<Item> BLIZZARD_SPIRIT_SPAWN_EGG = ITEMS.register("blizzard_spirit_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.BLIZZARD_SPIRIT, 0xF2F7FC, 0xB6A0E0, new Item.Properties()));
    public static final RegistryObject<Item> REFLECTA_SPAWN_EGG = ITEMS.register("reflecta_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.REFLECTA, 0xDDEEFA, 0xC7A6F0, new Item.Properties()));
    // 11月25日：8階
    public static final RegistryObject<Item> SILENT_FISH_SPAWN_EGG = ITEMS.register("silent_fish_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.SILENT_FISH, 0xE6ECF2, 0x2C3A52, new Item.Properties()));
    public static final RegistryObject<Item> VOICE_EATER_SPAWN_EGG = ITEMS.register("voice_eater_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.VOICE_EATER, 0xD8DEE8, 0x3FA7B8, new Item.Properties()));
    public static final RegistryObject<Item> FROST_CRANE_SPAWN_EGG = ITEMS.register("frost_crane_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.FROST_CRANE, 0xF4F6FA, 0x20242E, new Item.Properties()));
    public static final RegistryObject<Item> FOG_WRAITH_SPAWN_EGG = ITEMS.register("fog_wraith_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.FOG_WRAITH, 0xB9C3CF, 0x6D7A8C, new Item.Properties()));
    public static final RegistryObject<Item> MUNE_SPAWN_EGG = ITEMS.register("mune_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.MUNE, 0xEEF2F6, 0x8FD8E8, new Item.Properties()));
    // 11月28日：9階「氷結した王城」
    public static final RegistryObject<Item> FROZEN_GUARD_SPAWN_EGG = ITEMS.register("frozen_guard_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.FROZEN_GUARD, 0xB8D4EC, 0x2E4A86, new Item.Properties()));
    public static final RegistryObject<Item> ICE_CAVALRY_SPAWN_EGG = ITEMS.register("ice_cavalry_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.ICE_CAVALRY, 0xD6E6F4, 0x3A5C9A, new Item.Properties()));
    public static final RegistryObject<Item> SHELF_WRAITH_SPAWN_EGG = ITEMS.register("shelf_wraith_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.SHELF_WRAITH, 0xE8E2D0, 0x6C86B8, new Item.Properties()));
    public static final RegistryObject<Item> FROST_HOUND_SPAWN_EGG = ITEMS.register("frost_hound_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.FROST_HOUND, 0xDCE4EC, 0x2C4C8C, new Item.Properties()));
    public static final RegistryObject<Item> FORGOTTEN_MAID_SPAWN_EGG = ITEMS.register("forgotten_maid_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.FORGOTTEN_MAID, 0xF4F2EE, 0x2A2E3E, new Item.Properties()));
    public static final RegistryObject<Item> VALGRIM_SPAWN_EGG = ITEMS.register("valgrim_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.VALGRIM, 0xC4DCF2, 0x1E3670, new Item.Properties()));
    // 11月30日：10階
    public static final RegistryObject<Item> FORGOTTEN_ATTENDANT_SPAWN_EGG = ITEMS.register("forgotten_attendant_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.FORGOTTEN_ATTENDANT, 0xF2F4F8, 0x8C9AB4, new Item.Properties()));
    public static final RegistryObject<Item> ICE_BUD_SPAWN_EGG = ITEMS.register("ice_bud_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.ICE_BUD, 0xBFE6FF, 0x7FD8C0, new Item.Properties()));
    public static final RegistryObject<Item> MEMORY_EATER_SPAWN_EGG = ITEMS.register("memory_eater_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.MEMORY_EATER, 0xF6F4FA, 0xB89CE8, new Item.Properties()));
    public static final RegistryObject<Item> FORGOTTEN_QUEEN_SPAWN_EGG = ITEMS.register("forgotten_queen_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.FORGOTTEN_QUEEN, 0xEAF2FA, 0x7AE0B8, new Item.Properties()));
    // 11月30日：街の襲撃（ロストの軍勢）
    public static final RegistryObject<Item> LOST_SOLDIER_SPAWN_EGG = ITEMS.register("lost_soldier_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.LOST_SOLDIER, 0xE8ECF2, 0x6A7080, new Item.Properties()));
    public static final RegistryObject<Item> LAMP_SNUFFER_SPAWN_EGG = ITEMS.register("lamp_snuffer_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.LAMP_SNUFFER, 0xF4F6FA, 0x4A4E5C, new Item.Properties()));
    public static final RegistryObject<Item> PILLAR_GNAWER_SPAWN_EGG = ITEMS.register("pillar_gnawer_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.PILLAR_GNAWER, 0xD8DCE4, 0x5A5F6E, new Item.Properties()));
    public static final RegistryObject<Item> MIST_ARCHER_SPAWN_EGG = ITEMS.register("mist_archer_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.MIST_ARCHER, 0xECEFF4, 0x8A96A8, new Item.Properties()));
    public static final RegistryObject<Item> LOST_HERALD_SPAWN_EGG = ITEMS.register("lost_herald_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.LOST_HERALD, 0xF6F7FA, 0xA8B4C8, new Item.Properties()));
    // 11月30日：11階「灼熱の坑道」
    public static final RegistryObject<Item> DRILL_GOLEM_SPAWN_EGG = ITEMS.register("drill_golem_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.DRILL_GOLEM, 0x373130, 0xCCA04C, new Item.Properties()));
    public static final RegistryObject<Item> LAVA_LIZARD_SPAWN_EGG = ITEMS.register("lava_lizard_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.LAVA_LIZARD, 0x1C1624, 0xE25A14, new Item.Properties()));
    public static final RegistryObject<Item> FIRE_BAT_SPAWN_EGG = ITEMS.register("fire_bat_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.FIRE_BAT, 0x4A1C12, 0xFFB458, new Item.Properties()));
    public static final RegistryObject<Item> MINER_ECHO_SPAWN_EGG = ITEMS.register("miner_echo_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.MINER_ECHO, 0x5A4E44, 0xD6F0FF, new Item.Properties()));
    public static final RegistryObject<Item> BURST_ROCK_SPAWN_EGG = ITEMS.register("burst_rock_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.BURST_ROCK, 0x4A4644, 0xFFE070, new Item.Properties()));
    public static final RegistryObject<Item> GRAND_BORER_SPAWN_EGG = ITEMS.register("grand_borer_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.GRAND_BORER, 0x2A2626, 0xFF8A3A, new Item.Properties()));
    // 12月1日：12階「溶岩の工房」
    public static final RegistryObject<Item> AUTO_HAMMER_SPAWN_EGG = ITEMS.register("auto_hammer_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.AUTO_HAMMER, 0x2C2A2A, 0xC9A04A, new Item.Properties()));
    public static final RegistryObject<Item> MOLTEN_SLIME_SPAWN_EGG = ITEMS.register("molten_slime_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.MOLTEN_SLIME, 0xE0601C, 0xFFD27A, new Item.Properties()));
    public static final RegistryObject<Item> MOLD_KNIGHT_SPAWN_EGG = ITEMS.register("mold_knight_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.MOLD_KNIGHT, 0x25232A, 0xB08A4A, new Item.Properties()));
    public static final RegistryObject<Item> SPARK_SPRITE_SPAWN_EGG = ITEMS.register("spark_sprite_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.SPARK_SPRITE, 0xFFC24A, 0xFF6A1A, new Item.Properties()));
    public static final RegistryObject<Item> FORGE_HOUND_SPAWN_EGG = ITEMS.register("forge_hound_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.FORGE_HOUND, 0x332B28, 0xFF7A2A, new Item.Properties()));
    public static final RegistryObject<Item> FORGEHEART_SPAWN_EGG = ITEMS.register("forgeheart_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.FORGEHEART, 0x1E1C1E, 0xFF5A1E, new Item.Properties()));
    // 12月1日：13階「崩壊した研究都市」
    public static final RegistryObject<Item> WARDEN_SPAWN_EGG = ITEMS.register("warden_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.WARDEN, 0xE6E8EC, 0x4AA8E0, new Item.Properties()));
    public static final RegistryObject<Item> FAILED_CHIMERA_SPAWN_EGG = ITEMS.register("failed_chimera_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.FAILED_CHIMERA, 0x7A6A5A, 0xF4F4F4, new Item.Properties()));
    public static final RegistryObject<Item> LOG_GHOST_SPAWN_EGG = ITEMS.register("log_ghost_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.LOG_GHOST, 0xF0F2F6, 0x7EC8FF, new Item.Properties()));
    public static final RegistryObject<Item> OBSERVER_ORB_SPAWN_EGG = ITEMS.register("observer_orb_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.OBSERVER_ORB, 0xDDE2EA, 0x3E9CE0, new Item.Properties()));
    public static final RegistryObject<Item> ARCHIVIST_SPAWN_EGG = ITEMS.register("archivist_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.ARCHIVIST, 0x2A2E3A, 0x7EC8FF, new Item.Properties()));
    // 12月1日：14階「封印された実験区画」
    public static final RegistryObject<Item> ISOLATOR_SPAWN_EGG = ITEMS.register("isolator_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.ISOLATOR, 0xE8ECF0, 0xFF5A4A, new Item.Properties()));
    public static final RegistryObject<Item> UNISON_SPAWN_EGG = ITEMS.register("unison_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.UNISON, 0xF4F6FA, 0x7EC8FF, new Item.Properties()));
    public static final RegistryObject<Item> ALARM_DRONE_SPAWN_EGG = ITEMS.register("alarm_drone_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.ALARM_DRONE, 0x3A3E48, 0xFF3A2A, new Item.Properties()));
    public static final RegistryObject<Item> LACUNA_MASS_SPAWN_EGG = ITEMS.register("lacuna_mass_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.LACUNA_MASS, 0xFFFFFF, 0xC8D0DC, new Item.Properties()));
    public static final RegistryObject<Item> CHORUS_SPAWN_EGG = ITEMS.register("chorus_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.CHORUS, 0xE6ECF4, 0x9AD8FF, new Item.Properties()));
    // 12月1日：15階「召喚装置の中枢」
    public static final RegistryObject<Item> SEVERING_BLADE_SPAWN_EGG = ITEMS.register("severing_blade_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.SEVERING_BLADE, 0xF4F6FA, 0x1A1A20, new Item.Properties()));
    public static final RegistryObject<Item> INNOCENT_SENTRY_SPAWN_EGG = ITEMS.register("innocent_sentry_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.INNOCENT_SENTRY, 0xFFFFFF, 0xC8D0DC, new Item.Properties()));
    public static final RegistryObject<Item> RUNAWAY_OBSERVER_SPAWN_EGG = ITEMS.register("runaway_observer_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.RUNAWAY_OBSERVER, 0x2A3A44, 0x6EDCCB, new Item.Properties()));
    public static final RegistryObject<Item> EXECUTOR_SPAWN_EGG = ITEMS.register("executor_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.EXECUTOR, 0xF4F6FA, 0x2A2A30, new Item.Properties()));
    /** 16階（12月6日）。 */
    public static final RegistryObject<Item> WING_SOLDIER_SPAWN_EGG = ITEMS.register("wing_soldier_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.WING_SOLDIER, 0xF2EEDC, 0xE6C27A, new Item.Properties()));
    public static final RegistryObject<Item> CLOUD_WHALE_SPAWN_EGG = ITEMS.register("cloud_whale_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.CLOUD_WHALE, 0xF4F8FF, 0x9CC8EE, new Item.Properties()));
    public static final RegistryObject<Item> GALE_ECHO_SPAWN_EGG = ITEMS.register("gale_echo_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.GALE_ECHO, 0xBFE8F4, 0x6AB8D8, new Item.Properties()));
    public static final RegistryObject<Item> WHITE_HERALD_SPAWN_EGG = ITEMS.register("white_herald_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.WHITE_HERALD, 0xFFFFFF, 0xC8D0DC, new Item.Properties()));
    public static final RegistryObject<Item> HEAVEN_WING_SPAWN_EGG = ITEMS.register("heaven_wing_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.HEAVEN_WING, 0xFFF4DC, 0xB8C2D2, new Item.Properties()));
    // 12月6日：17階「記憶の庭園」
    public static final RegistryObject<Item> GARDEN_DOLL_SPAWN_EGG = ITEMS.register("garden_doll_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.GARDEN_DOLL, 0xF2E6D8, 0x6E8C5A, new Item.Properties()));
    public static final RegistryObject<Item> MEMORY_MOTH_SPAWN_EGG = ITEMS.register("memory_moth_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.MEMORY_MOTH, 0xE8C8F0, 0x7A5C9C, new Item.Properties()));
    public static final RegistryObject<Item> THORN_ECHO_SPAWN_EGG = ITEMS.register("thorn_echo_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.THORN_ECHO, 0x4A3A44, 0xC86A8C, new Item.Properties()));
    public static final RegistryObject<Item> WHITE_BLOOM_SPAWN_EGG = ITEMS.register("white_bloom_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.WHITE_BLOOM, 0xFFFFFF, 0xD8DCE4, new Item.Properties()));
    public static final RegistryObject<Item> HANAMORI_SPAWN_EGG = ITEMS.register("hanamori_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.HANAMORI, 0xF6EEE4, 0xD88AA8, new Item.Properties()));
    // 12月7日：18階「神域の神殿」
    public static final RegistryObject<Item> TEMPLE_KNIGHT_SPAWN_EGG = ITEMS.register("temple_knight_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.TEMPLE_KNIGHT, 0xF4F2EC, 0xD8B45A, new Item.Properties()));
    public static final RegistryObject<Item> OATH_STATUE_SPAWN_EGG = ITEMS.register("oath_statue_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.OATH_STATUE, 0xB8B6B0, 0x7A7870, new Item.Properties()));
    public static final RegistryObject<Item> SILENT_PRIEST_SPAWN_EGG = ITEMS.register("silent_priest_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.SILENT_PRIEST, 0xC8CCD4, 0x5A5E6A, new Item.Properties()));
    public static final RegistryObject<Item> LIGHT_EATER_SPAWN_EGG = ITEMS.register("light_eater_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.LIGHT_EATER, 0xE8E4F0, 0x4A4258, new Item.Properties()));
    public static final RegistryObject<Item> DOUBT_SHADOW_SPAWN_EGG = ITEMS.register("doubt_shadow_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.DOUBT_SHADOW, 0xFFFFFF, 0xE0E4EC, new Item.Properties()));
    public static final RegistryObject<Item> INQUIRER_SPAWN_EGG = ITEMS.register("inquirer_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.INQUIRER, 0xF6F4EE, 0xD8B45A, new Item.Properties()));
    // 12月7日：19階「リンク・コアの守護領域」
    public static final RegistryObject<Item> RING_WARDEN_SPAWN_EGG = ITEMS.register("ring_warden_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.RING_WARDEN, 0x2A2E3A, 0x7FD8E8, new Item.Properties()));
    public static final RegistryObject<Item> SEVER_VANGUARD_SPAWN_EGG = ITEMS.register("sever_vanguard_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.SEVER_VANGUARD, 0xF2F4F8, 0xC03A3A, new Item.Properties()));
    public static final RegistryObject<Item> WHITE_HOST_SPAWN_EGG = ITEMS.register("white_host_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.WHITE_HOST, 0xFFFFFF, 0xC8CCD8, new Item.Properties()));
    public static final RegistryObject<Item> GATE_CORE_SPAWN_EGG = ITEMS.register("gate_core_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.GATE_CORE, 0x101420, 0x8EE8FF, new Item.Properties()));
    public static final RegistryObject<Item> SEVER_KEEPER_SPAWN_EGG = ITEMS.register("sever_keeper_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.SEVER_KEEPER, 0x1C1E26, 0xD8443A, new Item.Properties()));
    public static final RegistryObject<Item> OBLIVION_KEEPER_SPAWN_EGG = ITEMS.register("oblivion_keeper_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.OBLIVION_KEEPER, 0x1C1E26, 0xF4F6FF, new Item.Properties()));
    public static final RegistryObject<Item> SILENCE_KEEPER_SPAWN_EGG = ITEMS.register("silence_keeper_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.SILENCE_KEEPER, 0x1C1E26, 0x8CA4E8, new Item.Properties()));
    public static final RegistryObject<Item> NULL_KEEPER_SPAWN_EGG = ITEMS.register("null_keeper_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.NULL_KEEPER, 0x1C1E26, 0xB0B0B8, new Item.Properties()));
    // 12月7日：20階「世界の中枢」
    public static final RegistryObject<Item> WHITE_KIN_SPAWN_EGG = ITEMS.register("white_kin_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.WHITE_KIN, 0xF4F5F8, 0xB8BCC8, new Item.Properties()));
    public static final RegistryObject<Item> ZERO_KIN_SPAWN_EGG = ITEMS.register("zero_kin_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.ZERO_KIN, 0xF4F5F8, 0x50505A, new Item.Properties()));
    public static final RegistryObject<Item> WHITE_COLOSSUS_SPAWN_EGG = ITEMS.register("white_colossus_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.WHITE_COLOSSUS, 0xE4E6EC, 0x8A8E98, new Item.Properties()));
    public static final RegistryObject<Item> SEVER_PROJECTION_SPAWN_EGG = ITEMS.register("sever_projection_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.SEVER_PROJECTION, 0xF6F6F4, 0xD8443A, new Item.Properties()));
    public static final RegistryObject<Item> OBLIVION_PROJECTION_SPAWN_EGG = ITEMS.register("oblivion_projection_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.OBLIVION_PROJECTION, 0xF6F6F4, 0xE6D8A8, new Item.Properties()));
    public static final RegistryObject<Item> SILENCE_PROJECTION_SPAWN_EGG = ITEMS.register("silence_projection_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.SILENCE_PROJECTION, 0xF6F6F4, 0x8CA4E8, new Item.Properties()));
    public static final RegistryObject<Item> ZERO_PROJECTION_SPAWN_EGG = ITEMS.register("zero_projection_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.ZERO_PROJECTION, 0xF6F6F4, 0x3A3A44, new Item.Properties()));
    // 12月7日（その19の2）：NULL・白の軍勢の兵・白の軍勢の大旗手
    public static final RegistryObject<Item> NULL_BODY_SPAWN_EGG = ITEMS.register("null_body_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.NULL_BODY, 0xFAFAF8, 0x101014, new Item.Properties()));
    public static final RegistryObject<Item> WHITE_RAIDER_SPAWN_EGG = ITEMS.register("white_raider_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.WHITE_RAIDER, 0xE8EAF0, 0xB8BCC8, new Item.Properties()));
    public static final RegistryObject<Item> WHITE_STANDARD_SPAWN_EGG = ITEMS.register("white_standard_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.WHITE_STANDARD, 0xE8EAF0, 0xD8C690, new Item.Properties()));
    /**
     * 循環路の光の糸（19階の糸の泉で受け取り、循環路の上を運んで結節につなぐ。日が変わると切れる）。16階の素材「光の糸」
     * （{@code light_thread}）とは別の品（IDが重ならないように {@code circuit_thread}）。
     */
    public static final RegistryObject<Item> CIRCUIT_THREAD = ITEMS.register("circuit_thread", () ->
            new jp.amemaru.lostconnection.tower.core.LightThreadItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    /** 誓いの欠片（18階の欠片の祠で受け取り、誓いの碑にはめる。日が変わると石のかけらに戻る）。 */
    public static final RegistryObject<Item> OATH_FRAGMENT = ITEMS.register("oath_fragment", () ->
            new jp.amemaru.lostconnection.tower.sanctum.OathFragmentItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    /** 冷却材の瓶（12階の冷却材のタンクで汲む。投げると割れて、まわりを冷やす）。 */
    public static final RegistryObject<Item> COOLANT_FLASK = ITEMS.register("coolant_flask", () ->
            new jp.amemaru.lostconnection.tower.forge.CoolantFlaskItem(new Item.Properties().stacksTo(4)));
    /** 補給の荷（街の襲撃。補給所で受け取り、前線の箱へ入れる。襲撃が終わると消える）。 */
    public static final RegistryObject<Item> SUPPLY_PACK = ITEMS.register("supply_pack", () ->
            new jp.amemaru.lostconnection.raid.SupplyPackItem(new Item.Properties().stacksTo(1)));
    /** 襲撃の記章（街の襲撃の記念品。何回目・守りきったかを刻む）。 */
    public static final RegistryObject<Item> RAID_BADGE = ITEMS.register("raid_badge", () ->
            new jp.amemaru.lostconnection.raid.RaidBadgeItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    // 11月24日：5階の結び台
    public static final RegistryObject<Item> BINDING_DAIS = ITEMS.register("binding_dais", () ->
            new BlockItem(ModBlocks.BINDING_DAIS.get(), new Item.Properties().rarity(Rarity.RARE)));
    // 11月24日：4階の仕掛けのブロック
    // 11月25日：6階の熱の炉と、凍った村人の氷像
    public static final RegistryObject<Item> VILLAGE_HEARTH = ITEMS.register("village_hearth", () ->
            new BlockItem(ModBlocks.VILLAGE_HEARTH.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> VILLAGE_STATUE = ITEMS.register("village_statue", () ->
            new BlockItem(ModBlocks.VILLAGE_STATUE.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> LIGHT_SPRING = ITEMS.register("light_spring", () ->
            new BlockItem(ModBlocks.LIGHT_SPRING.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> ICE_MIRROR = ITEMS.register("ice_mirror", () ->
            new BlockItem(ModBlocks.ICE_MIRROR.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> LIGHT_TARGET = ITEMS.register("light_target", () ->
            new BlockItem(ModBlocks.LIGHT_TARGET.get(), new Item.Properties().rarity(Rarity.RARE)));
    // 11月25日：8階
    public static final RegistryObject<Item> LAKE_ICE = ITEMS.register("lake_ice", () ->
            new BlockItem(ModBlocks.LAKE_ICE.get(), new Item.Properties()));
    public static final RegistryObject<Item> THIN_ICE = ITEMS.register("thin_ice", () ->
            new BlockItem(ModBlocks.THIN_ICE.get(), new Item.Properties()));
    public static final RegistryObject<Item> LAKE_BELL = ITEMS.register("lake_bell", () ->
            new BlockItem(ModBlocks.LAKE_BELL.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> SONG_STELE = ITEMS.register("song_stele", () ->
            new BlockItem(ModBlocks.SONG_STELE.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> LAKE_TABLET = ITEMS.register("lake_tablet", () ->
            new BlockItem(ModBlocks.LAKE_TABLET.get(), new Item.Properties().rarity(Rarity.RARE)));
    // 11月28日：9階
    public static final RegistryObject<Item> ROYAL_PORTRAIT = ITEMS.register("royal_portrait", () ->
            new BlockItem(ModBlocks.ROYAL_PORTRAIT.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAME_PLATE_STAND = ITEMS.register("name_plate_stand", () ->
            new BlockItem(ModBlocks.NAME_PLATE_STAND.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> LINEAGE_STELE = ITEMS.register("lineage_stele", () ->
            new BlockItem(ModBlocks.LINEAGE_STELE.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> LINEAGE_BOOK = ITEMS.register("lineage_book", () ->
            new BlockItem(ModBlocks.LINEAGE_BOOK.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> QUEEN_LETTER = ITEMS.register("queen_letter", () ->
            new BlockItem(ModBlocks.QUEEN_LETTER.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> STUDY_LATCH = ITEMS.register("study_latch", () ->
            new BlockItem(ModBlocks.STUDY_LATCH.get(), new Item.Properties().rarity(Rarity.RARE)));
    // 11月30日：10階「忘却の玉座」
    public static final RegistryObject<Item> MEMORY_LAMP = ITEMS.register("memory_lamp", () ->
            new BlockItem(ModBlocks.MEMORY_LAMP.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> WARMTH_BRAZIER = ITEMS.register("warmth_brazier", () ->
            new BlockItem(ModBlocks.WARMTH_BRAZIER.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> THRONE_SEAT = ITEMS.register("throne_seat", () ->
            new BlockItem(ModBlocks.THRONE_SEAT.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NULL_RELAY = ITEMS.register("null_relay", () ->
            new BlockItem(ModBlocks.NULL_RELAY.get(), new Item.Properties().rarity(Rarity.RARE)));
    /** 11階の分かれ道の切り替えの台（11月30日）。 */
    public static final RegistryObject<Item> TRACK_LEVER = ITEMS.register("track_lever", () ->
            new BlockItem(ModBlocks.TRACK_LEVER.get(), new Item.Properties().rarity(Rarity.RARE)));
    /** 12階の工房のブロック（12月1日）。 */
    public static final RegistryObject<Item> CONVEYOR_BELT = ITEMS.register("conveyor_belt", () ->
            new BlockItem(ModBlocks.CONVEYOR_BELT.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> COOLANT_TANK = ITEMS.register("coolant_tank", () ->
            new BlockItem(ModBlocks.COOLANT_TANK.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> COOLANT_VALVE = ITEMS.register("coolant_valve", () ->
            new BlockItem(ModBlocks.COOLANT_VALVE.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> FORGE_BELLOWS = ITEMS.register("forge_bellows", () ->
            new BlockItem(ModBlocks.FORGE_BELLOWS.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> FORGE_ANVIL = ITEMS.register("forge_anvil", () ->
            new BlockItem(ModBlocks.FORGE_ANVIL.get(), new Item.Properties().rarity(Rarity.RARE)));
    /** 13階の研究都市のブロック（12月1日）。 */
    public static final RegistryObject<Item> RECORD_FRAGMENT = ITEMS.register("record_fragment", () ->
            new BlockItem(ModBlocks.RECORD_FRAGMENT.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> RECONSTRUCTION_TERMINAL = ITEMS.register("reconstruction_terminal", () ->
            new BlockItem(ModBlocks.RECONSTRUCTION_TERMINAL.get(), new Item.Properties().rarity(Rarity.RARE)));
    /** 14階の実験区画のブロック（12月1日）。 */
    public static final RegistryObject<Item> SEAL_CONSOLE = ITEMS.register("seal_console", () ->
            new BlockItem(ModBlocks.SEAL_CONSOLE.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> RECORD_CONSOLE = ITEMS.register("record_console", () ->
            new BlockItem(ModBlocks.RECORD_CONSOLE.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> LACUNA_VENT = ITEMS.register("lacuna_vent", () ->
            new BlockItem(ModBlocks.LACUNA_VENT.get(), new Item.Properties().rarity(Rarity.RARE)));
    /** 15階の召喚装置の中枢のブロック（12月1日）。 */
    public static final RegistryObject<Item> KNOT_PEDESTAL = ITEMS.register("knot_pedestal", () ->
            new BlockItem(ModBlocks.KNOT_PEDESTAL.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> TABLET_RECESS = ITEMS.register("tablet_recess", () ->
            new BlockItem(ModBlocks.TABLET_RECESS.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> SUMMON_PEDESTAL = ITEMS.register("summon_pedestal", () ->
            new BlockItem(ModBlocks.SUMMON_PEDESTAL.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> OBSERVATION_PLATE = ITEMS.register("observation_plate", () ->
            new BlockItem(ModBlocks.OBSERVATION_PLATE.get(), new Item.Properties().rarity(Rarity.RARE)));
    /** 16階の天空の回廊のブロック（12月6日）。 */
    public static final RegistryObject<Item> BRIDGE_PEDESTAL = ITEMS.register("bridge_pedestal", () ->
            new BlockItem(ModBlocks.BRIDGE_PEDESTAL.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> HEAVEN_KEYHOLE = ITEMS.register("heaven_keyhole", () ->
            new BlockItem(ModBlocks.HEAVEN_KEYHOLE.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> LIGHT_BRIDGE = ITEMS.register("light_bridge", () ->
            new BlockItem(ModBlocks.LIGHT_BRIDGE.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> HEAVEN_GATE_PANEL = ITEMS.register("heaven_gate_panel", () ->
            new BlockItem(ModBlocks.HEAVEN_GATE_PANEL.get(), new Item.Properties().rarity(Rarity.RARE)));
    // 12月6日：17階「記憶の庭園」
    public static final RegistryObject<Item> MEMORY_FLOWER = ITEMS.register("memory_flower", () ->
            new BlockItem(ModBlocks.MEMORY_FLOWER.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> BUD_DOOR = ITEMS.register("bud_door", () ->
            new BlockItem(ModBlocks.BUD_DOOR.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> GARDEN_BASIN = ITEMS.register("garden_basin", () ->
            new BlockItem(ModBlocks.GARDEN_BASIN.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> BLOOM_FLOWER = ITEMS.register("bloom_flower", () ->
            new BlockItem(ModBlocks.BLOOM_FLOWER.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> GARDEN_RECORD = ITEMS.register("garden_record", () ->
            new BlockItem(ModBlocks.GARDEN_RECORD.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> GUARD_FLOWER = ITEMS.register("guard_flower", () ->
            new BlockItem(ModBlocks.GUARD_FLOWER.get(), new Item.Properties().rarity(Rarity.RARE)));
    // 12月7日：18階「神域の神殿」
    public static final RegistryObject<Item> OATH_SLOT = ITEMS.register("oath_slot", () ->
            new BlockItem(ModBlocks.OATH_SLOT.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> OATH_SHRINE = ITEMS.register("oath_shrine", () ->
            new BlockItem(ModBlocks.OATH_SHRINE.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> GRAVITY_GLYPH = ITEMS.register("gravity_glyph", () ->
            new BlockItem(ModBlocks.GRAVITY_GLYPH.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> BALANCE_PLATE = ITEMS.register("balance_plate", () ->
            new BlockItem(ModBlocks.BALANCE_PLATE.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> SANCTUM_DOOR = ITEMS.register("sanctum_door", () ->
            new BlockItem(ModBlocks.SANCTUM_DOOR.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> SANCTUM_RECORD = ITEMS.register("sanctum_record", () ->
            new BlockItem(ModBlocks.SANCTUM_RECORD.get(), new Item.Properties().rarity(Rarity.RARE)));
    // 12月7日：19階の仕掛けのブロック
    public static final RegistryObject<Item> THREAD_WELL = ITEMS.register("thread_well", () ->
            new BlockItem(ModBlocks.THREAD_WELL.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> THREAD_NODE = ITEMS.register("thread_node", () ->
            new BlockItem(ModBlocks.THREAD_NODE.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> CORE_CONDUIT = ITEMS.register("core_conduit", () ->
            new BlockItem(ModBlocks.CORE_CONDUIT.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> CORE_DOOR = ITEMS.register("core_door", () ->
            new BlockItem(ModBlocks.CORE_DOOR.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> GATE_SEAL = ITEMS.register("gate_seal", () ->
            new BlockItem(ModBlocks.GATE_SEAL.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> SILENT_BELL = ITEMS.register("silent_bell", () ->
            new BlockItem(ModBlocks.SILENT_BELL.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> CORE_RECORD = ITEMS.register("core_record", () ->
            new BlockItem(ModBlocks.CORE_RECORD.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> MURAL_PANEL = ITEMS.register("mural_panel", () ->
            new BlockItem(ModBlocks.MURAL_PANEL.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> SOUND_PLATE = ITEMS.register("sound_plate", () ->
            new BlockItem(ModBlocks.SOUND_PLATE.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> CHIME_STONE = ITEMS.register("chime_stone", () ->
            new BlockItem(ModBlocks.CHIME_STONE.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> KNIGHT_RELIC = ITEMS.register("knight_relic", () ->
            new BlockItem(ModBlocks.KNIGHT_RELIC.get(), new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> VELDHORN_SPAWN_EGG = ITEMS.register("veldhorn_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.VELDHORN, 0x6B5A3E, 0x7FD98A, new Item.Properties()));
    public static final RegistryObject<Item> OLD_WARD_SPAWN_EGG = ITEMS.register("old_ward_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.OLD_WARD, 0x4A3A28, 0xE8F0A8, new Item.Properties()));
    public static final RegistryObject<Item> NPC_SPAWN_EGG = ITEMS.register("npc_spawn_egg", () ->
            new ForgeSpawnEggItem(ModEntities.NPC, 0x2E5E3A, 0xF3E6C8, new Item.Properties()));

    private ModItems() {
    }

    private static RegistryObject<Item> memento(String name) {
        return ITEMS.register(name, () -> new jp.amemaru.lostconnection.item.MementoItem(name,
                new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    }

    private static RegistryObject<Item> keepsake(String name) {
        return ITEMS.register(name, () -> new jp.amemaru.lostconnection.item.KeepsakeItem(name,
                new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    }
}
