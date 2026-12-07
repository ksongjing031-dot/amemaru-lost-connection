package jp.amemaru.lostconnection.core.registry;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.workshop.WorkshopBlock;
import jp.amemaru.lostconnection.workshop.WorkshopType;
import jp.amemaru.lostconnection.block.OathCrystalBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** ブロックの登録。 */
public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, AmemaruMod.MOD_ID);

    /** 誓約の結晶（職業選択の台）。サバイバル・アドベンチャーでは壊せない。 */
    public static final RegistryObject<Block> OATH_CRYSTAL = BLOCKS.register("oath_crystal", () -> new OathCrystalBlock(
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> 11)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)));

    /** 武器工房の作業台（Phase 3）。 */
    public static final RegistryObject<Block> WEAPON_WORKBENCH = BLOCKS.register("weapon_workbench", () ->
            new WorkshopBlock(WorkshopType.WEAPON, workbench(MapColor.COLOR_ORANGE)));
    /** 防具工房の作業台（Phase 3）。 */
    public static final RegistryObject<Block> ARMOR_WORKBENCH = BLOCKS.register("armor_workbench", () ->
            new WorkshopBlock(WorkshopType.ARMOR, workbench(MapColor.COLOR_GRAY)));
    /** 装飾工房の作業台（Phase 3）。 */
    public static final RegistryObject<Block> ACCESSORY_WORKBENCH = BLOCKS.register("accessory_workbench", () ->
            new WorkshopBlock(WorkshopType.ACCESSORY, workbench(MapColor.COLOR_PURPLE)));

    // ---- Phase 5：塔の階・大結晶・街の家

    /** 起動する石柱の核（1階の3本の石柱。Phase 0-A 9章）。 */
    public static final RegistryObject<Block> TOWER_PILLAR = BLOCKS.register("tower_pillar", () -> new jp.amemaru.lostconnection.tower.TowerPillarBlock(
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.EMERALD)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> 7)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)));

    /** ボスの部屋の入口の封印（光の幕。石柱をすべて起動した人だけ通れる）。 */
    public static final RegistryObject<Block> FLOOR_SEAL = BLOCKS.register("floor_seal", () -> new jp.amemaru.lostconnection.tower.FloorSealBlock(
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NONE)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> 8)
                    .noOcclusion()
                    .noLootTable()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isRedstoneConductor((state, level, pos) -> false)
                    .pushReaction(PushReaction.BLOCK)));

    /** 古代の仕掛け石（11月22日。1階の東の遺跡。組の石をそろえて押すと門がひらく）。 */
    public static final RegistryObject<Block> TOWER_SWITCH = BLOCKS.register("tower_switch", () -> new jp.amemaru.lostconnection.tower.TowerSwitchBlock(
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.STONE)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.TowerSwitchBlock.LIT) ? 9 : 2)
                    .pushReaction(PushReaction.BLOCK)));

    /** 古代の格子（11月22日。仕掛け石でひらく門）。 */
    public static final RegistryObject<Block> TOWER_GATE = BLOCKS.register("tower_gate", () -> new jp.amemaru.lostconnection.tower.TowerGateBlock(
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NONE)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.TowerGateBlock.OPEN) ? 0 : 6)
                    .noOcclusion()
                    .noLootTable()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isRedstoneConductor((state, level, pos) -> false)
                    .pushReaction(PushReaction.BLOCK)));

    /** 古代の宝箱（11月22日。人それぞれ1度だけ開けられる）。 */
    public static final RegistryObject<Block> TOWER_CHEST = BLOCKS.register("tower_chest", () -> new jp.amemaru.lostconnection.tower.TowerChestBlock(
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.STONE)
                    .lightLevel(state -> 3)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)));

    // ---- Phase 8 その1：2階「忘れられた森」の仕掛け（壊せない）
    /** 迷いの森の鐘（風鈴のような古代の装置）。 */
    public static final RegistryObject<Block> FOREST_BELL = BLOCKS.register("forest_bell", () ->
            new jp.amemaru.lostconnection.tower.forest.ForestBlocks.Bell(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).sound(SoundType.METAL).lightLevel(state -> 4)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    /** 結び目の灯台（結び目の灯を置くと灯る）。 */
    public static final RegistryObject<Block> KNOT_POST = BLOCKS.register("knot_post", () ->
            new jp.amemaru.lostconnection.tower.forest.ForestBlocks.KnotPost(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(-1.0F, 3600000.0F).sound(SoundType.WOOD)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.forest.ForestBlocks.LIT) ? 14 : 0)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    /** 中継の灯（広い階の途中から入れる所）。 */
    public static final RegistryObject<Block> WAYPOINT = BLOCKS.register("waypoint", () ->
            new jp.amemaru.lostconnection.tower.forest.ForestBlocks.Waypoint(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).sound(SoundType.STONE).lightLevel(state -> 12)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    /** 3階の水門のハンドル（2つを同時に回すと水門が開く。Phase 8 その2）。 */
    public static final RegistryObject<Block> FLOODGATE_VALVE = BLOCKS.register("floodgate_valve", () ->
            new jp.amemaru.lostconnection.tower.waterway.WaterwayBlocks.Valve(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).sound(SoundType.METAL).lightLevel(state -> 7)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    // ---- 11月24日：4階「崩壊した神殿」の仕掛け（壊せない）
    /** 壁画のパネル（右クリックで回す）。 */
    public static final RegistryObject<Block> MURAL_PANEL = BLOCKS.register("mural_panel", () ->
            new jp.amemaru.lostconnection.tower.temple.TempleBlocks.MuralPanel(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(-1.0F, 3600000.0F).sound(SoundType.STONE)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.temple.TempleBlocks.LIT) ? 6 : 2)
                    .pushReaction(PushReaction.BLOCK)));
    /** 音の床（踏むと鳴る）。 */
    public static final RegistryObject<Block> SOUND_PLATE = BLOCKS.register("sound_plate", () ->
            new jp.amemaru.lostconnection.tower.temple.TempleBlocks.SoundPlate(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(-1.0F, 3600000.0F).sound(SoundType.AMETHYST)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.temple.TempleBlocks.LIT) ? 12 : 4)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    /** 音の順番を鳴らす鈴の石。 */
    public static final RegistryObject<Block> CHIME_STONE = BLOCKS.register("chime_stone", () ->
            new jp.amemaru.lostconnection.tower.temple.TempleBlocks.ChimeStone(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(-1.0F, 3600000.0F).sound(SoundType.AMETHYST).lightLevel(state -> 6)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    /** 結晶騎士団の遺品（冑と認識票）。 */
    public static final RegistryObject<Block> KNIGHT_RELIC = BLOCKS.register("knight_relic", () ->
            new jp.amemaru.lostconnection.tower.temple.TempleBlocks.KnightRelic(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).sound(SoundType.METAL).lightLevel(state -> 3)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    /** 結び台（5階の祭壇。古代守護者の結界を解く台）。 */
    public static final RegistryObject<Block> BINDING_DAIS = BLOCKS.register("binding_dais", () ->
            new jp.amemaru.lostconnection.tower.altar.AltarBlocks.BindingDais(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(-1.0F, 3600000.0F).sound(SoundType.STONE)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.altar.AltarBlocks.LIT) ? 12 : 5)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    // ---- 11月25日：6階「凍結した村」の仕掛け（壊せない）
    /** 熱の炉（宿屋の暖炉・パン屋のかまど・鍛冶屋の炉。右クリックで熱の結晶をもらう）。 */
    public static final RegistryObject<Block> VILLAGE_HEARTH = BLOCKS.register("village_hearth", () ->
            new jp.amemaru.lostconnection.tower.village.VillageBlocks.Hearth(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE).strength(-1.0F, 3600000.0F).sound(SoundType.STONE).lightLevel(state -> 14)
                    .pushReaction(PushReaction.BLOCK)));
    /** 11月25日：7階の光の迷路の、光の泉（決まった向きへ光を出す）。 */
    public static final RegistryObject<Block> LIGHT_SPRING = BLOCKS.register("light_spring", () ->
            new jp.amemaru.lostconnection.tower.iceforest.IceForestBlocks.Spring(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE).strength(-1.0F, 3600000.0F).sound(SoundType.AMETHYST).lightLevel(state -> 15)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    /** 11月25日：7階の氷の鏡（右クリックで「／」と「＼」が入れ替わる）。 */
    public static final RegistryObject<Block> ICE_MIRROR = BLOCKS.register("ice_mirror", () ->
            new jp.amemaru.lostconnection.tower.iceforest.IceForestBlocks.Mirror(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE).strength(-1.0F, 3600000.0F).sound(SoundType.GLASS).lightLevel(state -> 6)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    /** 11月25日：7階の光の受け石（光が届くと灯る）。 */
    public static final RegistryObject<Block> LIGHT_TARGET = BLOCKS.register("light_target", () ->
            new jp.amemaru.lostconnection.tower.iceforest.IceForestBlocks.Target(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE).strength(-1.0F, 3600000.0F).sound(SoundType.AMETHYST)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.iceforest.IceForestBlocks.LIT) ? 15 : 3)
                    .pushReaction(PushReaction.BLOCK)));
    // ---- 11月25日：8階「沈黙の湖」（壊せない）
    /** 湖の氷（透きとおり、すべらない）。 */
    public static final RegistryObject<Block> LAKE_ICE = BLOCKS.register("lake_ice", () ->
            new jp.amemaru.lostconnection.tower.lake.LakeBlocks.LakeIce(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE).strength(-1.0F, 3600000.0F).sound(SoundType.GLASS).noOcclusion()
                    .isValidSpawn((s, l, p, e) -> false).isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false)
                    .isViewBlocking((s, l, p) -> false).pushReaction(PushReaction.BLOCK)));
    /** 薄氷（2人以上が近くに乗ると、ひびが入って割れる）。 */
    public static final RegistryObject<Block> THIN_ICE = BLOCKS.register("thin_ice", () ->
            new jp.amemaru.lostconnection.tower.lake.LakeBlocks.ThinIce(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE).strength(-1.0F, 3600000.0F).sound(SoundType.GLASS).noOcclusion()
                    .isValidSpawn((s, l, p, e) -> false).isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false)
                    .isViewBlocking((s, l, p) -> false).pushReaction(PushReaction.BLOCK)));
    /** 湖の鐘・鳴り石（右クリックで鳴らす）。 */
    public static final RegistryObject<Block> LAKE_BELL = BLOCKS.register("lake_bell", () ->
            new jp.amemaru.lostconnection.tower.lake.LakeBlocks.Bell(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD).strength(-1.0F, 3600000.0F).sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.lake.LakeBlocks.LIT) ? 13 : 4)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    /** 歌の碑（触れると、今日の歌が浮かぶ）。 */
    public static final RegistryObject<Block> SONG_STELE = BLOCKS.register("song_stele", () ->
            new jp.amemaru.lostconnection.tower.lake.LakeBlocks.Stele(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(-1.0F, 3600000.0F).sound(SoundType.STONE).lightLevel(state -> 7)
                    .pushReaction(PushReaction.BLOCK)));
    /** 湖底の祠の石板（物語の品）。 */
    public static final RegistryObject<Block> LAKE_TABLET = BLOCKS.register("lake_tablet", () ->
            new jp.amemaru.lostconnection.tower.lake.LakeBlocks.Tablet(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).sound(SoundType.STONE).lightLevel(state -> 5)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    // ---- 11月28日：9階「氷結した王城」（壊せない）
    /** 王家の肖像画（名札の台座。絵は上の壁に、ブロックの実体が描く）。 */
    public static final RegistryObject<Block> ROYAL_PORTRAIT = BLOCKS.register("royal_portrait", () ->
            new jp.amemaru.lostconnection.tower.castle.CastleBlocks.Portrait(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD).strength(-1.0F, 3600000.0F).sound(SoundType.WOOD)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.castle.CastleBlocks.RESTORED) ? 9 : 3)
                    .noOcclusion().noCollission().pushReaction(PushReaction.BLOCK)));
    /** 名前の札の台。 */
    public static final RegistryObject<Block> NAME_PLATE_STAND = BLOCKS.register("name_plate_stand", () ->
            new jp.amemaru.lostconnection.tower.castle.CastleBlocks.PlateStand(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE).strength(-1.0F, 3600000.0F).sound(SoundType.STONE).lightLevel(state -> 6)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    /** 建国の碑。 */
    public static final RegistryObject<Block> LINEAGE_STELE = BLOCKS.register("lineage_stele", () ->
            new jp.amemaru.lostconnection.tower.castle.CastleBlocks.Clue(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(-1.0F, 3600000.0F).sound(SoundType.STONE).lightLevel(state -> 7)
                    .pushReaction(PushReaction.BLOCK), net.minecraft.world.level.block.Block.box(1, 0, 3, 15, 16, 13)));
    /** 系譜の書（台の上の、開いた大きな本）。 */
    public static final RegistryObject<Block> LINEAGE_BOOK = BLOCKS.register("lineage_book", () ->
            new jp.amemaru.lostconnection.tower.castle.CastleBlocks.Clue(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(-1.0F, 3600000.0F).sound(SoundType.WOOD).lightLevel(state -> 7)
                    .noOcclusion().pushReaction(PushReaction.BLOCK), net.minecraft.world.level.block.Block.box(2, 0, 2, 14, 14, 14)));
    /** 女王の書簡（机・腰かけ・鏡台の上の、折りたたんだ手紙）。 */
    public static final RegistryObject<Block> QUEEN_LETTER = BLOCKS.register("queen_letter", () ->
            new jp.amemaru.lostconnection.tower.castle.CastleBlocks.Letter(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SNOW).strength(-1.0F, 3600000.0F).sound(SoundType.WOOL).lightLevel(state -> 4)
                    .noOcclusion().noCollission().pushReaction(PushReaction.BLOCK)));
    /** 女王の書斎の内がわの留め金。 */
    public static final RegistryObject<Block> STUDY_LATCH = BLOCKS.register("study_latch", () ->
            new jp.amemaru.lostconnection.tower.castle.CastleBlocks.Latch(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).sound(SoundType.METAL)
                    .noOcclusion().noCollission().pushReaction(PushReaction.BLOCK)));
    // ---- 11月30日：10階「忘却の玉座」（壊せない）
    /** 記憶の灯（そばに立つとともる。違う組の人と一緒が速い）。 */
    public static final RegistryObject<Block> MEMORY_LAMP = BLOCKS.register("memory_lamp", () ->
            new jp.amemaru.lostconnection.tower.throne.ThroneBlocks.MemoryLamp(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SNOW).strength(-1.0F, 3600000.0F).sound(SoundType.AMETHYST)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.throne.ThroneBlocks.LIT) ? 15 : 4)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    /** 温もりの灯の台（右クリックで、温もりの灯を手に取る）。 */
    public static final RegistryObject<Block> WARMTH_BRAZIER = BLOCKS.register("warmth_brazier", () ->
            new jp.amemaru.lostconnection.tower.throne.ThroneBlocks.WarmthBrazier(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK).strength(-1.0F, 3600000.0F).sound(SoundType.STONE).lightLevel(state -> 14)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    /** 玉座の座（22章：女王の書簡を届ける）。 */
    public static final RegistryObject<Block> THRONE_SEAT = BLOCKS.register("throne_seat", () ->
            new jp.amemaru.lostconnection.tower.throne.ThroneBlocks.ThroneSeat(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE).strength(-1.0F, 3600000.0F).sound(SoundType.GLASS).lightLevel(state -> 6)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    /** 玉座の奥の、通信の装置（NULLの通信記録）。 */
    public static final RegistryObject<Block> NULL_RELAY = BLOCKS.register("null_relay", () ->
            new jp.amemaru.lostconnection.tower.throne.ThroneBlocks.NullRelay(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK).strength(-1.0F, 3600000.0F).sound(SoundType.METAL).lightLevel(state -> 5)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    /**
     * 11階のボスの「溶岩が満ちる」床（11月30日）：大空洞の低い床が、少しの間だけこのブロックになる（ボスが戻す）。それ自体は傷を
     * 与えない（ボスの技が、上に立つ人に与える）。光る。
     */
    public static final RegistryObject<Block> MOLTEN_ROCK = BLOCKS.register("molten_rock", () ->
            new Block(BlockBehaviour.Properties.of().mapColor(MapColor.FIRE).strength(-1.0F, 3600000.0F).sound(SoundType.STONE)
                    .lightLevel(state -> 13).emissiveRendering((state, getter, pos) -> true).noLootTable()));
    /** 11階の分かれ道の切り替えの台（11月30日）。 */
    public static final RegistryObject<Block> TRACK_LEVER = BLOCKS.register("track_lever", () ->
            new jp.amemaru.lostconnection.tower.mine.MineBlocks.TrackLever(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK).strength(-1.0F, 3600000.0F).sound(SoundType.METAL).lightLevel(state -> 4)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    // ---------------------------------------------------------------- 12月1日：12階「溶岩の工房」（tower.forge.ForgeBlocks）
    /** 運搬帯（上に乗ったものを、向きへ運ぶ）。 */
    public static final RegistryObject<Block> CONVEYOR_BELT = BLOCKS.register("conveyor_belt", () ->
            new jp.amemaru.lostconnection.tower.forge.ForgeBlocks.ConveyorBelt(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY).strength(-1.0F, 3600000.0F).sound(SoundType.METAL).pushReaction(PushReaction.BLOCK)
                    .noLootTable()));
    /** 冷却材のタンク（右クリックで、冷却材の瓶）。 */
    public static final RegistryObject<Block> COOLANT_TANK = BLOCKS.register("coolant_tank", () ->
            new jp.amemaru.lostconnection.tower.forge.ForgeBlocks.CoolantTank(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE).strength(-1.0F, 3600000.0F).sound(SoundType.METAL)
                    .lightLevel(state -> 4 + state.getValue(jp.amemaru.lostconnection.tower.forge.ForgeBlocks.CHARGES) * 2)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 大金床の間の冷却の弁（押さえ続けると、ボスの戦いでタンクが満ちる）。 */
    public static final RegistryObject<Block> COOLANT_VALVE = BLOCKS.register("coolant_valve", () ->
            new jp.amemaru.lostconnection.tower.forge.ForgeBlocks.CoolantValve(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN).strength(-1.0F, 3600000.0F).sound(SoundType.METAL).lightLevel(state -> 5)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 双つの炉のふいご。 */
    public static final RegistryObject<Block> FORGE_BELLOWS = BLOCKS.register("forge_bellows", () ->
            new jp.amemaru.lostconnection.tower.forge.ForgeBlocks.Bellows(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BROWN).strength(-1.0F, 3600000.0F).sound(SoundType.WOOD).lightLevel(state -> 3)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 双つの炉の金床。 */
    public static final RegistryObject<Block> FORGE_ANVIL = BLOCKS.register("forge_anvil", () ->
            new jp.amemaru.lostconnection.tower.forge.ForgeBlocks.Anvil(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).sound(SoundType.ANVIL).lightLevel(state -> 5)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    // ---------------------------------------------------------------- 12月1日：13階「崩壊した研究都市」（tower.archive.ArchiveBlocks）
    /** 記録の欠片（右クリックで拾う。拾われると光が消える）。 */
    public static final RegistryObject<Block> RECORD_FRAGMENT = BLOCKS.register("record_fragment", () ->
            new jp.amemaru.lostconnection.tower.archive.ArchiveBlocks.Fragment(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE).strength(-1.0F, 3600000.0F).sound(SoundType.AMETHYST)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.archive.ArchiveBlocks.LIT) ? 10 : 2)
                    .noOcclusion().noCollission().pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 中央広場の再構成台（欠片がそろった記録を再構成する）。 */
    public static final RegistryObject<Block> RECONSTRUCTION_TERMINAL = BLOCKS.register("reconstruction_terminal", () ->
            new jp.amemaru.lostconnection.tower.archive.ArchiveBlocks.Terminal(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(-1.0F, 3600000.0F).sound(SoundType.METAL).lightLevel(state -> 8)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    // ---------------------------------------------------------------- 12月1日：14階「封印された実験区画」（tower.lab.LabBlocks）
    /** 封印盤（右クリックで構える。静か・構え・解けた）。 */
    public static final RegistryObject<Block> SEAL_CONSOLE = BLOCKS.register("seal_console", () ->
            new jp.amemaru.lostconnection.tower.lab.LabBlocks.Console(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.lab.LabBlocks.MODE) == 0 ? 5 : 11)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 制御室の記録の端末（古代記録「同期実験・最終日の記録」）。 */
    public static final RegistryObject<Block> RECORD_CONSOLE = BLOCKS.register("record_console", () ->
            new jp.amemaru.lostconnection.tower.lab.LabBlocks.RecordConsole(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(-1.0F, 3600000.0F).sound(SoundType.METAL).lightLevel(state -> 7)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    /** ロストの発生地点の噴き出し口（白いノイズを噴く。見た目だけ）。 */
    public static final RegistryObject<Block> LACUNA_VENT = BLOCKS.register("lacuna_vent", () ->
            new jp.amemaru.lostconnection.tower.lab.LabBlocks.Vent(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SNOW).strength(-1.0F, 3600000.0F).sound(SoundType.CALCITE).lightLevel(state -> 9)
                    .pushReaction(PushReaction.BLOCK).noLootTable()));
    // ---------------------------------------------------------------- 12月1日：15階「召喚装置の中枢」（tower.nexus.NexusBlocks）
    /** 結び門の前の結びの台（断ち切られたふたりが、このそばで結び直すと、門の結び目がひとつともる）。 */
    public static final RegistryObject<Block> KNOT_PEDESTAL = BLOCKS.register("knot_pedestal", () ->
            new jp.amemaru.lostconnection.tower.nexus.NexusBlocks.KnotPedestal(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(-1.0F, 3600000.0F).sound(SoundType.AMETHYST).lightLevel(state -> 9)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 異界観測所の扉の、石板のくぼみ（白い壁の奥・現れた・石板がはまった）。 */
    public static final RegistryObject<Block> TABLET_RECESS = BLOCKS.register("tablet_recess", () ->
            new jp.amemaru.lostconnection.tower.nexus.NexusBlocks.Recess(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(-1.0F, 3600000.0F).sound(SoundType.STONE)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.nexus.NexusBlocks.MODE) * 6)
                    .pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 観測所の奥の、召喚記録の台座（古代記録「召喚記録」）。 */
    public static final RegistryObject<Block> SUMMON_PEDESTAL = BLOCKS.register("summon_pedestal", () ->
            new jp.amemaru.lostconnection.tower.nexus.NexusBlocks.SummonPedestal(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(-1.0F, 3600000.0F).sound(SoundType.STONE).lightLevel(state -> 12)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 観測所に散った、観測記録の板（古代記録「観測記録・一〜七」）。 */
    public static final RegistryObject<Block> OBSERVATION_PLATE = BLOCKS.register("observation_plate", () ->
            new jp.amemaru.lostconnection.tower.nexus.NexusBlocks.ObservationPlate(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(-1.0F, 3600000.0F).sound(SoundType.METAL).lightLevel(state -> 7)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    // ---------------------------------------------------------------- 12月6日：16階「天空の回廊」（tower.sky.SkyBlocks）
    /** 光の橋の両はしの台（この上に人が立つと、橋が架かる）。 */
    public static final RegistryObject<Block> BRIDGE_PEDESTAL = BLOCKS.register("bridge_pedestal", () ->
            new jp.amemaru.lostconnection.tower.sky.SkyBlocks.BridgePedestal(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD).strength(-1.0F, 3600000.0F).sound(SoundType.AMETHYST).lightLevel(state -> 10)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 天門の鍵穴（灯がそろっていない・そろった・開いた）。 */
    public static final RegistryObject<Block> HEAVEN_KEYHOLE = BLOCKS.register("heaven_keyhole", () ->
            new jp.amemaru.lostconnection.tower.sky.SkyBlocks.Keyhole(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD).strength(-1.0F, 3600000.0F).sound(SoundType.METAL)
                    .lightLevel(state -> 3 + state.getValue(jp.amemaru.lostconnection.tower.sky.SkyBlocks.MODE) * 5)
                    .pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 光の橋の床（SkyService が置いて、消す。半ば透ける）。 */
    public static final RegistryObject<Block> LIGHT_BRIDGE = BLOCKS.register("light_bridge", () ->
            new jp.amemaru.lostconnection.tower.sky.SkyBlocks.LightBridge(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD).strength(-1.0F, 3600000.0F).sound(SoundType.AMETHYST).lightLevel(state -> 12)
                    .noOcclusion().isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false)
                    .pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 天門の扉の板（白金に古代文字。天門が開くと消える）。 */
    public static final RegistryObject<Block> HEAVEN_GATE_PANEL = BLOCKS.register("heaven_gate_panel", () ->
            new jp.amemaru.lostconnection.tower.sky.SkyBlocks.GatePanel(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(-1.0F, 3600000.0F).sound(SoundType.STONE).lightLevel(state -> 6)
                    .pushReaction(PushReaction.BLOCK).noLootTable()));
    // ---------------------------------------------------------------- 12月6日：17階「記憶の庭園」（tower.garden.GardenBlocks）
    /** 記憶の花（触れると、その記憶が短く流れる。古代の人々・プレイヤーの記憶〈つぼみ・金の花〉・白くなった花・何もない土）。 */
    public static final RegistryObject<Block> MEMORY_FLOWER = BLOCKS.register("memory_flower", () ->
            new jp.amemaru.lostconnection.tower.garden.GardenBlocks.MemoryFlower(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PINK).strength(-1.0F, 3600000.0F).sound(SoundType.AZALEA_LEAVES)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.garden.GardenBlocks.LOOK) == 2 ? 9
                            : state.getValue(jp.amemaru.lostconnection.tower.garden.GardenBlocks.LOOK) == 4 ? 0 : 5)
                    .noOcclusion().isValidSpawn((state, level, pos, type) -> false).pushReaction(PushReaction.BLOCK).noLootTable()));
    /** つぼみの門の扉（花の咲いた生け垣。門が開くと消える）。 */
    public static final RegistryObject<Block> BUD_DOOR = BLOCKS.register("bud_door", () ->
            new jp.amemaru.lostconnection.tower.garden.GardenBlocks.BudDoor(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT).strength(-1.0F, 3600000.0F).sound(SoundType.AZALEA_LEAVES).lightLevel(state -> 4)
                    .isValidSpawn((state, level, pos, type) -> false).pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 門の水盤（違う人がふたり並んでしゃがむと、花が咲く。ひとりなら、ひとりで）。 */
    public static final RegistryObject<Block> GARDEN_BASIN = BLOCKS.register("garden_basin", () ->
            new jp.amemaru.lostconnection.tower.garden.GardenBlocks.Basin(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(-1.0F, 3600000.0F).sound(SoundType.STONE)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.garden.GardenBlocks.OPEN) ? 11 : 6)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 助け合いで咲いた花（GardenService が門のそばに置いて、朝に消す）。 */
    public static final RegistryObject<Block> BLOOM_FLOWER = BLOCKS.register("bloom_flower", () ->
            new jp.amemaru.lostconnection.tower.garden.GardenBlocks.Bloom(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PINK).strength(-1.0F, 3600000.0F).sound(SoundType.AZALEA_LEAVES).lightLevel(state -> 8)
                    .noOcclusion().noCollission().isValidSpawn((state, level, pos, type) -> false).pushReaction(PushReaction.BLOCK)
                    .noLootTable()));
    /** 古い記録の台（東屋の「NULLの観察記録」・道具小屋の「庭師のメモ」）。 */
    public static final RegistryObject<Block> GARDEN_RECORD = BLOCKS.register("garden_record", () ->
            new jp.amemaru.lostconnection.tower.garden.GardenBlocks.RecordStand(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).sound(SoundType.STONE).lightLevel(state -> 7)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 守りの花（ボスの円庭の6本。ハナモリが剪定する。刈られると切り株）。 */
    public static final RegistryObject<Block> GUARD_FLOWER = BLOCKS.register("guard_flower", () ->
            new jp.amemaru.lostconnection.tower.garden.GardenBlocks.GuardFlower(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD).strength(-1.0F, 3600000.0F).sound(SoundType.AZALEA_LEAVES)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.garden.GardenBlocks.CUT) ? 2 : 10)
                    .noOcclusion().noCollission().isValidSpawn((state, level, pos, type) -> false).pushReaction(PushReaction.BLOCK)
                    .noLootTable()));
    // ---------------------------------------------------------------- 12月7日：18階「神域の神殿」（tower.sanctum.SanctumBlocks）
    /** 誓いの碑の、欠片をはめる所（右クリックで欠片をはめる・はまった欠片を見る）。 */
    public static final RegistryObject<Block> OATH_SLOT = BLOCKS.register("oath_slot", () ->
            new jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.OathSlot(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(-1.0F, 3600000.0F).sound(SoundType.STONE)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.FILLED) ? 11 : 4)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 欠片の祠（右クリックで欠片を受け取る）。 */
    public static final RegistryObject<Block> OATH_SHRINE = BLOCKS.register("oath_shrine", () ->
            new jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.OathShrine(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(-1.0F, 3600000.0F).sound(SoundType.STONE)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.LIT) ? 12 : 5)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 天秤の紋（逆さの回廊の床と天井。上でしゃがむと、重さの向きが変わる）。 */
    public static final RegistryObject<Block> GRAVITY_GLYPH = BLOCKS.register("gravity_glyph", () ->
            new jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.GravityGlyph(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE).strength(-1.0F, 3600000.0F).sound(SoundType.AMETHYST).lightLevel(state -> 10)
                    .noOcclusion().isValidSpawn((state, level, pos, type) -> false).pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 天秤の皿（天秤の扉の、床と天井の皿）。 */
    public static final RegistryObject<Block> BALANCE_PLATE = BLOCKS.register("balance_plate", () ->
            new jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.BalancePlate(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD).strength(-1.0F, 3600000.0F).sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.LIT) ? 12 : 6)
                    .noOcclusion().isValidSpawn((state, level, pos, type) -> false).pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 至聖所の扉・天秤の扉（開くと消える）。 */
    public static final RegistryObject<Block> SANCTUM_DOOR = BLOCKS.register("sanctum_door", () ->
            new jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.SanctumDoor(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(-1.0F, 3600000.0F).sound(SoundType.STONE).lightLevel(state -> 6)
                    .isValidSpawn((state, level, pos, type) -> false).pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 古い記録の台（誓いの間の「創設者たちの誓い」・書庫の「最終断絶の計画書」）。 */
    public static final RegistryObject<Block> SANCTUM_RECORD = BLOCKS.register("sanctum_record", () ->
            new jp.amemaru.lostconnection.tower.sanctum.SanctumBlocks.Record(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(-1.0F, 3600000.0F).sound(SoundType.STONE).lightLevel(state -> 8)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    // ---------------------------------------------------------------- 12月7日：19階「リンク・コアの守護領域」（tower.core.CoreBlocks）
    /** 糸の泉（右クリックで光の糸を受け取る）。 */
    public static final RegistryObject<Block> THREAD_WELL = BLOCKS.register("thread_well", () ->
            new jp.amemaru.lostconnection.tower.core.CoreBlocks.ThreadWell(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN).strength(-1.0F, 3600000.0F).sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.core.CoreBlocks.LIT) ? 12 : 3)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 結節（右クリックで、持っている光の糸をつなぐ）。 */
    public static final RegistryObject<Block> THREAD_NODE = BLOCKS.register("thread_node", () ->
            new jp.amemaru.lostconnection.tower.core.CoreBlocks.ThreadNode(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK).strength(-1.0F, 3600000.0F).sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.core.CoreBlocks.LIT) ? 13 : 2)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 循環路の橋の導管（つながると光る）。 */
    public static final RegistryObject<Block> CORE_CONDUIT = BLOCKS.register("core_conduit", () ->
            new jp.amemaru.lostconnection.tower.core.CoreBlocks.Conduit(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK).strength(-1.0F, 3600000.0F).sound(SoundType.GLASS)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.core.CoreBlocks.LIT) ? 12 : 1)
                    .isValidSpawn((state, level, pos, type) -> false).pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 中枢の扉（四門突破で開くと消える）。 */
    public static final RegistryObject<Block> CORE_DOOR = BLOCKS.register("core_door", () ->
            new jp.amemaru.lostconnection.tower.core.CoreBlocks.CoreDoor(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK).strength(-1.0F, 3600000.0F).sound(SoundType.METAL).lightLevel(state -> 7)
                    .isValidSpawn((state, level, pos, type) -> false).pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 門の結界（番人が膝をつくと、開いた光になる。いつも通れない）。 */
    public static final RegistryObject<Block> GATE_SEAL = BLOCKS.register("gate_seal", () ->
            new jp.amemaru.lostconnection.tower.core.CoreBlocks.GateSeal(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY).strength(-1.0F, 3600000.0F).sound(SoundType.AMETHYST)
                    .lightLevel(state -> state.getValue(jp.amemaru.lostconnection.tower.core.CoreBlocks.OPEN) ? 14 : 6)
                    .isValidSpawn((state, level, pos, type) -> false).pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 鳴らない鐘（静寂の門の間。右クリックで鳴らす）。 */
    public static final RegistryObject<Block> SILENT_BELL = BLOCKS.register("silent_bell", () ->
            new jp.amemaru.lostconnection.tower.core.CoreBlocks.SilentBell(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).sound(SoundType.ANVIL).lightLevel(state -> 4)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 古い記録の台（記録の間の「リンク・コアの声（断片）」）。 */
    public static final RegistryObject<Block> CORE_RECORD = BLOCKS.register("core_record", () ->
            new jp.amemaru.lostconnection.tower.core.CoreBlocks.Record(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE).strength(-1.0F, 3600000.0F).sound(SoundType.AMETHYST).lightLevel(state -> 8)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    /** 凍った村人の氷像（人の形は、ブロックの実体が描く）。 */
    public static final RegistryObject<Block> VILLAGE_STATUE = BLOCKS.register("village_statue", () ->
            new jp.amemaru.lostconnection.tower.village.VillageBlocks.Statue(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE).strength(-1.0F, 3600000.0F).sound(SoundType.GLASS).lightLevel(state -> 3)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    /** 入口の道しるべの石（ともした中継の灯へ連れていく）。 */
    public static final RegistryObject<Block> TRAVEL_STONE = BLOCKS.register("travel_stone", () ->
            new jp.amemaru.lostconnection.tower.forest.ForestBlocks.TravelStone(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).sound(SoundType.STONE).lightLevel(state -> 6)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));

    /** ロストの「欠け」（白く抜け落ちた所。Phase 0-A 3章）。 */
    public static final RegistryObject<Block> LOST_BLANK = BLOCKS.register("lost_blank", () -> new jp.amemaru.lostconnection.block.LostBlankBlock(
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SNOW)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.AMETHYST)
                    .pushReaction(PushReaction.BLOCK)));

    /** 大結晶の記憶の石（記憶の再生。Phase 0-A 14章）。 */
    public static final RegistryObject<Block> MEMORY_STONE = BLOCKS.register("memory_stone", () -> new jp.amemaru.lostconnection.block.MemoryStoneBlock(
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> 10)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)));

    /**
     * 街の家の扉（トウヒ・ダークオークと同じ見た目で、手では開かない）。民間の家は中に入らないので、内装を作らない
     * （11月21日のご指示）。
     */
    public static final RegistryObject<Block> HOUSE_DOOR_SPRUCE = BLOCKS.register("house_door_spruce", () -> new net.minecraft.world.level.block.DoorBlock(
            BlockBehaviour.Properties.copy(net.minecraft.world.level.block.Blocks.SPRUCE_DOOR)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable(), net.minecraft.world.level.block.state.properties.BlockSetType.IRON));
    public static final RegistryObject<Block> HOUSE_DOOR_DARK_OAK = BLOCKS.register("house_door_dark_oak", () -> new net.minecraft.world.level.block.DoorBlock(
            BlockBehaviour.Properties.copy(net.minecraft.world.level.block.Blocks.DARK_OAK_DOOR)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable(), net.minecraft.world.level.block.state.properties.BlockSetType.IRON));

    /**
     * 個人倉庫の窓口（Phase 6）：地下の小部屋の呼び出しの封印箱（box）と、1階のカウンターの「契約・拡張」（contract）・
     * 「受け取り口」（receive）。右クリックで倉庫の画面を開く（11月22日に決定：施設はGUIで使う）。
     */
    public static final RegistryObject<Block> STORAGE_ACCESS = BLOCKS.register("storage_access", () -> new jp.amemaru.lostconnection.block.StorageAccessBlock(
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.LODESTONE)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)));

    /**
     * 街の襲撃の箱（11月30日）：前線の箱（回復薬を受け取る・補給の荷を入れる）と、ギルドの補給所（荷を受け取る）。
     * 襲撃のときだけ置く。壊せない。
     */
    public static final RegistryObject<Block> RAID_CRATE = BLOCKS.register("raid_crate", () -> new jp.amemaru.lostconnection.raid.RaidCrateBlock(
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.WOOD)
                    .lightLevel(state -> 7)
                    .noOcclusion()
                    .noLootTable()
                    .pushReaction(PushReaction.BLOCK)));

    /**
     * 12月7日：最終決戦の補給結晶（コネリアの中央広場。支援隊が料理や回復薬を前線へ送る。{@code tower.finale.FinaleSupport}）。
     * 決戦の間だけ置く。壊せない。
     */
    public static final RegistryObject<Block> SUPPLY_CRYSTAL = BLOCKS.register("supply_crystal", () ->
            new jp.amemaru.lostconnection.tower.finale.FinaleBlocks.SupplyCrystal(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> 12)
                    .noOcclusion()
                    .noLootTable()
                    .pushReaction(PushReaction.BLOCK)));
    /** 12月7日：最終決戦の前線の補給箱（20階。届いた品をひとつずつ受け取る）。決戦の間だけ置く。壊せない。 */
    public static final RegistryObject<Block> FRONT_SUPPLY_BOX = BLOCKS.register("front_supply_box", () ->
            new jp.amemaru.lostconnection.tower.finale.FinaleBlocks.FrontSupplyBox(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.WOOD)
                    .lightLevel(state -> 9)
                    .noOcclusion()
                    .noLootTable()
                    .pushReaction(PushReaction.BLOCK)));

    /** 店のカウンターの呼び鈴（Phase 6）：右クリックで、その店の「買う・売る」の画面を開く。どの店かはブロックエンティティが持つ。 */
    public static final RegistryObject<Block> SHOP_COUNTER = BLOCKS.register("shop_counter", () -> new jp.amemaru.lostconnection.block.ShopCounterBlock(
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)));

    // ---- 11月27日：カジノの地下遊技場（パチンコとスロット）

    /** パチンコの台（機種ごと）。 */
    public static final RegistryObject<Block> PARLOR_P_TOWER = machine("parlor_p_tower", "p_tower", MapColor.COLOR_BLUE);
    public static final RegistryObject<Block> PARLOR_P_FOREST = machine("parlor_p_forest", "p_forest", MapColor.COLOR_GREEN);
    public static final RegistryObject<Block> PARLOR_P_LAKE = machine("parlor_p_lake", "p_lake", MapColor.COLOR_LIGHT_BLUE);
    /** スロットの台（機種ごと）。 */
    public static final RegistryObject<Block> PARLOR_S_KNOT = machine("parlor_s_knot", "s_knot", MapColor.COLOR_PURPLE);
    public static final RegistryObject<Block> PARLOR_S_STAR = machine("parlor_s_star", "s_star", MapColor.COLOR_BLUE);
    public static final RegistryObject<Block> PARLOR_S_MOON = machine("parlor_s_moon", "s_moon", MapColor.COLOR_GRAY);
    /** 台の下の受け皿（パチンコ・スロット）。 */
    public static final RegistryObject<Block> PARLOR_BASE_P = BLOCKS.register("parlor_base_p", () ->
            new jp.amemaru.lostconnection.casino.parlor.block.MachineBaseBlock(parlor(MapColor.COLOR_BLACK).lightLevel(s -> 3)));
    public static final RegistryObject<Block> PARLOR_BASE_S = BLOCKS.register("parlor_base_s", () ->
            new jp.amemaru.lostconnection.casino.parlor.block.MachineBaseBlock(parlor(MapColor.COLOR_BLACK).lightLevel(s -> 3)));
    /** 島の端のデータの掲示板。 */
    public static final RegistryObject<Block> PARLOR_BOARD = BLOCKS.register("parlor_board", () ->
            new jp.amemaru.lostconnection.casino.parlor.block.ParlorBoardBlock(parlor(MapColor.COLOR_BLACK).lightLevel(s -> 8)));
    /** 台の前の丸い腰かけ（通り抜けられる）。 */
    public static final RegistryObject<Block> PARLOR_STOOL = BLOCKS.register("parlor_stool", () ->
            new jp.amemaru.lostconnection.casino.parlor.block.ParlorStoolBlock(parlor(MapColor.COLOR_RED).noCollission()));

    private static RegistryObject<Block> machine(String name, String model, MapColor color) {
        return BLOCKS.register(name, () -> new jp.amemaru.lostconnection.casino.parlor.block.GameMachineBlock(model,
                parlor(color).lightLevel(state -> state.getValue(jp.amemaru.lostconnection.casino.parlor.block.GameMachineBlock.LIT)
                        ? 12 : 7)));
    }

    /** 遊技場のブロック（サバイバル・アドベンチャーでは壊せない。街の施設のため）。 */
    private static BlockBehaviour.Properties parlor(MapColor color) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength(-1.0F, 3600000.0F)
                .sound(SoundType.METAL)
                .noOcclusion()
                .pushReaction(PushReaction.BLOCK);
    }

    /** 工房の作業台（サバイバル・アドベンチャーでは壊せない。街の施設のため）。 */
    private static BlockBehaviour.Properties workbench(MapColor color) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength(-1.0F, 3600000.0F)
                .sound(SoundType.WOOD)
                .noOcclusion()
                .pushReaction(PushReaction.BLOCK);
    }

    private ModBlocks() {
    }
}
