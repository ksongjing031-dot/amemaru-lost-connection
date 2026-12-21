package jp.amemaru.lostconnection.core;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.config.ServerConfig;
import jp.amemaru.lostconnection.core.data.DataReport;
import jp.amemaru.lostconnection.core.world.GameRuleSetup;
import jp.amemaru.lostconnection.job.def.SkillRegistry;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.SyncContentS2C;
import jp.amemaru.lostconnection.network.s2c.SyncDefinitionsS2C;
import jp.amemaru.lostconnection.accessory.AccessoryDefs;
import jp.amemaru.lostconnection.accessory.AccessoryRules;
import jp.amemaru.lostconnection.enemy.EnemyDefs;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearRules;
import jp.amemaru.lostconnection.workshop.ProductionRules;
import jp.amemaru.lostconnection.player.GrowthRules;
import jp.amemaru.lostconnection.player.LevelService;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.player.PlayerSync;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * サーバー全体に関わるイベント：データパックの読み込み・起動時の準備・{@code /reload} の後の処理。
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class ServerEvents {
    private ServerEvents() {
    }

    /** データパックの読み込み処理を登録する（起動時と /reload のたび）。 */
    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(GrowthRules.loader());
        event.addListener(SkillRegistry.jobLoader());
        event.addListener(SkillRegistry.skillLoader());
        event.addListener(SkillRegistry.treeLoader());
        // 11月24日：スキルに重ねて鳴らす音
        event.addListener(jp.amemaru.lostconnection.job.def.SkillSounds.loader());
        // Phase 3：装備・アクセサリー・敵・生産
        event.addListener(GearRules.loader());
        event.addListener(EquipmentDefs.loader());
        event.addListener(AccessoryRules.loader());
        event.addListener(AccessoryDefs.loader());
        // 11月28日：ユニーク武器の固有スキル
        event.addListener(jp.amemaru.lostconnection.equipment.UniqueSkills.loader());
        event.addListener(EnemyDefs.loader());
        event.addListener(ProductionRules.loader());
        // Phase 5：塔の階・NPC・会話・ストーリーイベント・はじめの手引き・進行日の予定
        event.addListener(jp.amemaru.lostconnection.tower.FloorDefs.loader());
        event.addListener(jp.amemaru.lostconnection.npc.NpcDefs.loader());
        event.addListener(jp.amemaru.lostconnection.story.DialogueDefs.loader());
        event.addListener(jp.amemaru.lostconnection.story.StoryEventManager.loader());
        event.addListener(jp.amemaru.lostconnection.story.GuideService.loader());
        event.addListener(jp.amemaru.lostconnection.progression.DaySchedule.loader());
        // Phase 6：店・相場・消耗品・フリーマーケットの露店の区画
        event.addListener(jp.amemaru.lostconnection.economy.MarketStalls.loader());
        event.addListener(jp.amemaru.lostconnection.economy.MarketPrices.loader());
        event.addListener(jp.amemaru.lostconnection.economy.ShopDefs.loader());
        event.addListener(jp.amemaru.lostconnection.item.ConsumableDefs.loader());
        // Phase 6 その3：称号・古代記録・クエスト
        event.addListener(jp.amemaru.lostconnection.guild.TitleDefs.loader());
        event.addListener(jp.amemaru.lostconnection.guild.RecordDefs.loader());
        event.addListener(jp.amemaru.lostconnection.guild.QuestDefs.loader());
        // Phase 7 その1：コネクション量（増える行動と量・輝き段階の決まり）
        event.addListener(jp.amemaru.lostconnection.connection.ConnectionActionDefs.loader());
        event.addListener(jp.amemaru.lostconnection.connection.ConnectionRules.loader());
        // Phase 7 その2：魚の表と釣りの決まり
        event.addListener(jp.amemaru.lostconnection.fishing.FishDefs.loader());
        event.addListener(jp.amemaru.lostconnection.fishing.FishingRules.loader());
        // Phase 7 その3：カジノの倍率と上限・景品
        event.addListener(jp.amemaru.lostconnection.casino.CasinoRules.loader());
        // 11月27日：地下遊技場の機種（パチンコとスロット）
        event.addListener(jp.amemaru.lostconnection.casino.parlor.ParlorModels.loader());
        event.addListener(jp.amemaru.lostconnection.gacha.GachaRules.loader());
        // Phase 7 その4：共同事業
        event.addListener(jp.amemaru.lostconnection.town.ProjectDefs.loader());
        // 12月21日：週ごとの全員納品（Phase 0-A 15章）
        event.addListener(jp.amemaru.lostconnection.town.events.DeliveryDefs.loader());
        event.addListener(jp.amemaru.lostconnection.town.RestaurantRules.loader());
        // 11月30日：街の襲撃（events/ と、街の場所 raid_city/）
        event.addListener(jp.amemaru.lostconnection.raid.RaidDefs.loader());
        event.addListener(jp.amemaru.lostconnection.raid.RaidCity.loader());
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (ServerConfig.APPLY_GAME_RULES.get()) {
            GameRuleSetup.apply(event.getServer());
        }
        // 11月23日：新しいワールドを開いたら、街が建っている（CIの写真と、自動テストのサーバーは除く。CIは自分で建てる）
        if (ServerConfig.AUTO_BUILD_CITY.get() && !Boolean.getBoolean("amemaru.ci.screenshots")
                && !(event.getServer() instanceof net.minecraft.gametest.framework.GameTestServer)) {
            jp.amemaru.lostconnection.admin.CityCommands.autoBuild(event.getServer());
        }
        // 12月15日：城壁の外を建てている途中で止まっていたら、やり直す
        if (!(event.getServer() instanceof net.minecraft.gametest.framework.GameTestServer)) {
            jp.amemaru.lostconnection.admin.CityCommands.resumeOutskirts(event.getServer());
        }
        // 職業とスキルの一覧を作っておく（参照切れなどの問題を、起動時のログに出すため）
        SkillRegistry.get();
    }

    /**
     * データパックをプレイヤーに配るとき（ログイン時は1人、/reload の後は全員）。
     * 職業とスキルの定義を配り、/reload の後は全員のステータスを計算し直して同期し直す。問題があれば管理者に知らせる。
     */
    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        SyncDefinitionsS2C definitions = SyncDefinitionsS2C.of(SkillRegistry.get());
        SyncContentS2C content = SyncContentS2C.current();
        ServerPlayer joining = event.getPlayer();
        jp.amemaru.lostconnection.network.s2c.SyncNpcsS2C npcs = jp.amemaru.lostconnection.network.s2c.SyncNpcsS2C.current();
        jp.amemaru.lostconnection.network.s2c.MarketStallsS2C stalls =
                jp.amemaru.lostconnection.network.s2c.MarketStallsS2C.current(event.getPlayerList().getServer());
        // 11月28日：ユニーク武器の固有スキル（職業のスキルの一覧の後に送る）
        jp.amemaru.lostconnection.network.s2c.SyncUniqueSkillsS2C uniques = jp.amemaru.lostconnection.network.s2c.SyncUniqueSkillsS2C.current();
        // 12月15日：街の場所と城壁の外（遠くの景色）
        jp.amemaru.lostconnection.network.s2c.CityInfoS2C city =
                jp.amemaru.lostconnection.admin.CityCommands.cityInfo(event.getPlayerList().getServer());
        if (joining != null) {
            ModNetwork.sendTo(joining, city);
            ModNetwork.sendTo(joining, definitions);
            ModNetwork.sendTo(joining, uniques);
            ModNetwork.sendTo(joining, content);
            ModNetwork.sendTo(joining, npcs);
            ModNetwork.sendTo(joining, stalls);
            DataReport.notifyAdmins(List.of(joining));
            return;
        }
        // Phase 6 その3：称号の一覧（/reload の後）
        jp.amemaru.lostconnection.guild.GuildService.sendCatalogToAll(event.getPlayerList().getServer());
        List<ServerPlayer> players = event.getPlayerList().getPlayers();
        for (ServerPlayer player : players) {
            ModNetwork.sendTo(player, city);
            ModNetwork.sendTo(player, definitions);
            ModNetwork.sendTo(player, uniques);
            ModNetwork.sendTo(player, content);
            ModNetwork.sendTo(player, npcs);
            ModNetwork.sendTo(player, stalls);
            PlayerDataCapability.get(player).ifPresent(data -> {
                LevelService.recompute(player, data);
                // 定義の番号が変わっているかもしれないので、すべて送り直す
                PlayerSync.syncAll(player, data);
            });
        }
        DataReport.notifyAdmins(players);
    }
}
