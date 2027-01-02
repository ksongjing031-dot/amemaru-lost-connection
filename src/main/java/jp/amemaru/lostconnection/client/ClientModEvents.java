package jp.amemaru.lostconnection.client;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.client.fx.FxParticle;
import jp.amemaru.lostconnection.accessory.AccessoryItem;
import jp.amemaru.lostconnection.client.render.AccessoryCurioRenderer;
import jp.amemaru.lostconnection.client.render.AmemaruMobRenderer;
import jp.amemaru.lostconnection.client.render.CrystalNeedleRenderer;
import jp.amemaru.lostconnection.client.render.LampBoltRenderer;
import jp.amemaru.lostconnection.client.render.LootItemRenderer;
import jp.amemaru.lostconnection.client.render.OptionalGlowLayer;
import jp.amemaru.lostconnection.client.screen.AccessoryScreen;
import jp.amemaru.lostconnection.client.screen.WorkshopScreen;
import jp.amemaru.lostconnection.equipment.GearItems;
import jp.amemaru.lostconnection.equipment.Rarity;
import jp.amemaru.lostconnection.item.ItemManifest;
import jp.amemaru.lostconnection.workshop.ModMenus;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.item.Item;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterItemDecorationsEvent;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.registries.RegistryObject;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import jp.amemaru.lostconnection.client.render.TrainingDummyRenderer;
import jp.amemaru.lostconnection.core.registry.ModEntities;
import jp.amemaru.lostconnection.core.registry.ModItems;
import jp.amemaru.lostconnection.core.registry.ModParticles;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * クライアントの登録（Modのイベントバス）：キー・HUD・エンティティの見た目・盾の構え・プレイヤーのモーション・演出用パーティクル。
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientModEvents {
    private ClientModEvents() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            PlayerAnimations.init();
            ClientStory.init();
            // 12月30日：盾を構えられるか（その盾を使えるか）を、自分の画面の自分についてはサーバーと同じに決める（ほかの人は決めない）
            jp.amemaru.lostconnection.combat.ShieldRules.setClientUsable((player, stack) ->
                    player != net.minecraft.client.Minecraft.getInstance().player || GearTooltips.usableHere(stack));
            // このModの盾を構えたときの見た目（バニラの盾と同じ「blocking」の切りかえ）
            for (RegistryObject<Item> shield : ModItems.MANIFEST.category(ItemManifest.Category.SHIELD)) {
                ItemProperties.register(shield.get(), ResourceLocation.withDefaultNamespace("blocking"),
                        (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
            }
            // 装備のレアリティ（モデルの作り手が、レアリティごとに見た目を変えたいときに使う：0〜1の6段）
            for (ItemManifest.Category category : new ItemManifest.Category[]{ItemManifest.Category.WEAPON,
                    ItemManifest.Category.SHIELD, ItemManifest.Category.OFFHAND, ItemManifest.Category.ARMOR}) {
                for (RegistryObject<Item> item : ModItems.MANIFEST.category(category)) {
                    ItemProperties.register(item.get(), AmemaruMod.id("rarity"), (stack, level, entity, seed) -> {
                        Rarity rarity = GearItems.rarity(stack);
                        return rarity == null ? 0.0F : rarity.ordinal() / 5.0F;
                    });
                }
            }
            // 12月7日（その19の3の5）：ポッカの五十年竿の、投げている間の見た目（バニラの釣り竿と同じ「cast」の切りかえ）。
            // 12月14日：ポッカの釣り具屋の竿（釣り竿・いい釣り竿・すごい釣り竿）も
            for (String rodName : new String[]{"pokka_rod", "plain_rod", "good_rod", "great_rod"}) {
                net.minecraft.world.item.Item pokkaRod = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(AmemaruMod.id(rodName));
                if (pokkaRod != null && pokkaRod != net.minecraft.world.item.Items.AIR) {
                    ItemProperties.register(pokkaRod, ResourceLocation.withDefaultNamespace("cast"), (stack, level, entity, seed) -> {
                        if (entity == null) {
                            return 0.0F;
                        }
                        boolean main = entity.getMainHandItem() == stack;
                        boolean off = entity.getOffhandItem() == stack;
                        if (entity.getMainHandItem().getItem() instanceof net.minecraft.world.item.FishingRodItem) {
                            off = false;
                        }
                        return (main || off) && entity instanceof net.minecraft.world.entity.player.Player player && player.fishing != null
                                ? 1.0F : 0.0F;
                    });
                }
            }
            // 画面
            MenuScreens.register(ModMenus.WORKSHOP.get(), WorkshopScreen::new);
            MenuScreens.register(ModMenus.ACCESSORY.get(), AccessoryScreen::new);
            MenuScreens.register(ModMenus.STORAGE.get(), jp.amemaru.lostconnection.client.screen.StorageScreen::new);
            MenuScreens.register(ModMenus.GUILD_STASH.get(), jp.amemaru.lostconnection.client.screen.GuildStashScreen::new);
            // 体に表示するアクセサリー（Curios の描画）
            for (RegistryObject<Item> item : ModItems.MANIFEST.category(ItemManifest.Category.ACCESSORY)) {
                if (item.get() instanceof AccessoryItem accessory && accessory.visibleOnBody()) {
                    CuriosRendererRegistry.register(accessory, () -> new AccessoryCurioRenderer(accessory));
                }
            }
        });
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(KeyBindings.OPEN_STATUS);
        event.register(KeyBindings.OPEN_SKILL_TREE);
        event.register(KeyBindings.OPEN_PARTY);
        event.register(KeyBindings.RETIRE);
        event.register(KeyBindings.LOCK_ON);
        event.register(KeyBindings.UNIQUE_SKILL);
        event.register(KeyBindings.MUSUBI);
        event.register(KeyBindings.EMOTE);
        for (KeyMapping key : KeyBindings.SKILLS) {
            event.register(key);
        }
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        // ホットバーのすぐ後に描く（ハートや空気の泡より先に描き、高さの計算を渡すため）
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "status", AmemaruHud.STATUS);
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "skills", SkillHud.OVERLAY);
        // Phase 4：パーティのメンバー（左上）と、ダウン（自分が倒れた・仲間を起こしている）
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "party", PartyHud.OVERLAY);
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "down", DownHud.OVERLAY);
        // 11月24日：ロックした敵の名前・距離・HP（照準のすぐ下）
        event.registerAbove(VanillaGuiOverlay.CROSSHAIR.id(), "lock_on", TargetLock.OVERLAY);
        // 11月25日：ボス戦の演出（画面のふち・白い光・はじまりの名前・段階の字）。HUDとボスのHPの帯の下に描く
        event.registerAbove(VanillaGuiOverlay.VIGNETTE.id(), "boss_fx", BossFx.OVERLAY);
        // 11月25日：ロスト状態の画面の縁の白いノイズ
        event.registerAbove(VanillaGuiOverlay.VIGNETTE.id(), "lost_noise", LostClientEvents.OVERLAY);
        // Phase 3：レアドロップ・工房などの特別な演出の帯
        event.registerAboveAll("special_moment", SpecialMomentFx.OVERLAY);
        // Phase 5：暗転・章題・字幕・古代文字・知らせ・カウントダウン・はじめの手引き
        event.registerAboveAll("story", StoryHud.OVERLAY);
        // Phase 6 その4：決闘の残り時間と二人のHP
        event.registerAboveAll("duel", DuelHud.OVERLAY);
        // Phase 7 その2：釣りの糸の張り（画面の真ん中の下）と、釣り大会（上の真ん中）
        event.registerAboveAll("fishing", ClientFishing.OVERLAY);
        // 11月30日：街の襲撃（上の真ん中）
        event.registerAboveAll("raid", ClientRaid.OVERLAY);
        // 11月30日（11階）：熱の帯（HUDのすぐ上の右。HUDの高さを使うので、HUDのあとに描く）と、線路のようす（右の列。12月12日から手引きの下）
        event.registerAbove(jp.amemaru.lostconnection.AmemaruMod.id("status"), "mine_heat", ClientMine.HEAT);
        event.registerAboveAll("mine_tracks", ClientMine.TRACKS);
        // 12月1日（12階）：双つの炉の拍（画面の真ん中の下）
        event.registerAboveAll("forge_beat", ClientForge.HUD);
        // 12月1日（13階）：記録の再構成（記録ごとの欠片の数）
        event.registerAboveAll("archive_records", ClientArchive.HUD);
        // 12月1日（14階）：4つの封印（封印盤ごとの構えの残り）
        event.registerAboveAll("lab_seals", ClientLab.HUD);
        event.registerAboveAll("nexus_knots", ClientNexus.HUD);
        event.registerAboveAll("sky_lamps", ClientSky.HUD);
        // 12月6日（17階）：記憶の花（つぼみの門ごとの咲いた数と、大つぼみの門）
        event.registerAboveAll("garden_blooms", ClientGarden.HUD);
        // 12月7日（18階）：誓いの碑の欠片と、ボスの問い
        event.registerAboveAll("sanctum_oath", ClientSanctum.HUD);
        event.registerAboveAll("core_circuits", ClientCore.HUD);
        // Phase 6 その3：受けているクエスト（右上。はじめの手引きの下。手引きの高さを使うので、そのあとに描く）
        // 12月12日（ご指示「GUIテキストの重なりが気になる」）：階の欄（線路・記録・封印・結び目・天門の灯・花・誓い・循環路）の
        // 下に並べるので、階の欄のあとに描く（RightColumn）
        event.registerAboveAll("guild_quests", GuildHud.OVERLAY);
        // 12月7日（19日目の街）：前夜祭「結びの夜」の札（左上）・記念撮影の残りの秒と白い光
        event.registerAboveAll("festival", ClientFestival.HUD);
        // 12月7日（20階）：最終決戦の札（右。段階・残りの時間・共有HP・四つの環）
        event.registerAboveAll("finale", ClientFinale.HUD);
    }

    @SubscribeEvent
    public static void onRegisterParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.GLOW.get(), sprites -> new FxParticle.Provider(sprites, FxParticle.Style.GLOW));
        event.registerSpriteSet(ModParticles.SPARK.get(), sprites -> new FxParticle.Provider(sprites, FxParticle.Style.SPARK));
        event.registerSpriteSet(ModParticles.SHARD.get(), sprites -> new FxParticle.Provider(sprites, FxParticle.Style.SHARD));
        event.registerSpriteSet(ModParticles.STAR.get(), sprites -> new FxParticle.Provider(sprites, FxParticle.Style.STAR));
        event.registerSpriteSet(ModParticles.RUNE.get(), sprites -> new FxParticle.Provider(sprites, FxParticle.Style.RUNE));
        event.registerSpriteSet(ModParticles.SNOW.get(), sprites -> new FxParticle.Provider(sprites, FxParticle.Style.SNOW));
        event.registerSpriteSet(ModParticles.FEATHER.get(), sprites -> new FxParticle.Provider(sprites, FxParticle.Style.FEATHER));
        event.registerSpriteSet(ModParticles.PETAL.get(), sprites -> new FxParticle.Provider(sprites, FxParticle.Style.PETAL));
        event.registerSpriteSet(ModParticles.SMOKE.get(), sprites -> new FxParticle.Provider(sprites, FxParticle.Style.SMOKE));
        event.registerSpriteSet(ModParticles.BUBBLE.get(), sprites -> new FxParticle.Provider(sprites, FxParticle.Style.BUBBLE));
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.TRAINING_DUMMY.get(), TrainingDummyRenderer::new);
        event.registerEntityRenderer(ModEntities.LAMP_BOLT.get(), LampBoltRenderer::new);
        // Phase 3：1階の敵・結晶蜂の針・ドロップ
        event.registerEntityRenderer(ModEntities.TSUNOMOFU.get(), context -> new AmemaruMobRenderer<>(context, "tsunomofu", 0.5F));
        event.registerEntityRenderer(ModEntities.ISHIKURE_SOLDIER.get(),
                context -> new AmemaruMobRenderer<>(context, "ishikure_soldier", 0.6F));
        event.registerEntityRenderer(ModEntities.CRYSTAL_BEE.get(), context -> new AmemaruMobRenderer<>(context, "crystal_bee", 0.3F));
        event.registerEntityRenderer(ModEntities.KAKEKIBA_WOLF.get(), context -> new AmemaruMobRenderer<>(context, "kakekiba_wolf", 0.5F));
        event.registerEntityRenderer(ModEntities.CRYSTAL_NEEDLE.get(), CrystalNeedleRenderer::new);
        event.registerEntityRenderer(ModEntities.LOOT_ITEM.get(), LootItemRenderer::new);
        // Phase 5：NPC・1階のボス・塔の仕掛け
        event.registerEntityRenderer(ModEntities.NPC.get(), jp.amemaru.lostconnection.client.render.NpcRenderer::new);
        event.registerEntityRenderer(ModEntities.VELDHORN.get(), context -> new AmemaruMobRenderer<>(context, "veldhorn", 1.6F));
        // Phase 8 その1：2階の敵
        event.registerEntityRenderer(ModEntities.MAYOI_BI.get(), context -> new AmemaruMobRenderer<>(context, "mayoi_bi", 0.2F));
        event.registerEntityRenderer(ModEntities.JUHIHEI.get(), context -> new AmemaruMobRenderer<>(context, "juhihei", 0.7F));
        event.registerEntityRenderer(ModEntities.POKODAKE.get(), context -> new AmemaruMobRenderer<>(context, "pokodake", 0.5F));
        event.registerEntityRenderer(ModEntities.HAKAGE_KITSUNE.get(), context -> new AmemaruMobRenderer<>(context, "hakage_kitsune", 0.4F));
        event.registerEntityRenderer(ModEntities.OLD_WARD.get(), context -> new AmemaruMobRenderer<>(context, "old_ward", 1.8F));
        event.registerEntityRenderer(ModEntities.OLD_WARD_KNOT.get(), context -> new AmemaruMobRenderer<>(context, "old_ward_knot", 0.0F));
        // Phase 8 その2：3階の敵
        event.registerEntityRenderer(ModEntities.SUIMON_NEZUMI.get(), context -> new AmemaruMobRenderer<>(context, "suimon_nezumi", 0.35F));
        // 11月24日：4階の敵とボス
        event.registerEntityRenderer(ModEntities.SILENT_STATUE.get(), context -> new AmemaruMobRenderer<>(context, "silent_statue", 0.6F));
        event.registerEntityRenderer(ModEntities.PRAYER_ECHO.get(), context -> new AmemaruMobRenderer<>(context, "prayer_echo", 0.0F, true));
        event.registerEntityRenderer(ModEntities.CRYSTAL_BEETLE.get(), context -> new AmemaruMobRenderer<>(context, "crystal_beetle", 0.6F));
        event.registerEntityRenderer(ModEntities.BROKEN_BEAST.get(), context -> new AmemaruMobRenderer<>(context, "broken_beast", 0.6F));
        event.registerEntityRenderer(ModEntities.CANTARE.get(), context -> new AmemaruMobRenderer<>(context, "cantare", 0.0F));
        // 11月24日：5階の敵とボス
        event.registerEntityRenderer(ModEntities.WATCHER.get(), context -> new AmemaruMobRenderer<>(context, "watcher", 0.0F));
        event.registerEntityRenderer(ModEntities.SENTINEL.get(), context -> new AmemaruMobRenderer<>(context, "sentinel", 0.6F));
        event.registerEntityRenderer(ModEntities.REPAIR_DRONE.get(), context -> new AmemaruMobRenderer<>(context, "repair_drone", 0.0F));
        event.registerEntityRenderer(ModEntities.ANCIENT_GUARDIAN.get(), context -> new AmemaruMobRenderer<>(context, "ancient_guardian", 1.4F));
        // 11月25日：6階
        event.registerEntityRenderer(ModEntities.FROST_WOLF.get(), context -> new AmemaruMobRenderer<>(context, "frost_wolf", 0.5F));
        event.registerEntityRenderer(ModEntities.STATUE_ECHO.get(), jp.amemaru.lostconnection.client.render.StatueEchoRenderer::new);
        event.registerEntityRenderer(ModEntities.FROST_BIRD.get(), context -> new AmemaruMobRenderer<>(context, "frost_bird", 0.4F));
        event.registerEntityRenderer(ModEntities.FROST_BEAR.get(), context -> new AmemaruMobRenderer<>(context, "frost_bear", 0.9F));
        event.registerEntityRenderer(ModEntities.ORDO.get(), context -> new AmemaruMobRenderer<>(context, "ordo", 1.0F));
        // 11月25日：7階
        event.registerEntityRenderer(ModEntities.MIMIC.get(), jp.amemaru.lostconnection.client.render.MimicRenderer::new);
        event.registerEntityRenderer(ModEntities.ICE_STAG.get(), context -> new AmemaruMobRenderer<>(context, "ice_stag", 0.6F));
        event.registerEntityRenderer(ModEntities.ICICLE_BAT.get(), context -> new AmemaruMobRenderer<>(context, "icicle_bat", 0.3F));
        event.registerEntityRenderer(ModEntities.BLIZZARD_SPIRIT.get(), context -> new AmemaruMobRenderer<>(context, "blizzard_spirit", 0.4F));
        event.registerEntityRenderer(ModEntities.REFLECTA.get(), context -> new AmemaruMobRenderer<>(context, "reflecta", 1.3F));
        // 11月25日：8階（大魚と湖主は、氷の下にいる間は暗い影に見える）
        event.registerEntityRenderer(ModEntities.SILENT_FISH.get(), jp.amemaru.lostconnection.client.render.LakeShadowRenderer::fish);
        event.registerEntityRenderer(ModEntities.VOICE_EATER.get(), context -> new AmemaruMobRenderer<>(context, "voice_eater", 0.4F));
        event.registerEntityRenderer(ModEntities.FROST_CRANE.get(), context -> new AmemaruMobRenderer<>(context, "frost_crane", 0.5F));
        event.registerEntityRenderer(ModEntities.FOG_WRAITH.get(), context -> new AmemaruMobRenderer<>(context, "fog_wraith", 0.0F, true));
        event.registerEntityRenderer(ModEntities.MUNE.get(), jp.amemaru.lostconnection.client.render.LakeShadowRenderer::mune);
        // 11月28日：9階
        event.registerEntityRenderer(ModEntities.FROZEN_GUARD.get(), context -> new AmemaruMobRenderer<>(context, "frozen_guard", 0.5F, true));
        event.registerEntityRenderer(ModEntities.ICE_CAVALRY.get(), context -> new AmemaruMobRenderer<>(context, "ice_cavalry", 0.9F));
        event.registerEntityRenderer(ModEntities.SHELF_WRAITH.get(), context -> new AmemaruMobRenderer<>(context, "shelf_wraith", 0.0F, true));
        event.registerEntityRenderer(ModEntities.FROST_HOUND.get(), context -> new AmemaruMobRenderer<>(context, "frost_hound", 0.5F));
        event.registerEntityRenderer(ModEntities.FORGOTTEN_MAID.get(), context -> new AmemaruMobRenderer<>(context, "forgotten_maid", 0.4F, true));
        event.registerEntityRenderer(ModEntities.VALGRIM.get(), context -> new AmemaruMobRenderer<>(context, "valgrim", 1.1F));
        // 11月30日：10階
        event.registerEntityRenderer(ModEntities.FORGOTTEN_ATTENDANT.get(), context -> new AmemaruMobRenderer<>(context, "forgotten_attendant", 0.4F, true));
        event.registerEntityRenderer(ModEntities.ICE_BUD.get(), context -> new AmemaruMobRenderer<>(context, "ice_bud", 0.4F, true));
        event.registerEntityRenderer(ModEntities.MEMORY_EATER.get(), context -> new AmemaruMobRenderer<>(context, "memory_eater", 0.5F, true));
        event.registerEntityRenderer(ModEntities.FORGOTTEN_QUEEN.get(), context -> new AmemaruMobRenderer<>(context, "forgotten_queen", 1.2F, true));
        // 11月30日：街の襲撃（ロストの軍勢。霧の体は半透明）
        event.registerEntityRenderer(ModEntities.LOST_SOLDIER.get(), context -> new AmemaruMobRenderer<>(context, "lost_soldier", 0.5F, true));
        event.registerEntityRenderer(ModEntities.LAMP_SNUFFER.get(), context -> new AmemaruMobRenderer<>(context, "lamp_snuffer", 0.3F, true));
        event.registerEntityRenderer(ModEntities.PILLAR_GNAWER.get(), context -> new AmemaruMobRenderer<>(context, "pillar_gnawer", 0.9F, true));
        event.registerEntityRenderer(ModEntities.MIST_ARCHER.get(), context -> new AmemaruMobRenderer<>(context, "mist_archer", 0.5F, true));
        event.registerEntityRenderer(ModEntities.LOST_HERALD.get(), context -> new AmemaruMobRenderer<>(context, "lost_herald", 0.7F, true));
        // 11月30日：11階「灼熱の坑道」の敵とボス
        event.registerEntityRenderer(ModEntities.DRILL_GOLEM.get(), context -> new AmemaruMobRenderer<>(context, "drill_golem", 0.8F));
        event.registerEntityRenderer(ModEntities.LAVA_LIZARD.get(), context -> new AmemaruMobRenderer<>(context, "lava_lizard", 0.6F));
        event.registerEntityRenderer(ModEntities.FIRE_BAT.get(), context -> new AmemaruMobRenderer<>(context, "fire_bat", 0.4F, true));
        event.registerEntityRenderer(ModEntities.MINER_ECHO.get(), context -> new AmemaruMobRenderer<>(context, "miner_echo", 0.4F));
        event.registerEntityRenderer(ModEntities.BURST_ROCK.get(), context -> new AmemaruMobRenderer<>(context, "burst_rock", 0.6F, true));
        event.registerEntityRenderer(ModEntities.GRAND_BORER.get(), context -> new AmemaruMobRenderer<>(context, "grand_borer", 2.0F, true));
        // 11月30日（11階）：線路の荷車
        event.registerEntityRenderer(ModEntities.ORE_CART.get(), jp.amemaru.lostconnection.client.render.OreCartRenderer::new);
        // 12月1日：12階「溶岩の工房」の敵とボスと、冷却材の瓶
        event.registerEntityRenderer(ModEntities.AUTO_HAMMER.get(), context -> new AmemaruMobRenderer<>(context, "auto_hammer", 0.7F));
        event.registerEntityRenderer(ModEntities.MOLTEN_SLIME.get(), context -> new AmemaruMobRenderer<>(context, "molten_slime", 0.6F, true));
        event.registerEntityRenderer(ModEntities.MOLD_KNIGHT.get(), context -> new AmemaruMobRenderer<>(context, "mold_knight", 0.5F));
        event.registerEntityRenderer(ModEntities.SPARK_SPRITE.get(), context -> new AmemaruMobRenderer<>(context, "spark_sprite", 0.3F, true));
        event.registerEntityRenderer(ModEntities.FORGE_HOUND.get(), context -> new AmemaruMobRenderer<>(context, "forge_hound", 0.5F));
        event.registerEntityRenderer(ModEntities.FORGEHEART.get(), context -> new AmemaruMobRenderer<>(context, "forgeheart", 2.2F, true));
        event.registerEntityRenderer(ModEntities.COOLANT_FLASK.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        // 12月1日：13階「崩壊した研究都市」の敵とボス
        event.registerEntityRenderer(ModEntities.WARDEN.get(), context -> new AmemaruMobRenderer<>(context, "warden", 0.5F));
        event.registerEntityRenderer(ModEntities.FAILED_CHIMERA.get(), context -> new AmemaruMobRenderer<>(context, "failed_chimera", 0.6F));
        event.registerEntityRenderer(ModEntities.LOG_GHOST.get(), context -> new AmemaruMobRenderer<>(context, "log_ghost", 0.3F, true));
        event.registerEntityRenderer(ModEntities.OBSERVER_ORB.get(), context -> new AmemaruMobRenderer<>(context, "observer_orb", 0.3F, true));
        event.registerEntityRenderer(ModEntities.ARCHIVIST.get(), context -> new AmemaruMobRenderer<>(context, "archivist", 2.2F, true));
        // 12月1日：14階「封印された実験区画」の敵とボス（分かれた体は、ボスと同じ形）
        event.registerEntityRenderer(ModEntities.ISOLATOR.get(), context -> new AmemaruMobRenderer<>(context, "isolator", 0.7F));
        event.registerEntityRenderer(ModEntities.UNISON.get(), context -> new AmemaruMobRenderer<>(context, "unison", 0.4F, true));
        event.registerEntityRenderer(ModEntities.ALARM_DRONE.get(), context -> new AmemaruMobRenderer<>(context, "alarm_drone", 0.4F, true));
        event.registerEntityRenderer(ModEntities.LACUNA_MASS.get(), context -> new AmemaruMobRenderer<>(context, "lacuna_mass", 0.6F, true));
        event.registerEntityRenderer(ModEntities.CHORUS.get(), context -> new AmemaruMobRenderer<>(context, "chorus", 2.2F, true));
        event.registerEntityRenderer(ModEntities.CHORUS_PART.get(), context -> new AmemaruMobRenderer<>(context, "chorus", 1.6F, true));
        // 12月1日：15階「召喚装置の中枢」の敵とボス（孤立の檻も）
        event.registerEntityRenderer(ModEntities.SEVERING_BLADE.get(), context -> new AmemaruMobRenderer<>(context, "severing_blade", 0.4F, true));
        event.registerEntityRenderer(ModEntities.INNOCENT_SENTRY.get(), context -> new AmemaruMobRenderer<>(context, "innocent_sentry", 0.5F, true));
        event.registerEntityRenderer(ModEntities.RUNAWAY_OBSERVER.get(), context -> new AmemaruMobRenderer<>(context, "runaway_observer", 0.4F, true));
        event.registerEntityRenderer(ModEntities.EXECUTOR.get(), context -> new AmemaruMobRenderer<>(context, "executor", 2.2F, true));
        // 12月6日：16階
        event.registerEntityRenderer(ModEntities.WING_SOLDIER.get(), context -> new AmemaruMobRenderer<>(context, "wing_soldier", 0.5F, true));
        event.registerEntityRenderer(ModEntities.CLOUD_WHALE.get(), context -> new AmemaruMobRenderer<>(context, "cloud_whale", 0.6F, true));
        event.registerEntityRenderer(ModEntities.GALE_ECHO.get(), context -> new AmemaruMobRenderer<>(context, "gale_echo", 0.3F, true));
        event.registerEntityRenderer(ModEntities.WHITE_HERALD.get(), context -> new AmemaruMobRenderer<>(context, "white_herald", 0.4F, true));
        event.registerEntityRenderer(ModEntities.HEAVEN_WING.get(), context -> new AmemaruMobRenderer<>(context, "heaven_wing", 1.6F, true));
        // 12月6日：17階
        event.registerEntityRenderer(ModEntities.GARDEN_DOLL.get(), context -> new AmemaruMobRenderer<>(context, "garden_doll", 0.5F, true));
        event.registerEntityRenderer(ModEntities.MEMORY_MOTH.get(), context -> new AmemaruMobRenderer<>(context, "memory_moth", 0.4F, true));
        event.registerEntityRenderer(ModEntities.THORN_ECHO.get(), context -> new AmemaruMobRenderer<>(context, "thorn_echo", 0.6F, true));
        event.registerEntityRenderer(ModEntities.WHITE_BLOOM.get(), context -> new AmemaruMobRenderer<>(context, "white_bloom", 0.4F, true));
        event.registerEntityRenderer(ModEntities.HANAMORI.get(), context -> new AmemaruMobRenderer<>(context, "hanamori", 1.6F, true));
        // 12月7日：18階
        event.registerEntityRenderer(ModEntities.TEMPLE_KNIGHT.get(), context -> new AmemaruMobRenderer<>(context, "temple_knight", 0.6F));
        event.registerEntityRenderer(ModEntities.OATH_STATUE.get(), context -> new AmemaruMobRenderer<>(context, "oath_statue", 0.8F));
        event.registerEntityRenderer(ModEntities.SILENT_PRIEST.get(), context -> new AmemaruMobRenderer<>(context, "silent_priest", 0.5F));
        event.registerEntityRenderer(ModEntities.LIGHT_EATER.get(), context -> new AmemaruMobRenderer<>(context, "light_eater", 0.3F, true));
        event.registerEntityRenderer(ModEntities.DOUBT_SHADOW.get(), context -> new AmemaruMobRenderer<>(context, "doubt_shadow", 0.0F, true));
        event.registerEntityRenderer(ModEntities.INQUIRER.get(), context -> new AmemaruMobRenderer<>(context, "inquirer", 1.6F, true));
        // 12月7日：19階
        event.registerEntityRenderer(ModEntities.RING_WARDEN.get(), context -> new AmemaruMobRenderer<>(context, "ring_warden", 0.7F, true));
        event.registerEntityRenderer(ModEntities.SEVER_VANGUARD.get(), context -> new AmemaruMobRenderer<>(context, "sever_vanguard", 0.5F, true));
        event.registerEntityRenderer(ModEntities.WHITE_HOST.get(), context -> new AmemaruMobRenderer<>(context, "white_host", 0.5F, true));
        event.registerEntityRenderer(ModEntities.CIRCUIT_SPIRIT.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.GATE_CORE.get(), context -> new AmemaruMobRenderer<>(context, "gate_core", 0.0F, true));
        event.registerEntityRenderer(ModEntities.SEVER_KEEPER.get(), context -> new AmemaruMobRenderer<>(context, "sever_keeper", 1.2F, true));
        event.registerEntityRenderer(ModEntities.OBLIVION_KEEPER.get(), context -> new AmemaruMobRenderer<>(context, "oblivion_keeper", 1.2F, true));
        event.registerEntityRenderer(ModEntities.SILENCE_KEEPER.get(), context -> new AmemaruMobRenderer<>(context, "silence_keeper", 1.2F, true));
        event.registerEntityRenderer(ModEntities.NULL_KEEPER.get(), context -> new AmemaruMobRenderer<>(context, "null_keeper", 1.2F, true));
        // 12月7日：20階（最終決戦）
        event.registerEntityRenderer(ModEntities.WHITE_KIN.get(), context -> new AmemaruMobRenderer<>(context, "white_kin", 0.4F, true));
        event.registerEntityRenderer(ModEntities.ZERO_KIN.get(), context -> new AmemaruMobRenderer<>(context, "zero_kin", 0.0F, true));
        event.registerEntityRenderer(ModEntities.WHITE_COLOSSUS.get(), context -> new AmemaruMobRenderer<>(context, "white_colossus", 0.9F, true));
        event.registerEntityRenderer(ModEntities.SEVER_PROJECTION.get(), context -> new AmemaruMobRenderer<>(context, "sever_projection", 0.0F, true));
        // 12月7日（その19の2）：NULL と、コネリアへ来る白の軍勢（19階の白の軍勢の形を借りる）
        event.registerEntityRenderer(ModEntities.NULL_BODY.get(), context -> new AmemaruMobRenderer<>(context, "null_body", 0.0F, true));
        event.registerEntityRenderer(ModEntities.WHITE_RAIDER.get(), context -> new AmemaruMobRenderer<>(context, "white_host", 0.5F, true));
        event.registerEntityRenderer(ModEntities.WHITE_STANDARD.get(), context -> new AmemaruMobRenderer<>(context, "white_host", 0.6F, true));
        event.registerEntityRenderer(ModEntities.OBLIVION_PROJECTION.get(), context -> new AmemaruMobRenderer<>(context, "oblivion_projection", 0.0F, true));
        event.registerEntityRenderer(ModEntities.SILENCE_PROJECTION.get(), context -> new AmemaruMobRenderer<>(context, "silence_projection", 0.0F, true));
        event.registerEntityRenderer(ModEntities.ZERO_PROJECTION.get(), context -> new AmemaruMobRenderer<>(context, "zero_projection", 0.0F, true));
        event.registerEntityRenderer(ModEntities.EXECUTOR_CAGE.get(), context -> new AmemaruMobRenderer<>(context, "executor_cage", 0.8F, true));
        event.registerEntityRenderer(ModEntities.YODOMI_SLIME.get(), context -> new AmemaruMobRenderer<>(context, "yodomi_slime", 0.6F));
        event.registerEntityRenderer(ModEntities.SOUJIKIHEI.get(), context -> new AmemaruMobRenderer<>(context, "soujikihei", 0.7F));
        event.registerEntityRenderer(ModEntities.KIBA_NAMAZU.get(), context -> new AmemaruMobRenderer<>(context, "kiba_namazu", 0.6F));
        event.registerEntityRenderer(ModEntities.HYDRAM.get(), context -> new AmemaruMobRenderer<>(context, "hydram", 2.0F));
        event.registerEntityRenderer(ModEntities.GROUND_MARKER.get(), jp.amemaru.lostconnection.client.render.GroundMarkerRenderer::new);
        event.registerBlockEntityRenderer(jp.amemaru.lostconnection.core.registry.ModBlockEntities.TOWER_PILLAR.get(),
                jp.amemaru.lostconnection.client.render.TowerPillarRenderer::new);
        event.registerBlockEntityRenderer(jp.amemaru.lostconnection.core.registry.ModBlockEntities.FLOOR_SEAL.get(),
                jp.amemaru.lostconnection.client.render.FloorSealRenderer::new);
        // 11月25日：6階の凍った村人の氷像
        event.registerBlockEntityRenderer(jp.amemaru.lostconnection.core.registry.ModBlockEntities.VILLAGE_STATUE.get(),
                jp.amemaru.lostconnection.client.render.VillageStatueRenderer::new);
        // 11月28日：9階の王家の肖像画（仕掛けのブロックのうち、肖像画だけを描く）
        event.registerBlockEntityRenderer(jp.amemaru.lostconnection.core.registry.ModBlockEntities.FLOOR_THING.get(),
                jp.amemaru.lostconnection.client.render.PortraitRenderer::new);
    }

    /**
     * 11月23日に決定：両手で使う武器（籠手・二刀の短剣）を、空いているもう片方の手にも描く層を、プレイヤーの見た目
     * （ふつうの腕・細い腕）に足す。
     */
    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            net.minecraft.client.renderer.entity.player.PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new jp.amemaru.lostconnection.client.render.TwinHandLayer(renderer,
                        event.getContext().getItemInHandRenderer()));
            }
        }
    }

    /** 持ち物のアイコンの飾り（★5のアクセサリーのきらめき・強化+7と+10の星）。 */
    /** リソースパックを読み直したら、光る部分の絵があるかを確かめ直す。 */
    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> OptionalGlowLayer.clearCache());
    }

    /**
     * 11月26日：CIの確かめ（{@code -Damemaru.ci.screenshots=true}）では、音を鳴らすしくみ（OpenAL）が動きはじめた時刻をログに書く。
     * CIの機械は、鳴った音をファイルに録る（OpenAL Soft の wave）。録った音の何秒めがボス戦かを、この時刻から求める
     * （{@code tools/ci/boss_audio.py}）。
     */
    @SubscribeEvent
    public static void onSoundEngineLoad(net.minecraftforge.client.event.sound.SoundEngineLoadEvent event) {
        if (Boolean.getBoolean("amemaru.ci.screenshots")) {
            AmemaruMod.LOGGER.info("[amemaru-ci] audio clock start={}", System.currentTimeMillis());
        }
    }

    @SubscribeEvent
    public static void onRegisterDecorations(RegisterItemDecorationsEvent event) {
        for (RegistryObject<Item> item : ModItems.MANIFEST.category(ItemManifest.Category.ACCESSORY)) {
            event.register(item.get(), GearDecorators.ACCESSORY);
        }
        for (ItemManifest.Category category : new ItemManifest.Category[]{ItemManifest.Category.WEAPON,
                ItemManifest.Category.SHIELD, ItemManifest.Category.OFFHAND, ItemManifest.Category.ARMOR}) {
            for (RegistryObject<Item> item : ModItems.MANIFEST.category(category)) {
                event.register(item.get(), GearDecorators.GEAR);
            }
        }
    }
}
