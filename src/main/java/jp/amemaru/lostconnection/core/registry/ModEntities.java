package jp.amemaru.lostconnection.core.registry;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.CrystalBee;
import jp.amemaru.lostconnection.enemy.IshikureSoldier;
import jp.amemaru.lostconnection.enemy.KakekibaWolf;
import jp.amemaru.lostconnection.enemy.Tsunomofu;
import jp.amemaru.lostconnection.entity.CrystalNeedle;
import jp.amemaru.lostconnection.entity.LampBolt;
import jp.amemaru.lostconnection.entity.TrainingDummy;
import jp.amemaru.lostconnection.loot.LootItemEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** エンティティの登録。 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AmemaruMod.MOD_ID);

    /** 訓練人形。 */
    public static final RegistryObject<EntityType<TrainingDummy>> TRAINING_DUMMY = ENTITIES.register("training_dummy", () ->
            EntityType.Builder.<TrainingDummy>of(TrainingDummy::new, MobCategory.MISC)
                    .sized(0.6F, 1.9F)
                    .clientTrackingRange(10)
                    .build(AmemaruMod.id("training_dummy").toString()));

    /** 灯火弾などのスキルの弾。 */
    public static final RegistryObject<EntityType<LampBolt>> LAMP_BOLT = ENTITIES.register("lamp_bolt", () ->
            EntityType.Builder.<LampBolt>of(LampBolt::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .clientTrackingRange(6)
                    .updateInterval(2)
                    .noSave()
                    .build(AmemaruMod.id("lamp_bolt").toString()));

    // ---- 1階「始まりの草原」の敵（Phase 3）

    /** ツノモフ。 */
    public static final RegistryObject<EntityType<Tsunomofu>> TSUNOMOFU = ENTITIES.register("tsunomofu", () ->
            EntityType.Builder.<Tsunomofu>of(Tsunomofu::new, MobCategory.MONSTER)
                    .sized(0.9F, 0.9F)
                    .clientTrackingRange(8)
                    .setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("tsunomofu").toString()));

    /** 石くれ兵。 */
    public static final RegistryObject<EntityType<IshikureSoldier>> ISHIKURE_SOLDIER = ENTITIES.register("ishikure_soldier", () ->
            EntityType.Builder.<IshikureSoldier>of(IshikureSoldier::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.1F)
                    .clientTrackingRange(8)
                    .setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("ishikure_soldier").toString()));

    /** 結晶蜂。 */
    public static final RegistryObject<EntityType<CrystalBee>> CRYSTAL_BEE = ENTITIES.register("crystal_bee", () ->
            EntityType.Builder.<CrystalBee>of(CrystalBee::new, MobCategory.MONSTER)
                    .sized(0.7F, 0.6F)
                    .clientTrackingRange(8)
                    .setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("crystal_bee").toString()));

    /** 欠け牙の狼。 */
    public static final RegistryObject<EntityType<KakekibaWolf>> KAKEKIBA_WOLF = ENTITIES.register("kakekiba_wolf", () ->
            EntityType.Builder.<KakekibaWolf>of(KakekibaWolf::new, MobCategory.MONSTER)
                    .sized(0.8F, 0.95F)
                    .clientTrackingRange(8)
                    .setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("kakekiba_wolf").toString()));

    /** 結晶蜂の針。 */
    public static final RegistryObject<EntityType<CrystalNeedle>> CRYSTAL_NEEDLE = ENTITIES.register("crystal_needle", () ->
            EntityType.Builder.<CrystalNeedle>of(CrystalNeedle::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(6)
                    .updateInterval(2)
                    .noSave()
                    .build(AmemaruMod.id("crystal_needle").toString()));

    /** 倒した人だけが拾えるドロップ（ほかの人には見えない）。 */
    public static final RegistryObject<EntityType<LootItemEntity>> LOOT_ITEM = ENTITIES.register("loot_item", () ->
            EntityType.Builder.<LootItemEntity>of(LootItemEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(6)
                    .updateInterval(20)
                    .build(AmemaruMod.id("loot_item").toString()));

    // ---- Phase 5：NPC と、1階のボス

    /** 街のNPC（倒せない、押されない、その場から動かない。Phase 0-B 4.4）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.npc.NpcEntity>> NPC = ENTITIES.register("npc", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.npc.NpcEntity>of(jp.amemaru.lostconnection.npc.NpcEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .build(AmemaruMod.id("npc").toString()));

    // ---- Phase 8 その1：2階「忘れられた森」の敵（Phase 0-A 9章）
    /** 迷い灯（道から外れた方へ誘う光の玉）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.forest.MayoiBi>> MAYOI_BI = ENTITIES.register("mayoi_bi", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.forest.MayoiBi>of(jp.amemaru.lostconnection.enemy.forest.MayoiBi::new,
                            MobCategory.MONSTER)
                    .sized(0.6F, 0.6F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("mayoi_bi").toString()));
    /** 樹皮兵（古代の植樹管理人形）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.forest.Juhihei>> JUHIHEI = ENTITIES.register("juhihei", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.forest.Juhihei>of(jp.amemaru.lostconnection.enemy.forest.Juhihei::new,
                            MobCategory.MONSTER)
                    .sized(1.0F, 2.3F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("juhihei").toString()));
    /** ポコダケ（毒の胞子を出すキノコ）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.forest.Pokodake>> POKODAKE = ENTITIES.register("pokodake", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.forest.Pokodake>of(jp.amemaru.lostconnection.enemy.forest.Pokodake::new,
                            MobCategory.MONSTER)
                    .sized(0.9F, 1.0F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("pokodake").toString()));
    /** 葉影ギツネ（素早く、背後を狙う）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.forest.HakageKitsune>> HAKAGE_KITSUNE =
            ENTITIES.register("hakage_kitsune", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.forest.HakageKitsune>of(jp.amemaru.lostconnection.enemy.forest.HakageKitsune::new,
                            MobCategory.MONSTER)
                    .sized(0.7F, 0.8F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("hakage_kitsune").toString()));

    /** 2階のボス、森番の古樹オールドウォード（Phase 0-A 9章。動かない大木）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.OldWard>> OLD_WARD = ENTITIES.register("old_ward", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.OldWard>of(jp.amemaru.lostconnection.enemy.boss.OldWard::new,
                            MobCategory.MONSTER)
                    .sized(2.6F, 5.4F).clientTrackingRange(16).build(AmemaruMod.id("old_ward").toString()));
    /** 古樹の光る節（ボスの幹の弱点）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.OldWardKnot>> OLD_WARD_KNOT =
            ENTITIES.register("old_ward_knot", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.OldWardKnot>of(jp.amemaru.lostconnection.enemy.boss.OldWardKnot::new,
                            MobCategory.MONSTER)
                    .sized(0.8F, 0.8F).clientTrackingRange(16).updateInterval(1).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("old_ward_knot").toString()));

    // ---- Phase 8 その2：3階「古代の水路」の敵（Phase 0-A 9章）
    /** 水門ネズミ（群れ）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.waterway.SuimonNezumi>> SUIMON_NEZUMI =
            ENTITIES.register("suimon_nezumi", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.waterway.SuimonNezumi>of(jp.amemaru.lostconnection.enemy.waterway.SuimonNezumi::new,
                            MobCategory.MONSTER)
                    .sized(0.7F, 0.6F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("suimon_nezumi").toString()));
    /** 澱みスライム（分裂する）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.waterway.YodomiSlime>> YODOMI_SLIME =
            ENTITIES.register("yodomi_slime", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.waterway.YodomiSlime>of(jp.amemaru.lostconnection.enemy.waterway.YodomiSlime::new,
                            MobCategory.MONSTER)
                    .sized(1.3F, 1.2F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("yodomi_slime").toString()));
    /** 水路掃除機兵（古代の清掃機械。正面の装甲）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.waterway.Soujikihei>> SOUJIKIHEI =
            ENTITIES.register("soujikihei", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.waterway.Soujikihei>of(jp.amemaru.lostconnection.enemy.waterway.Soujikihei::new,
                            MobCategory.MONSTER)
                    .sized(1.2F, 1.9F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("soujikihei").toString()));
    /** 牙ナマズ（水中から跳ねる）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.waterway.KibaNamazu>> KIBA_NAMAZU =
            ENTITIES.register("kiba_namazu", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.waterway.KibaNamazu>of(jp.amemaru.lostconnection.enemy.waterway.KibaNamazu::new,
                            MobCategory.MONSTER)
                    .sized(1.4F, 0.8F).clientTrackingRange(8).updateInterval(2).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("kiba_namazu").toString()));
    /** 3階のボス、大水門の番人ハイドラム（Phase 0-A 9章）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.Hydram>> HYDRAM = ENTITIES.register("hydram", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.Hydram>of(jp.amemaru.lostconnection.enemy.boss.Hydram::new,
                            MobCategory.MONSTER)
                    .sized(3.2F, 6.4F).clientTrackingRange(16).updateInterval(2).build(AmemaruMod.id("hydram").toString()));

    // ---- 11月24日：4階「崩壊した神殿」の敵（Phase 0-A 9章）
    /** 沈黙の石像（近づくと動き出す）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.temple.SilentStatue>> SILENT_STATUE =
            ENTITIES.register("silent_statue", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.temple.SilentStatue>of(jp.amemaru.lostconnection.enemy.temple.SilentStatue::new,
                            MobCategory.MONSTER)
                    .sized(1.1F, 2.6F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("silent_statue").toString()));
    /** 祈り手の残響（仲間を歌で治す）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.temple.PrayerEcho>> PRAYER_ECHO =
            ENTITIES.register("prayer_echo", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.temple.PrayerEcho>of(jp.amemaru.lostconnection.enemy.temple.PrayerEcho::new,
                            MobCategory.MONSTER)
                    .sized(0.8F, 1.9F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("prayer_echo").toString()));
    /** 結晶甲虫（硬いが魔法に弱い）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.temple.CrystalBeetle>> CRYSTAL_BEETLE =
            ENTITIES.register("crystal_beetle", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.temple.CrystalBeetle>of(jp.amemaru.lostconnection.enemy.temple.CrystalBeetle::new,
                            MobCategory.MONSTER)
                    .sized(1.4F, 1.0F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("crystal_beetle").toString()));
    /** 欠けた聖獣（神殿の守護獣がロストで欠けたもの）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.temple.BrokenBeast>> BROKEN_BEAST =
            ENTITIES.register("broken_beast", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.temple.BrokenBeast>of(jp.amemaru.lostconnection.enemy.temple.BrokenBeast::new,
                            MobCategory.MONSTER)
                    .sized(1.3F, 1.5F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("broken_beast").toString()));
    /** 4階のボス、祈りの残響カンターレ（Phase 0-A 9章）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.Cantare>> CANTARE = ENTITIES.register("cantare", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.Cantare>of(jp.amemaru.lostconnection.enemy.boss.Cantare::new,
                            MobCategory.MONSTER)
                    .sized(2.4F, 4.2F).clientTrackingRange(16).updateInterval(2).build(AmemaruMod.id("cantare").toString()));

    // ---- 11月24日：5階「古代守護者の祭壇」の敵（Phase 0-A 9章）
    /** 監視眼ウォッチャー（浮かぶ目。見つかると守護者が強くなる）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.altar.Watcher>> WATCHER = ENTITIES.register("watcher", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.altar.Watcher>of(jp.amemaru.lostconnection.enemy.altar.Watcher::new,
                            MobCategory.MONSTER)
                    .sized(1.0F, 1.0F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("watcher").toString()));
    /** 防衛兵センチネル（盾持ち）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.altar.Sentinel>> SENTINEL = ENTITIES.register("sentinel", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.altar.Sentinel>of(jp.amemaru.lostconnection.enemy.altar.Sentinel::new,
                            MobCategory.MONSTER)
                    .sized(1.0F, 2.3F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("sentinel").toString()));
    /** 修復ドローン（守護者を回復する）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.altar.RepairDrone>> REPAIR_DRONE =
            ENTITIES.register("repair_drone", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.altar.RepairDrone>of(jp.amemaru.lostconnection.enemy.altar.RepairDrone::new,
                            MobCategory.MONSTER)
                    .sized(0.7F, 0.6F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("repair_drone").toString()));
    /** 5階のボス、古代守護者（第1章の章ボス。Phase 0-A 9章・10章）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.AncientGuardian>> ANCIENT_GUARDIAN =
            ENTITIES.register("ancient_guardian", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.AncientGuardian>of(jp.amemaru.lostconnection.enemy.boss.AncientGuardian::new,
                            MobCategory.MONSTER)
                    .sized(2.6F, 5.2F).clientTrackingRange(16).updateInterval(2).build(AmemaruMod.id("ancient_guardian").toString()));

    // ---- 11月25日：6階「凍結した村」の敵（Phase 0-A 9章）
    /** 霜狼（群れで動く。噛まれると凍える）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.village.FrostWolf>> FROST_WOLF =
            ENTITIES.register("frost_wolf", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.village.FrostWolf>of(jp.amemaru.lostconnection.enemy.village.FrostWolf::new,
                            MobCategory.MONSTER)
                    .sized(0.8F, 0.95F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("frost_wolf").toString()));
    /** 氷像の残響（村人の氷像の一部が、近づくと動く）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.village.StatueEcho>> STATUE_ECHO =
            ENTITIES.register("statue_echo", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.village.StatueEcho>of(jp.amemaru.lostconnection.enemy.village.StatueEcho::new,
                            MobCategory.MONSTER)
                    .sized(0.6F, 1.8F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("statue_echo").toString()));
    /** 凍て鳥（吹雪を起こす）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.village.FrostBird>> FROST_BIRD =
            ENTITIES.register("frost_bird", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.village.FrostBird>of(jp.amemaru.lostconnection.enemy.village.FrostBird::new,
                            MobCategory.MONSTER)
                    .sized(0.9F, 0.7F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("frost_bird").toString()));
    /** 霜の欠け熊（大型）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.village.FrostBear>> FROST_BEAR =
            ENTITIES.register("frost_bear", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.village.FrostBear>of(jp.amemaru.lostconnection.enemy.village.FrostBear::new,
                            MobCategory.MONSTER)
                    .sized(1.6F, 1.6F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("frost_bear").toString()));
    /** 6階のボス、村長の残響オルド（Phase 0-A 9章）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.Ordo>> ORDO = ENTITIES.register("ordo", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.Ordo>of(jp.amemaru.lostconnection.enemy.boss.Ordo::new, MobCategory.MONSTER)
                    .sized(1.3F, 3.2F).clientTrackingRange(16).updateInterval(2).build(AmemaruMod.id("ordo").toString()));

    // ---- 11月25日：7階「氷の森林」の敵（Phase 0-A 9章）
    /** 写し身（プレイヤーの姿を真似る。名前は「？？？」。斬られると「薄れ」）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.iceforest.Mimic>> MIMIC =
            ENTITIES.register("mimic", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.iceforest.Mimic>of(jp.amemaru.lostconnection.enemy.iceforest.Mimic::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.8F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("mimic").toString()));
    /** 氷角鹿（角で突き、突進する）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.iceforest.IceStag>> ICE_STAG =
            ENTITIES.register("ice_stag", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.iceforest.IceStag>of(jp.amemaru.lostconnection.enemy.iceforest.IceStag::new, MobCategory.MONSTER)
                    .sized(0.9F, 1.5F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("ice_stag").toString()));
    /** つらら蝙蝠（つららを撃つ）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.iceforest.IcicleBat>> ICICLE_BAT =
            ENTITIES.register("icicle_bat", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.iceforest.IcicleBat>of(jp.amemaru.lostconnection.enemy.iceforest.IcicleBat::new, MobCategory.MONSTER)
                    .sized(0.7F, 0.6F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("icicle_bat").toString()));
    /** 吹雪の精（吹雪に打たれると「薄れ」）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.iceforest.BlizzardSpirit>> BLIZZARD_SPIRIT =
            ENTITIES.register("blizzard_spirit", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.iceforest.BlizzardSpirit>of(jp.amemaru.lostconnection.enemy.iceforest.BlizzardSpirit::new, MobCategory.MONSTER)
                    .sized(0.8F, 1.7F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("blizzard_spirit").toString()));
    /** 7階のボス、鏡像獣リフレクタ（Phase 0-A 9章）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.Reflecta>> REFLECTA =
            ENTITIES.register("reflecta", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.Reflecta>of(jp.amemaru.lostconnection.enemy.boss.Reflecta::new, MobCategory.MONSTER)
                    .sized(2.4F, 2.8F).clientTrackingRange(16).updateInterval(2).build(AmemaruMod.id("reflecta").toString()));

    // ---- 11月25日：8階「沈黙の湖」の敵（Phase 0-A 9章）
    /** 無音の大魚（氷の下から襲う。割れ目が予兆）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.lake.SilentFish>> SILENT_FISH =
            ENTITIES.register("silent_fish", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.lake.SilentFish>of(jp.amemaru.lostconnection.enemy.lake.SilentFish::new, MobCategory.MONSTER)
                    .sized(1.6F, 0.9F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("silent_fish").toString()));
    /** 声喰い（近くにいると効果音が消える）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.lake.VoiceEater>> VOICE_EATER =
            ENTITIES.register("voice_eater", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.lake.VoiceEater>of(jp.amemaru.lostconnection.enemy.lake.VoiceEater::new, MobCategory.MONSTER)
                    .sized(1.0F, 1.1F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("voice_eater").toString()));
    /** 凍て鶴（くちばしで突き、翼で吹雪を叩きつける）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.lake.FrostCrane>> FROST_CRANE =
            ENTITIES.register("frost_crane", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.lake.FrostCrane>of(jp.amemaru.lostconnection.enemy.lake.FrostCrane::new, MobCategory.MONSTER)
                    .sized(0.8F, 1.9F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("frost_crane").toString()));
    /** 氷霧の亡霊（触れられると「断線」）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.lake.FogWraith>> FOG_WRAITH =
            ENTITIES.register("fog_wraith", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.lake.FogWraith>of(jp.amemaru.lostconnection.enemy.lake.FogWraith::new, MobCategory.MONSTER)
                    .sized(0.8F, 1.8F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("fog_wraith").toString()));
    /** 8階のボス、声なき湖主ムーネ（Phase 0-A 9章）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.Mune>> MUNE =
            ENTITIES.register("mune", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.Mune>of(jp.amemaru.lostconnection.enemy.boss.Mune::new, MobCategory.MONSTER)
                    .sized(3.2F, 2.0F).clientTrackingRange(16).updateInterval(2).build(AmemaruMod.id("mune").toString()));

    // ---------------------------------------------------------------- 11月28日：9階「氷結した王城」
    /** 凍れる近衛兵（像のまま立ち、近づくと目を覚ます。塔の盾と隊列。近衛長の部下にもなる）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.castle.FrozenGuard>> FROZEN_GUARD =
            ENTITIES.register("frozen_guard", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.castle.FrozenGuard>of(jp.amemaru.lostconnection.enemy.castle.FrozenGuard::new, MobCategory.MONSTER)
                    .sized(0.8F, 2.2F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("frozen_guard").toString()));
    /** 氷の騎兵（槍の突撃。壁にぶつかると転ぶ）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.castle.IceCavalry>> ICE_CAVALRY =
            ENTITIES.register("ice_cavalry", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.castle.IceCavalry>of(jp.amemaru.lostconnection.enemy.castle.IceCavalry::new, MobCategory.MONSTER)
                    .sized(1.4F, 2.8F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("ice_cavalry").toString()));
    /** 書架霊（頁を撃つ魔法。当たると「薄れ」）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.castle.ShelfWraith>> SHELF_WRAITH =
            ENTITIES.register("shelf_wraith", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.castle.ShelfWraith>of(jp.amemaru.lostconnection.enemy.castle.ShelfWraith::new, MobCategory.MONSTER)
                    .sized(0.8F, 1.9F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("shelf_wraith").toString()));
    /** 霜の猟犬（群れで、霜の匂いのついた人を追う）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.castle.FrostHound>> FROST_HOUND =
            ENTITIES.register("frost_hound", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.castle.FrostHound>of(jp.amemaru.lostconnection.enemy.castle.FrostHound::new, MobCategory.MONSTER)
                    .sized(0.8F, 1.0F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("frost_hound").toString()));
    /** 忘れられた侍女（傷ついた城の敵を介抱する。人が近づくと離れる）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.castle.ForgottenMaid>> FORGOTTEN_MAID =
            ENTITIES.register("forgotten_maid", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.castle.ForgottenMaid>of(jp.amemaru.lostconnection.enemy.castle.ForgottenMaid::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.85F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("forgotten_maid").toString()));
    /** 9階のボス、氷の近衛長ヴァルグリム（Phase 0-A 9章）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.Valgrim>> VALGRIM =
            ENTITIES.register("valgrim", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.Valgrim>of(jp.amemaru.lostconnection.enemy.boss.Valgrim::new, MobCategory.MONSTER)
                    .sized(1.4F, 3.4F).clientTrackingRange(16).updateInterval(2).build(AmemaruMod.id("valgrim").toString()));

    // ---------------------------------------------------------------- 11月30日：10階「忘却の玉座」
    /** 忘却の侍従（手燭の一振り・忘却の礼。侍従長は凍てつく抱擁）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.throne.ForgottenAttendant>> FORGOTTEN_ATTENDANT =
            ENTITIES.register("forgotten_attendant", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.throne.ForgottenAttendant>of(jp.amemaru.lostconnection.enemy.throne.ForgottenAttendant::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.9F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("forgotten_attendant").toString()));
    /** 氷華のつぼみ（動かない。人が近づくとひらき、ひらききると弾ける）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.throne.IceBud>> ICE_BUD =
            ENTITIES.register("ice_bud", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.throne.IceBud>of(jp.amemaru.lostconnection.enemy.throne.IceBud::new, MobCategory.MONSTER)
                    .sized(0.8F, 1.2F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("ice_bud").toString()));
    /** 記憶喰い（噛むと連携支援と障壁を食べ、倒されると弾けて、まわりの強化を消す）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.throne.MemoryEater>> MEMORY_EATER =
            ENTITIES.register("memory_eater", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.throne.MemoryEater>of(jp.amemaru.lostconnection.enemy.throne.MemoryEater::new, MobCategory.MONSTER)
                    .sized(1.0F, 1.3F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("memory_eater").toString()));
    /** 10階のボス、忘却の女王（Phase 0-A 10章。章ボス・レイド）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.ForgottenQueen>> FORGOTTEN_QUEEN =
            ENTITIES.register("forgotten_queen", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.ForgottenQueen>of(jp.amemaru.lostconnection.enemy.boss.ForgottenQueen::new, MobCategory.MONSTER)
                    .sized(1.2F, 3.4F).clientTrackingRange(20).updateInterval(2).build(AmemaruMod.id("forgotten_queen").toString()));

    // ---------------------------------------------------------------- 11月30日：11階「灼熱の坑道」
    /** 掘削ゴーレム（正面は硬く、背中はもろい。掘進で突き進む）。錆鉄の掘削長も同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.mine.DrillGolem>> DRILL_GOLEM =
            ENTITIES.register("drill_golem", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.mine.DrillGolem>of(jp.amemaru.lostconnection.enemy.mine.DrillGolem::new, MobCategory.MONSTER)
                    .sized(1.4F, 2.6F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("drill_golem").toString()));
    /** 溶岩トカゲ（溶岩の唾。灼鋼の原石をくわえたものは巣へ逃げる）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.mine.LavaLizard>> LAVA_LIZARD =
            ENTITIES.register("lava_lizard", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.mine.LavaLizard>of(jp.amemaru.lostconnection.enemy.mine.LavaLizard::new, MobCategory.MONSTER)
                    .sized(1.3F, 0.9F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("lava_lizard").toString()));
    /** 火喰いコウモリ（火の粉の弾。炎呑みの大コウモリは炎の息）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.mine.FireBat>> FIRE_BAT =
            ENTITIES.register("fire_bat", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.mine.FireBat>of(jp.amemaru.lostconnection.enemy.mine.FireBat::new, MobCategory.MONSTER)
                    .sized(0.9F, 0.8F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("fire_bat").toString()));
    /** 坑夫の残響（手を止めずに掘る。近づくとつぶやく）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.mine.MinerEcho>> MINER_ECHO =
            ENTITIES.register("miner_echo", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.mine.MinerEcho>of(jp.amemaru.lostconnection.enemy.mine.MinerEcho::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.9F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("miner_echo").toString()));
    /** 爆ぜ岩（岩に化け、近づくと爆ぜる）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.mine.BurstRock>> BURST_ROCK =
            ENTITIES.register("burst_rock", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.mine.BurstRock>of(jp.amemaru.lostconnection.enemy.mine.BurstRock::new, MobCategory.MONSTER)
                    .sized(1.2F, 1.1F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("burst_rock").toString()));
    /** 11階のボス、掘削機兵グランドボーラー（大きい。突撃が速いので、位置を毎 tick 送る）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.GrandBorer>> GRAND_BORER =
            ENTITIES.register("grand_borer", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.GrandBorer>of(jp.amemaru.lostconnection.enemy.boss.GrandBorer::new, MobCategory.MONSTER)
                    .sized(3.0F, 3.4F).clientTrackingRange(20).updateInterval(1).build(AmemaruMod.id("grand_borer").toString()));

    // ---------------------------------------------------------------- 12月1日：12階「溶岩の工房」
    /** 自動槌（動かない。拍で前を打ち、打った直後は弱い）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.forge.AutoHammer>> AUTO_HAMMER =
            ENTITIES.register("auto_hammer", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.forge.AutoHammer>of(jp.amemaru.lostconnection.enemy.forge.AutoHammer::new, MobCategory.MONSTER)
                    .sized(1.4F, 2.6F).fireImmune().clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("auto_hammer").toString()));
    /** 溶鉄スライム（溶鉄の跡。冷やすと固まる。倒すと2つに分かれる）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.forge.MoltenSlime>> MOLTEN_SLIME =
            ENTITIES.register("molten_slime", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.forge.MoltenSlime>of(jp.amemaru.lostconnection.enemy.forge.MoltenSlime::new, MobCategory.MONSTER)
                    .sized(1.3F, 1.1F).fireImmune().clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("molten_slime").toString()));
    /** 鋳型の騎士（盾。初めて倒れると鋳型に戻る）。鋳型の騎士長も同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.forge.MoldKnight>> MOLD_KNIGHT =
            ENTITIES.register("mold_knight", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.forge.MoldKnight>of(jp.amemaru.lostconnection.enemy.forge.MoldKnight::new, MobCategory.MONSTER)
                    .sized(0.8F, 2.3F).fireImmune().clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("mold_knight").toString()));
    /** 火花の精（飛ぶ。火花の針。倒れると爆ぜて熱）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.forge.SparkSprite>> SPARK_SPRITE =
            ENTITIES.register("spark_sprite", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.forge.SparkSprite>of(jp.amemaru.lostconnection.enemy.forge.SparkSprite::new, MobCategory.MONSTER)
                    .sized(0.7F, 0.7F).fireImmune().clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("spark_sprite").toString()));
    /** 炉の番犬（跳びかかる・噛む・遠吠え）。灼牙の番犬・地金をくわえた番犬も同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.forge.ForgeHound>> FORGE_HOUND =
            ENTITIES.register("forge_hound", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.forge.ForgeHound>of(jp.amemaru.lostconnection.enemy.forge.ForgeHound::new, MobCategory.MONSTER)
                    .sized(1.0F, 1.1F).fireImmune().clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("forge_hound").toString()));
    /** 12階のボス、炉心の巨人フォージハート（とても大きい）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.Forgeheart>> FORGEHEART =
            ENTITIES.register("forgeheart", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.Forgeheart>of(jp.amemaru.lostconnection.enemy.boss.Forgeheart::new, MobCategory.MONSTER)
                    .sized(2.8F, 4.4F).fireImmune().clientTrackingRange(20).updateInterval(2).build(AmemaruMod.id("forgeheart").toString()));
    /** 冷却材の瓶（投げると割れて、まわりを冷やす）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.tower.forge.CoolantFlask>> COOLANT_FLASK =
            ENTITIES.register("coolant_flask", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.tower.forge.CoolantFlask>of(jp.amemaru.lostconnection.tower.forge.CoolantFlask::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(6).updateInterval(5).noSave().build(AmemaruMod.id("coolant_flask").toString()));
    // ---------------------------------------------------------------- 12月1日：13階「崩壊した研究都市」
    /** 警備機兵ウォーデン（盾の正面は硬く、背中の核は弱い。拘束の警棒）。警備統括機・応援の機兵も同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.archive.Warden>> WARDEN = ENTITIES.register("warden", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.archive.Warden>of(jp.amemaru.lostconnection.enemy.archive.Warden::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.4F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("warden").toString()));
    /** 失敗作（白くちらつく間は手ごたえがない。爪で薄れ）。融けあった失敗作も同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.archive.FailedChimera>> FAILED_CHIMERA = ENTITIES.register("failed_chimera", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.archive.FailedChimera>of(jp.amemaru.lostconnection.enemy.archive.FailedChimera::new, MobCategory.MONSTER)
                    .sized(1.2F, 1.4F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("failed_chimera").toString()));
    /** ログゴースト（浮かぶ。光の文字で静寂。最後の言葉をくり返す）。記録の写しを抱えたログゴーストも同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.archive.LogGhost>> LOG_GHOST = ENTITIES.register("log_ghost", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.archive.LogGhost>of(jp.amemaru.lostconnection.enemy.archive.LogGhost::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.9F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("log_ghost").toString()));
    /** 浮遊観測球（浮かぶ。光の針。照らした人を、まわりの敵が狙う）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.archive.ObserverOrb>> OBSERVER_ORB = ENTITIES.register("observer_orb", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.archive.ObserverOrb>of(jp.amemaru.lostconnection.enemy.archive.ObserverOrb::new, MobCategory.MONSTER)
                    .sized(0.8F, 0.8F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("observer_orb").toString()));
    /** 13階のボス、記録管理機アーキビスト（とても大きい）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.Archivist>> ARCHIVIST =
            ENTITIES.register("archivist", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.Archivist>of(jp.amemaru.lostconnection.enemy.boss.Archivist::new, MobCategory.MONSTER)
                    .sized(3.0F, 4.2F).fireImmune().clientTrackingRange(20).updateInterval(2).build(AmemaruMod.id("archivist").toString()));
    // ---------------------------------------------------------------- 12月1日：14階「封印された実験区画」
    /** 隔離兵器（人と人のまん中に、少しの間だけ白い壁を立てる。孤立した人に強い）。応援の隔離兵器も同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.lab.Isolator>> ISOLATOR = ENTITIES.register("isolator", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.lab.Isolator>of(jp.amemaru.lostconnection.enemy.lab.Isolator::new, MobCategory.MONSTER)
                    .sized(1.3F, 2.0F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("isolator").toString()));
    /** 同期体ユニゾン（3体の隊。同じ動き・ダメージの共有）。同期体の二重唱デュエットも同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.lab.Unison>> UNISON = ENTITIES.register("unison", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.lab.Unison>of(jp.amemaru.lostconnection.enemy.lab.Unison::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.95F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("unison").toString()));
    /** 警報ドローン（浮かぶ。見続けると警報が鳴り、敵が駆けつける）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.lab.AlarmDrone>> ALARM_DRONE = ENTITIES.register("alarm_drone", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.lab.AlarmDrone>of(jp.amemaru.lostconnection.enemy.lab.AlarmDrone::new, MobCategory.MONSTER)
                    .sized(0.9F, 0.7F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("alarm_drone").toString()));
    /** 欠落の塊（触れるとロスト状態「乱れ」）。欠落の母塊も同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.lab.LacunaMass>> LACUNA_MASS = ENTITIES.register("lacuna_mass", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.lab.LacunaMass>of(jp.amemaru.lostconnection.enemy.lab.LacunaMass::new, MobCategory.MONSTER)
                    .sized(1.1F, 1.1F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("lacuna_mass").toString()));
    /** 14階のボス、同期体の集合コーラス（とても大きい）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.Chorus>> CHORUS =
            ENTITIES.register("chorus", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.Chorus>of(jp.amemaru.lostconnection.enemy.boss.Chorus::new, MobCategory.MONSTER)
                    .sized(2.6F, 4.4F).fireImmune().clientTrackingRange(20).updateInterval(2).build(AmemaruMod.id("chorus").toString()));
    /** コーラスの分かれた体（第2段階。HPはボスとひとつ。保存しない）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.ChorusPart>> CHORUS_PART =
            ENTITIES.register("chorus_part", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.ChorusPart>of(jp.amemaru.lostconnection.enemy.boss.ChorusPart::new, MobCategory.MONSTER)
                    .sized(2.0F, 3.4F).fireImmune().noSave().clientTrackingRange(20).updateInterval(2)
                    .setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("chorus_part").toString()));
    // ---------------------------------------------------------------- 12月1日：15階「召喚装置の中枢」
    /** 断絶の刃（仲間をつなぐ線を切る、白い刃の人形）。白鋏の処刑人形も同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.nexus.SeveringBlade>> SEVERING_BLADE =
            ENTITIES.register("severing_blade", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.nexus.SeveringBlade>of(jp.amemaru.lostconnection.enemy.nexus.SeveringBlade::new, MobCategory.MONSTER)
                    .sized(0.7F, 2.1F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("severing_blade").toString()));
    /** 無垢の歩哨（白い幾何学の兵。白の閃きで名前を奪う。隊列を組むと硬い）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.nexus.InnocentSentry>> INNOCENT_SENTRY =
            ENTITIES.register("innocent_sentry", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.nexus.InnocentSentry>of(jp.amemaru.lostconnection.enemy.nexus.InnocentSentry::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.2F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("innocent_sentry").toString()));
    /** 観測装置の暴走体（浮かぶレンズ。離れた人を孤立させる）。主観測機も同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.nexus.RunawayObserver>> RUNAWAY_OBSERVER =
            ENTITIES.register("runaway_observer", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.nexus.RunawayObserver>of(jp.amemaru.lostconnection.enemy.nexus.RunawayObserver::new, MobCategory.MONSTER)
                    .sized(1.0F, 1.0F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("runaway_observer").toString()));
    /** 15階の章ボス、断絶の執行者（レイド。とても大きい）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.Executor>> EXECUTOR =
            ENTITIES.register("executor", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.Executor>of(jp.amemaru.lostconnection.enemy.boss.Executor::new, MobCategory.MONSTER)
                    .sized(1.2F, 3.6F).fireImmune().clientTrackingRange(20).updateInterval(2).build(AmemaruMod.id("executor").toString()));
    /** 孤立の檻（執行者の第2段階。1人を閉じこめる。保存しない）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.ExecutorCage>> EXECUTOR_CAGE =
            ENTITIES.register("executor_cage", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.ExecutorCage>of(jp.amemaru.lostconnection.enemy.boss.ExecutorCage::new, MobCategory.MONSTER)
                    .sized(2.2F, 3.0F).fireImmune().noSave().clientTrackingRange(20).updateInterval(2)
                    .setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("executor_cage").toString()));
    // ---------------------------------------------------------------- 12月6日：16階「天空の回廊」
    /** 天翼兵（白金の鎧と白い翼の兵。急降下）。双翼の天翼長（2体1組。対の契り）も同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.sky.WingSoldier>> WING_SOLDIER =
            ENTITIES.register("wing_soldier", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.sky.WingSoldier>of(jp.amemaru.lostconnection.enemy.sky.WingSoldier::new, MobCategory.MONSTER)
                    .sized(0.8F, 2.2F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("wing_soldier").toString()));
    /** 雲鯨の幼体（雲の鯨。霧吹き・体当たり）。雲鯨の母も同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.sky.CloudWhale>> CLOUD_WHALE =
            ENTITIES.register("cloud_whale", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.sky.CloudWhale>of(jp.amemaru.lostconnection.enemy.sky.CloudWhale::new, MobCategory.MONSTER)
                    .sized(1.6F, 1.2F).clientTrackingRange(12).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("cloud_whale").toString()));
    /** 風切りの残響（刃の形の風の精。風の刃・つむじ）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.sky.GaleEcho>> GALE_ECHO =
            ENTITIES.register("gale_echo", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.sky.GaleEcho>of(jp.amemaru.lostconnection.enemy.sky.GaleEcho::new, MobCategory.MONSTER)
                    .sized(0.8F, 1.4F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("gale_echo").toString()));
    /** 白の伝令（NULLの白の眷属。倒すとNULLの短い言葉が聞こえる）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.sky.WhiteHerald>> WHITE_HERALD =
            ENTITIES.register("white_herald", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.sky.WhiteHerald>of(jp.amemaru.lostconnection.enemy.sky.WhiteHerald::new, MobCategory.MONSTER)
                    .sized(0.9F, 1.3F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("white_herald").toString()));
    /** 16階のボス、天門の双翼アルエとルエ（1つの種類。ルエは定義 heaven_wing_rue）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.HeavenWing>> HEAVEN_WING =
            ENTITIES.register("heaven_wing", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.HeavenWing>of(jp.amemaru.lostconnection.enemy.boss.HeavenWing::new, MobCategory.MONSTER)
                    .sized(1.0F, 2.8F).fireImmune().clientTrackingRange(20).updateInterval(2).build(AmemaruMod.id("heaven_wing").toString()));

    // ---------------------------------------------------------------- 12月6日：17階「記憶の庭園」
    /** 庭師人形（剪定鋏の人形。刈りこみ・踏みこみ）。名のある魔物「庭師頭」も同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.garden.GardenDoll>> GARDEN_DOLL =
            ENTITIES.register("garden_doll", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.garden.GardenDoll>of(jp.amemaru.lostconnection.enemy.garden.GardenDoll::new, MobCategory.MONSTER)
                    .sized(0.7F, 2.0F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("garden_doll").toString()));
    /** 記憶喰いの蝶（鱗粉・記憶喰い）。花びらを運ぶ蝶・大翅の記憶喰いも同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.garden.MemoryMoth>> MEMORY_MOTH =
            ENTITIES.register("memory_moth", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.garden.MemoryMoth>of(jp.amemaru.lostconnection.enemy.garden.MemoryMoth::new, MobCategory.MONSTER)
                    .sized(0.9F, 0.9F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("memory_moth").toString()));
    /** 棘の残響（棘の鞭・棘の檻）。名のある魔物「古い棘の残響」も同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.garden.ThornEcho>> THORN_ECHO =
            ENTITIES.register("thorn_echo", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.garden.ThornEcho>of(jp.amemaru.lostconnection.enemy.garden.ThornEcho::new, MobCategory.MONSTER)
                    .sized(1.2F, 1.8F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("thorn_echo").toString()));
    /** 白い花（動かない。触れると「忘却」）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.garden.WhiteBloom>> WHITE_BLOOM =
            ENTITIES.register("white_bloom", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.garden.WhiteBloom>of(jp.amemaru.lostconnection.enemy.garden.WhiteBloom::new, MobCategory.MONSTER)
                    .sized(0.9F, 1.2F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("white_bloom").toString()));
    /** 17階のボス、庭守りの人形ハナモリ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.Hanamori>> HANAMORI =
            ENTITIES.register("hanamori", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.Hanamori>of(jp.amemaru.lostconnection.enemy.boss.Hanamori::new, MobCategory.MONSTER)
                    .sized(1.1F, 3.0F).fireImmune().clientTrackingRange(20).updateInterval(2).build(AmemaruMod.id("hanamori").toString()));

    // ---------------------------------------------------------------- 12月7日：18階「神域の神殿」
    /** 白の神殿騎士（薙ぎ・突き・盾の構え）。名のある魔物「神殿騎士団長」も同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.sanctum.TempleKnight>> TEMPLE_KNIGHT =
            ENTITIES.register("temple_knight", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.sanctum.TempleKnight>of(jp.amemaru.lostconnection.enemy.sanctum.TempleKnight::new, MobCategory.MONSTER)
                    .sized(0.8F, 2.2F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("temple_knight").toString()));
    /** 誓約の石像（眠っていて、近づくと目覚める。ひとりの刃は通らない）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.sanctum.OathStatue>> OATH_STATUE =
            ENTITIES.register("oath_statue", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.sanctum.OathStatue>of(jp.amemaru.lostconnection.enemy.sanctum.OathStatue::new, MobCategory.MONSTER)
                    .sized(1.2F, 2.6F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("oath_statue").toString()));
    /** 沈黙の司祭（沈黙の祈り・白い祈祷）。名のある魔物「沈黙の大司祭」も同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.sanctum.SilentPriest>> SILENT_PRIEST =
            ENTITIES.register("silent_priest", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.sanctum.SilentPriest>of(jp.amemaru.lostconnection.enemy.sanctum.SilentPriest::new, MobCategory.MONSTER)
                    .sized(0.7F, 2.0F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("silent_priest").toString()));
    /** 光喰い（光喰らい）。大いなる光喰い・金箔をかかえた光喰いも同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.sanctum.LightEater>> LIGHT_EATER =
            ENTITIES.register("light_eater", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.sanctum.LightEater>of(jp.amemaru.lostconnection.enemy.sanctum.LightEater::new, MobCategory.MONSTER)
                    .sized(1.0F, 1.0F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("light_eater").toString()));
    /** 白い影（ボスの疑いの型で現れる、にせものの騎士）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.sanctum.DoubtShadow>> DOUBT_SHADOW =
            ENTITIES.register("doubt_shadow", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.sanctum.DoubtShadow>of(jp.amemaru.lostconnection.enemy.sanctum.DoubtShadow::new, MobCategory.MONSTER)
                    .sized(0.8F, 2.2F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("doubt_shadow").toString()));
    /** 18階のボス、問いかけの像。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.Inquirer>> INQUIRER =
            ENTITIES.register("inquirer", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.Inquirer>of(jp.amemaru.lostconnection.enemy.boss.Inquirer::new, MobCategory.MONSTER)
                    .sized(1.2F, 3.2F).fireImmune().clientTrackingRange(20).updateInterval(2).build(AmemaruMod.id("inquirer").toString()));

    // ---------------------------------------------------------------- 12月7日：19階「リンク・コアの守護領域」
    /** 環の守り手（環の打ち・環の投げ・環の守り）。名のある魔物「大いなる環の守り手」も同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.core.RingWarden>> RING_WARDEN =
            ENTITIES.register("ring_warden", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.core.RingWarden>of(jp.amemaru.lostconnection.enemy.core.RingWarden::new, MobCategory.MONSTER)
                    .sized(1.0F, 2.6F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("ring_warden").toString()));
    /** 断絶の尖兵（断ち・断ちの刃。糸を運ぶ人を先にねらう）。名のある魔物「断絶の尖兵長」も同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.core.SeverVanguard>> SEVER_VANGUARD =
            ENTITIES.register("sever_vanguard", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.core.SeverVanguard>of(jp.amemaru.lostconnection.enemy.core.SeverVanguard::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.9F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("sever_vanguard").toString()));
    /** 白の軍勢（群れ。隊列）。名のある魔物「白の軍勢の旗手」・追跡の「糸をくわえた白い影」も同じ。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.core.WhiteHost>> WHITE_HOST =
            ENTITIES.register("white_host", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.core.WhiteHost>of(jp.amemaru.lostconnection.enemy.core.WhiteHost::new, MobCategory.MONSTER)
                    .sized(0.8F, 1.6F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("white_host").toString()));
    /** 循環路の守り霊（味方。光の糸を運ぶ人について飛ぶ。粒だけ）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.tower.core.CircuitSpirit>> CIRCUIT_SPIRIT =
            ENTITIES.register("circuit_spirit", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.tower.core.CircuitSpirit>of(jp.amemaru.lostconnection.tower.core.CircuitSpirit::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(2).noSave().fireImmune()
                    .build(AmemaruMod.id("circuit_spirit").toString()));
    /** 19階のボス、守護領域の核（打てない。4つの門の番人を呼ぶ）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.GateCore>> GATE_CORE =
            ENTITIES.register("gate_core", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.GateCore>of(jp.amemaru.lostconnection.enemy.boss.GateCore::new, MobCategory.MONSTER)
                    .sized(2.0F, 2.0F).fireImmune().clientTrackingRange(24).updateInterval(2).build(AmemaruMod.id("gate_core").toString()));
    /** 断絶の門番（守護領域の四門の、北西の門）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.GateKeeper>> SEVER_KEEPER =
            ENTITIES.register("sever_keeper", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.GateKeeper>of(jp.amemaru.lostconnection.enemy.boss.GateKeeper::new, MobCategory.MONSTER)
                    .sized(1.4F, 3.6F).fireImmune().clientTrackingRange(20).updateInterval(2).build(AmemaruMod.id("sever_keeper").toString()));
    /** 忘却の門番（北東の門）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.GateKeeper>> OBLIVION_KEEPER =
            ENTITIES.register("oblivion_keeper", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.GateKeeper>of(jp.amemaru.lostconnection.enemy.boss.GateKeeper::new, MobCategory.MONSTER)
                    .sized(1.4F, 3.6F).fireImmune().clientTrackingRange(20).updateInterval(2).build(AmemaruMod.id("oblivion_keeper").toString()));
    /** 静寂の門番（南東の門）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.GateKeeper>> SILENCE_KEEPER =
            ENTITIES.register("silence_keeper", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.GateKeeper>of(jp.amemaru.lostconnection.enemy.boss.GateKeeper::new, MobCategory.MONSTER)
                    .sized(1.4F, 3.6F).fireImmune().clientTrackingRange(20).updateInterval(2).build(AmemaruMod.id("silence_keeper").toString()));
    /** 零化の門番（南西の門）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.GateKeeper>> NULL_KEEPER =
            ENTITIES.register("null_keeper", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.GateKeeper>of(jp.amemaru.lostconnection.enemy.boss.GateKeeper::new, MobCategory.MONSTER)
                    .sized(1.4F, 3.6F).fireImmune().clientTrackingRange(20).updateInterval(2).build(AmemaruMod.id("null_keeper").toString()));

    // ---------------------------------------------------------------- 12月7日：20階「世界の中枢」（最終決戦）
    /** 白の眷属（白い指・ひとりの者を狙う。波のように押し寄せる）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.finale.WhiteKin>> WHITE_KIN =
            ENTITIES.register("white_kin", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.finale.WhiteKin>of(jp.amemaru.lostconnection.enemy.finale.WhiteKin::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.5F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("white_kin").toString()));
    /** 零の眷属（宙に浮かぶ白い面。零の輪）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.finale.ZeroKin>> ZERO_KIN =
            ENTITIES.register("zero_kin", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.finale.ZeroKin>of(jp.amemaru.lostconnection.enemy.finale.ZeroKin::new, MobCategory.MONSTER)
                    .sized(0.8F, 0.9F).fireImmune().clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("zero_kin").toString()));
    /** 白の巨眷属（白の殻。三人で打つと割れる）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.finale.WhiteColossus>> WHITE_COLOSSUS =
            ENTITIES.register("white_colossus", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.finale.WhiteColossus>of(jp.amemaru.lostconnection.enemy.finale.WhiteColossus::new, MobCategory.MONSTER)
                    .sized(1.4F, 3.2F).clientTrackingRange(12).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("white_colossus").toString()));
    /** NULL の投影体（断絶の環）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.finale.NullProjection>> SEVER_PROJECTION =
            ENTITIES.register("sever_projection", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.finale.NullProjection>of(jp.amemaru.lostconnection.enemy.finale.NullProjection::new, MobCategory.MONSTER)
                    .sized(1.4F, 3.4F).fireImmune().clientTrackingRange(24).updateInterval(2).build(AmemaruMod.id("sever_projection").toString()));
    /** NULL の投影体（忘却の環）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.finale.NullProjection>> OBLIVION_PROJECTION =
            ENTITIES.register("oblivion_projection", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.finale.NullProjection>of(jp.amemaru.lostconnection.enemy.finale.NullProjection::new, MobCategory.MONSTER)
                    .sized(1.4F, 3.4F).fireImmune().clientTrackingRange(24).updateInterval(2).build(AmemaruMod.id("oblivion_projection").toString()));
    /** NULL の投影体（静寂の環）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.finale.NullProjection>> SILENCE_PROJECTION =
            ENTITIES.register("silence_projection", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.finale.NullProjection>of(jp.amemaru.lostconnection.enemy.finale.NullProjection::new, MobCategory.MONSTER)
                    .sized(1.4F, 3.4F).fireImmune().clientTrackingRange(24).updateInterval(2).build(AmemaruMod.id("silence_projection").toString()));
    /** NULL の投影体（零化の環）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.finale.NullProjection>> ZERO_PROJECTION =
            ENTITIES.register("zero_projection", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.finale.NullProjection>of(jp.amemaru.lostconnection.enemy.finale.NullProjection::new, MobCategory.MONSTER)
                    .sized(1.4F, 3.4F).fireImmune().clientTrackingRange(24).updateInterval(2).build(AmemaruMod.id("zero_projection").toString()));

    /** 12月7日（その19の2）：NULL（コアの間の∅の紋の上に浮かぶ。段階2「白の侵攻」から）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.finale.NullBody>> NULL_BODY =
            ENTITIES.register("null_body", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.finale.NullBody>of(jp.amemaru.lostconnection.enemy.finale.NullBody::new, MobCategory.MONSTER)
                    .sized(1.4F, 3.6F).fireImmune().clientTrackingRange(32).updateInterval(2).build(AmemaruMod.id("null_body").toString()));
    /** 12月7日（その19の2）：白の軍勢の兵（最終決戦の「大結晶の防衛」）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.raid.WhiteRaider>> WHITE_RAIDER =
            ENTITIES.register("white_raider", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.raid.WhiteRaider>of(jp.amemaru.lostconnection.enemy.raid.WhiteRaider::new, MobCategory.MONSTER)
                    .sized(0.8F, 2.0F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("white_raider").toString()));
    /** 12月7日（その19の2）：白の軍勢の大旗手（最終決戦の「大結晶の防衛」の頭）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.raid.WhiteStandard>> WHITE_STANDARD =
            ENTITIES.register("white_standard", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.raid.WhiteStandard>of(jp.amemaru.lostconnection.enemy.raid.WhiteStandard::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.4F).clientTrackingRange(14).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("white_standard").toString()));

    // ---------------------------------------------------------------- 11月30日：街の襲撃（ロストの軍勢）
    /** 白抜けの兵（柱か大結晶へ歩き、叩く。近くの人を斬る）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.raid.LostSoldier>> LOST_SOLDIER =
            ENTITIES.register("lost_soldier", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.raid.LostSoldier>of(jp.amemaru.lostconnection.enemy.raid.LostSoldier::new, MobCategory.MONSTER)
                    .sized(0.7F, 2.0F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("lost_soldier").toString()));
    /** 灯消し（飛んで、ともった結晶灯を消してまわる。人は襲わない）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.raid.LampSnuffer>> LAMP_SNUFFER =
            ENTITIES.register("lamp_snuffer", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.raid.LampSnuffer>of(jp.amemaru.lostconnection.enemy.raid.LampSnuffer::new, MobCategory.MONSTER)
                    .sized(0.6F, 0.9F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("lamp_snuffer").toString()));
    /** 柱かじり（人を追わず、柱をかじる。大かじりは崩せる構え）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.raid.PillarGnawer>> PILLAR_GNAWER =
            ENTITIES.register("pillar_gnawer", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.raid.PillarGnawer>of(jp.amemaru.lostconnection.enemy.raid.PillarGnawer::new, MobCategory.MONSTER)
                    .sized(1.6F, 1.5F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("pillar_gnawer").toString()));
    /** 霧の射手（北門の外などで待ち、近づく人を遠くから射る）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.raid.MistArcher>> MIST_ARCHER =
            ENTITIES.register("mist_archer", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.raid.MistArcher>of(jp.amemaru.lostconnection.enemy.raid.MistArcher::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(8).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("mist_archer").toString()));
    /** 白い角笛の旗手（最後の波の頭。角笛で軍勢を奮い立たせる。倒すと外の軍勢が散る）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.raid.LostHerald>> LOST_HERALD =
            ENTITIES.register("lost_herald", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.raid.LostHerald>of(jp.amemaru.lostconnection.enemy.raid.LostHerald::new, MobCategory.MONSTER)
                    .sized(0.8F, 2.4F).clientTrackingRange(14).setShouldReceiveVelocityUpdates(false)
                    .build(AmemaruMod.id("lost_herald").toString()));

    /** 11階の線路を走る荷車（11月30日。動きは TrackService が決める。保存しない）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.tower.mine.OreCart>> ORE_CART = ENTITIES.register("ore_cart", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.tower.mine.OreCart>of(jp.amemaru.lostconnection.tower.mine.OreCart::new, MobCategory.MISC)
                    .sized(0.98F, 0.7F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .noSave()
                    .fireImmune()
                    .build(AmemaruMod.id("ore_cart").toString()));

    /** 1階のボス、草原の主ヴェルドホーン（Phase 0-A 9章）。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.enemy.boss.Veldhorn>> VELDHORN = ENTITIES.register("veldhorn", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.enemy.boss.Veldhorn>of(jp.amemaru.lostconnection.enemy.boss.Veldhorn::new,
                            MobCategory.MONSTER)
                    .sized(2.6F, 3.2F)
                    .clientTrackingRange(16)
                    // 突進と大跳躍は速いので、位置を毎 tick 送る（なめらかに見せる。11月22日）
                    .updateInterval(1)
                    .build(AmemaruMod.id("veldhorn").toString()));

    /** 地面の印（ボスの技の当たる所。跳んで降りる所・人の足もと。11月22日）。保存しない。 */
    public static final RegistryObject<EntityType<jp.amemaru.lostconnection.entity.GroundMarker>> GROUND_MARKER = ENTITIES.register("ground_marker", () ->
            EntityType.Builder.<jp.amemaru.lostconnection.entity.GroundMarker>of(jp.amemaru.lostconnection.entity.GroundMarker::new, MobCategory.MISC)
                    .sized(0.5F, 0.1F)
                    .clientTrackingRange(8)
                    .updateInterval(20)
                    .noSave()
                    .fireImmune()
                    .build(AmemaruMod.id("ground_marker").toString()));

    private ModEntities() {
    }

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(TRAINING_DUMMY.get(), TrainingDummy.createAttributes().build());
        event.put(TSUNOMOFU.get(), AmemaruMob.createAttributes().build());
        event.put(ISHIKURE_SOLDIER.get(), AmemaruMob.createAttributes().build());
        event.put(CRYSTAL_BEE.get(), CrystalBee.createBeeAttributes().build());
        event.put(KAKEKIBA_WOLF.get(), AmemaruMob.createAttributes().build());
        event.put(NPC.get(), jp.amemaru.lostconnection.npc.NpcEntity.createAttributes().build());
        event.put(VELDHORN.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        event.put(MAYOI_BI.get(), jp.amemaru.lostconnection.enemy.forest.MayoiBi.createLightAttributes().build());
        event.put(JUHIHEI.get(), AmemaruMob.createAttributes().build());
        event.put(POKODAKE.get(), AmemaruMob.createAttributes().build());
        event.put(HAKAGE_KITSUNE.get(), AmemaruMob.createAttributes().build());
        event.put(OLD_WARD.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        event.put(OLD_WARD_KNOT.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
        event.put(SUIMON_NEZUMI.get(), AmemaruMob.createAttributes().build());
        event.put(YODOMI_SLIME.get(), AmemaruMob.createAttributes().build());
        event.put(SOUJIKIHEI.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.7).build());
        event.put(KIBA_NAMAZU.get(), AmemaruMob.createAttributes().build());
        event.put(HYDRAM.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        // 11月24日：4階
        event.put(SILENT_STATUE.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.9).build());
        event.put(PRAYER_ECHO.get(), jp.amemaru.lostconnection.enemy.temple.PrayerEcho.createEchoAttributes().build());
        event.put(CRYSTAL_BEETLE.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.6).build());
        event.put(BROKEN_BEAST.get(), AmemaruMob.createAttributes().build());
        event.put(CANTARE.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        // 11月24日：5階
        event.put(WATCHER.get(), jp.amemaru.lostconnection.enemy.altar.Watcher.createWatcherAttributes().build());
        event.put(SENTINEL.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.8).build());
        event.put(REPAIR_DRONE.get(), jp.amemaru.lostconnection.enemy.altar.RepairDrone.createDroneAttributes().build());
        event.put(ANCIENT_GUARDIAN.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        // 11月25日：6階
        event.put(FROST_WOLF.get(), AmemaruMob.createAttributes().build());
        event.put(STATUE_ECHO.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.9).build());
        event.put(FROST_BIRD.get(), CrystalBee.createBeeAttributes().build());
        event.put(FROST_BEAR.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.7).build());
        event.put(ORDO.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        // 11月25日：7階
        event.put(MIMIC.get(), AmemaruMob.createAttributes().build());
        event.put(ICE_STAG.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.4).build());
        event.put(ICICLE_BAT.get(), CrystalBee.createBeeAttributes().build());
        event.put(BLIZZARD_SPIRIT.get(), CrystalBee.createBeeAttributes().build());
        event.put(REFLECTA.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        // 11月25日：8階
        event.put(SILENT_FISH.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
        event.put(VOICE_EATER.get(), CrystalBee.createBeeAttributes().build());
        event.put(FROST_CRANE.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.3).build());
        event.put(FOG_WRAITH.get(), CrystalBee.createBeeAttributes().build());
        event.put(MUNE.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        // 11月28日：9階
        event.put(FROZEN_GUARD.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.8).build());
        event.put(ICE_CAVALRY.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.9).build());
        event.put(SHELF_WRAITH.get(), CrystalBee.createBeeAttributes().build());
        event.put(FROST_HOUND.get(), AmemaruMob.createAttributes().build());
        event.put(FORGOTTEN_MAID.get(), AmemaruMob.createAttributes().build());
        event.put(VALGRIM.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        // 11月30日：10階
        event.put(FORGOTTEN_ATTENDANT.get(), AmemaruMob.createAttributes().build());
        event.put(ICE_BUD.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
        event.put(MEMORY_EATER.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.4).build());
        event.put(FORGOTTEN_QUEEN.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        // 11月30日：街の襲撃
        event.put(LOST_SOLDIER.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.3).build());
        event.put(LAMP_SNUFFER.get(), CrystalBee.createBeeAttributes().build());
        event.put(PILLAR_GNAWER.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
        event.put(MIST_ARCHER.get(), AmemaruMob.createAttributes().build());
        event.put(LOST_HERALD.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.9).build());
        // 11月30日：11階
        event.put(DRILL_GOLEM.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.8).build());
        event.put(LAVA_LIZARD.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.3).build());
        event.put(FIRE_BAT.get(), CrystalBee.createBeeAttributes().build());
        event.put(MINER_ECHO.get(), AmemaruMob.createAttributes().build());
        event.put(BURST_ROCK.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
        event.put(GRAND_BORER.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        // 12月1日：12階
        event.put(AUTO_HAMMER.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
        event.put(MOLTEN_SLIME.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.5).build());
        event.put(MOLD_KNIGHT.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.6).build());
        event.put(SPARK_SPRITE.get(), CrystalBee.createBeeAttributes().build());
        event.put(FORGE_HOUND.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.2).build());
        event.put(FORGEHEART.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        // 12月1日：13階
        event.put(WARDEN.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.7).build());
        event.put(FAILED_CHIMERA.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.3).build());
        event.put(LOG_GHOST.get(), CrystalBee.createBeeAttributes().build());
        event.put(OBSERVER_ORB.get(), CrystalBee.createBeeAttributes().build());
        event.put(ARCHIVIST.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        // 12月1日：14階
        event.put(ISOLATOR.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.8).build());
        event.put(UNISON.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.4).build());
        event.put(ALARM_DRONE.get(), CrystalBee.createBeeAttributes().build());
        event.put(LACUNA_MASS.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.5).build());
        event.put(CHORUS.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        event.put(CHORUS_PART.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
        // 12月1日：15階
        event.put(SEVERING_BLADE.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.3).build());
        event.put(INNOCENT_SENTRY.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.7).build());
        event.put(RUNAWAY_OBSERVER.get(), CrystalBee.createBeeAttributes().build());
        event.put(EXECUTOR.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        event.put(EXECUTOR_CAGE.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
        // 12月6日：16階
        event.put(WING_SOLDIER.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.5).build());
        event.put(CLOUD_WHALE.get(), CrystalBee.createBeeAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.8).build());
        event.put(GALE_ECHO.get(), CrystalBee.createBeeAttributes().build());
        event.put(WHITE_HERALD.get(), CrystalBee.createBeeAttributes().build());
        event.put(HEAVEN_WING.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        // 12月6日：17階
        event.put(GARDEN_DOLL.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.4).build());
        event.put(MEMORY_MOTH.get(), CrystalBee.createBeeAttributes().build());
        event.put(THORN_ECHO.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.8).build());
        event.put(WHITE_BLOOM.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
        event.put(HANAMORI.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        // 12月7日：18階
        event.put(TEMPLE_KNIGHT.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.6).build());
        event.put(OATH_STATUE.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
        event.put(SILENT_PRIEST.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.2).build());
        event.put(LIGHT_EATER.get(), CrystalBee.createBeeAttributes().build());
        event.put(DOUBT_SHADOW.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.6).build());
        event.put(INQUIRER.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        // 12月7日：19階
        event.put(RING_WARDEN.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.8).build());
        event.put(SEVER_VANGUARD.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.2).build());
        event.put(WHITE_HOST.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.3).build());
        event.put(GATE_CORE.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        event.put(SEVER_KEEPER.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        event.put(OBLIVION_KEEPER.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        event.put(SILENCE_KEEPER.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        event.put(NULL_KEEPER.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        // 12月7日：20階
        event.put(WHITE_KIN.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.1).build());
        event.put(ZERO_KIN.get(), CrystalBee.createBeeAttributes().build());
        event.put(WHITE_COLOSSUS.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.9).build());
        event.put(SEVER_PROJECTION.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        event.put(OBLIVION_PROJECTION.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        event.put(SILENCE_PROJECTION.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        event.put(ZERO_PROJECTION.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        // 12月7日（その19の2）
        event.put(NULL_BODY.get(), jp.amemaru.lostconnection.enemy.boss.AmemaruBoss.createBossAttributes().build());
        event.put(WHITE_RAIDER.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.3).build());
        event.put(WHITE_STANDARD.get(), AmemaruMob.createAttributes().add(
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.9).build());
    }
}
