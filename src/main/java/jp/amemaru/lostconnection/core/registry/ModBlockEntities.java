package jp.amemaru.lostconnection.core.registry;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.tower.FloorSealBlockEntity;
import jp.amemaru.lostconnection.tower.TowerPillarBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** ブロックエンティティの登録（Phase 5：塔の石柱の核・ボスの部屋の封印。Phase 6：店のカウンター）。 */
public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,
            AmemaruMod.MOD_ID);

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<TowerPillarBlockEntity>> TOWER_PILLAR = BLOCK_ENTITIES.register("tower_pillar",
            () -> BlockEntityType.Builder.of(TowerPillarBlockEntity::new, ModBlocks.TOWER_PILLAR.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<FloorSealBlockEntity>> FLOOR_SEAL = BLOCK_ENTITIES.register("floor_seal",
            () -> BlockEntityType.Builder.of(FloorSealBlockEntity::new, ModBlocks.FLOOR_SEAL.get()).build(null));

    /** 古代の仕掛け石・古代の宝箱（どの階の何番目か。11月22日）。 */
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<jp.amemaru.lostconnection.tower.FloorThingBlockEntity>> FLOOR_THING =
            BLOCK_ENTITIES.register("floor_thing", () -> BlockEntityType.Builder.of(jp.amemaru.lostconnection.tower.FloorThingBlockEntity::new,
                    ModBlocks.TOWER_SWITCH.get(), ModBlocks.TOWER_CHEST.get(), ModBlocks.FOREST_BELL.get(), ModBlocks.KNOT_POST.get(),
                    ModBlocks.WAYPOINT.get(), ModBlocks.TRAVEL_STONE.get(), ModBlocks.FLOODGATE_VALVE.get(),
                    // 11月24日：4階の壁画のパネル・鈴の石・騎士団の遺品
                    ModBlocks.MURAL_PANEL.get(), ModBlocks.CHIME_STONE.get(), ModBlocks.KNIGHT_RELIC.get(),
                    // 11月25日：6階の熱の炉・7階の光の泉・氷の鏡・光の受け石
                    ModBlocks.VILLAGE_HEARTH.get(), ModBlocks.LIGHT_SPRING.get(), ModBlocks.ICE_MIRROR.get(),
                    ModBlocks.LIGHT_TARGET.get(),
                    // 11月25日：8階の湖の鐘・歌の碑・湖底の祠の石板
                    ModBlocks.LAKE_BELL.get(), ModBlocks.SONG_STELE.get(), ModBlocks.LAKE_TABLET.get(),
                    // 11月28日：9階の肖像画・名前の札の台・建国の碑・系譜の書・女王の書簡・留め金
                    ModBlocks.ROYAL_PORTRAIT.get(), ModBlocks.NAME_PLATE_STAND.get(), ModBlocks.LINEAGE_STELE.get(),
                    ModBlocks.LINEAGE_BOOK.get(), ModBlocks.QUEEN_LETTER.get(), ModBlocks.STUDY_LATCH.get(),
                    // 11月30日：10階の記憶の灯・温もりの灯の台・玉座の座・通信の装置
                    ModBlocks.MEMORY_LAMP.get(), ModBlocks.WARMTH_BRAZIER.get(), ModBlocks.THRONE_SEAT.get(),
                    ModBlocks.NULL_RELAY.get(), ModBlocks.TRACK_LEVER.get(),
                    // 12月1日：12階の双つの炉のふいごと金床・13階の記録の欠片と再構成台
                    ModBlocks.FORGE_BELLOWS.get(), ModBlocks.FORGE_ANVIL.get(), ModBlocks.RECORD_FRAGMENT.get(),
                    ModBlocks.RECONSTRUCTION_TERMINAL.get(), ModBlocks.SEAL_CONSOLE.get(), ModBlocks.RECORD_CONSOLE.get(),
                    // 12月1日：15階の結びの台・石板のくぼみ・召喚記録の台座・観測記録の板
                    ModBlocks.KNOT_PEDESTAL.get(), ModBlocks.TABLET_RECESS.get(), ModBlocks.SUMMON_PEDESTAL.get(),
                    ModBlocks.OBSERVATION_PLATE.get(),
                    // 12月6日：16階の光の橋の台・天門の鍵穴
                    ModBlocks.BRIDGE_PEDESTAL.get(), ModBlocks.HEAVEN_KEYHOLE.get(),
                    // 12月6日：17階の記憶の花・門の水盤・古い記録の台
                    ModBlocks.MEMORY_FLOWER.get(), ModBlocks.GARDEN_BASIN.get(), ModBlocks.GARDEN_RECORD.get(),
                    // 12月7日：18階の欠片をはめる所・欠片の祠・古い記録の台
                    ModBlocks.OATH_SLOT.get(), ModBlocks.OATH_SHRINE.get(), ModBlocks.SANCTUM_RECORD.get(),
                    // 12月7日：19階の糸の泉・結節・鳴らない鐘・古い記録の台
                    ModBlocks.THREAD_WELL.get(), ModBlocks.THREAD_NODE.get(), ModBlocks.SILENT_BELL.get(),
                    ModBlocks.CORE_RECORD.get()).build(null));

    /** 6階の凍った村人の氷像（どの姿・格好・向き・記憶か。11月25日）。 */
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<jp.amemaru.lostconnection.tower.village.VillageStatueBlockEntity>> VILLAGE_STATUE =
            BLOCK_ENTITIES.register("village_statue", () -> BlockEntityType.Builder.of(
                    jp.amemaru.lostconnection.tower.village.VillageStatueBlockEntity::new, ModBlocks.VILLAGE_STATUE.get()).build(null));

    /** 店のカウンターの呼び鈴（どの店か。Phase 6）。 */
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<jp.amemaru.lostconnection.block.ShopCounterBlockEntity>> SHOP_COUNTER =
            BLOCK_ENTITIES.register("shop_counter", () -> BlockEntityType.Builder.of(jp.amemaru.lostconnection.block.ShopCounterBlockEntity::new,
                    ModBlocks.SHOP_COUNTER.get()).build(null));

    private ModBlockEntities() {
    }
}
