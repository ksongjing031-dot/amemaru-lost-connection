package jp.amemaru.lostconnection.network;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.network.c2s.AccessoryActionC2S;
import jp.amemaru.lostconnection.network.c2s.AllocateStatC2S;
import jp.amemaru.lostconnection.network.c2s.WorkshopActionC2S;
import jp.amemaru.lostconnection.network.s2c.AccessoryVisibilityS2C;
import jp.amemaru.lostconnection.network.s2c.SpecialMomentS2C;
import jp.amemaru.lostconnection.network.s2c.SyncAdventureS2C;
import jp.amemaru.lostconnection.network.s2c.SyncContentS2C;
import jp.amemaru.lostconnection.network.c2s.JobActionC2S;
import jp.amemaru.lostconnection.network.c2s.LearnSkillC2S;
import jp.amemaru.lostconnection.network.c2s.SetLoadoutC2S;
import jp.amemaru.lostconnection.network.c2s.UseSkillC2S;
import jp.amemaru.lostconnection.network.s2c.CombatTextS2C;
import jp.amemaru.lostconnection.network.s2c.OpenJobScreenS2C;
import jp.amemaru.lostconnection.network.s2c.SkillFxS2C;
import jp.amemaru.lostconnection.network.s2c.SkillResultS2C;
import jp.amemaru.lostconnection.network.s2c.StatusFxS2C;
import jp.amemaru.lostconnection.network.s2c.SyncDefinitionsS2C;
import jp.amemaru.lostconnection.network.s2c.SyncPlayerDataS2C;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * 通信のチャンネル {@code amemaru:main}（Phase 0-B 5章）。
 *
 * <p>プロトコル番号が違うクライアントは接続できない（Modの版ずれを防ぐ）。パケットの形を変えたら
 * {@link #PROTOCOL_VERSION} を上げる。クライアントが送るのは「何をしたいか」だけで、数値の計算はサーバーで行う。</p>
 */
public final class ModNetwork {
    // 12月7日（その19の3の7）：世界の様子（イベント期間）と会話（テストモードの「公開前」）の形を変えたので 9
    // 12月15日：街の場所と城壁の外（CityInfoS2C）を足したので 10
    // 12月20日：足どめ（CastMoveS2C）・工房の店主の見積もり（KeeperQuoteS2C）を足し、生産の決まりと工房の画面・職業の画面
    // （転職のノット）を開く知らせの形を変えたので 11
    // 12月22日：パーティの名前（PartyStateS2C に名前・PartyRenameC2S）とギルドスタッシュ（GuildStash*）を足したので 12
    // 12月31日：装備の決まり（GearRules。12月24日の分解・12月25日の武器の耐久）の形が変わっていたので 13
    public static final String PROTOCOL_VERSION = "13";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            AmemaruMod.id("main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    private static boolean registered;

    private ModNetwork() {
    }

    /**
     * パケットを登録する。番号の順番を変えないこと（足すときは最後に足す）。
     *
     * <p>12月12日（Phase 9 その1）：サーバーからクライアントへのパケットは、書き出しを
     * {@link jp.amemaru.lostconnection.core.perf.NetStats#counted} で包み、種類ごとの件数と大きさを数える
     * （{@code /amemaru admin perf top}）。足すときも同じように包む。</p>
     */
    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;
        int id = 0;

        // サーバー → クライアント
        CHANNEL.messageBuilder(SyncPlayerDataS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(SyncPlayerDataS2C::encode))
                .decoder(SyncPlayerDataS2C::decode)
                .consumerMainThread(SyncPlayerDataS2C::handle)
                .add();

        // クライアント → サーバー
        CHANNEL.messageBuilder(AllocateStatC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(AllocateStatC2S::encode)
                .decoder(AllocateStatC2S::decode)
                .consumerMainThread(AllocateStatC2S::handle)
                .add();

        // ---- Phase 2：職業とスキル
        CHANNEL.messageBuilder(SyncDefinitionsS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(SyncDefinitionsS2C::encode))
                .decoder(SyncDefinitionsS2C::decode)
                .consumerMainThread(SyncDefinitionsS2C::handle)
                .add();
        CHANNEL.messageBuilder(SkillFxS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(SkillFxS2C::encode))
                .decoder(SkillFxS2C::decode)
                .consumerMainThread(SkillFxS2C::handle)
                .add();
        CHANNEL.messageBuilder(CombatTextS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(CombatTextS2C::encode))
                .decoder(CombatTextS2C::decode)
                .consumerMainThread(CombatTextS2C::handle)
                .add();
        CHANNEL.messageBuilder(SkillResultS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(SkillResultS2C::encode))
                .decoder(SkillResultS2C::decode)
                .consumerMainThread(SkillResultS2C::handle)
                .add();
        CHANNEL.messageBuilder(OpenJobScreenS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(OpenJobScreenS2C::encode))
                .decoder(OpenJobScreenS2C::decode)
                .consumerMainThread(OpenJobScreenS2C::handle)
                .add();
        CHANNEL.messageBuilder(UseSkillC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(UseSkillC2S::encode)
                .decoder(UseSkillC2S::decode)
                .consumerMainThread(UseSkillC2S::handle)
                .add();
        CHANNEL.messageBuilder(LearnSkillC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(LearnSkillC2S::encode)
                .decoder(LearnSkillC2S::decode)
                .consumerMainThread(LearnSkillC2S::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.TakeTreeNodeC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.TakeTreeNodeC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.TakeTreeNodeC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.TakeTreeNodeC2S::handle)
                .add();
        CHANNEL.messageBuilder(SetLoadoutC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SetLoadoutC2S::encode)
                .decoder(SetLoadoutC2S::decode)
                .consumerMainThread(SetLoadoutC2S::handle)
                .add();
        CHANNEL.messageBuilder(JobActionC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(JobActionC2S::encode)
                .decoder(JobActionC2S::decode)
                .consumerMainThread(JobActionC2S::handle)
                .add();
        // Phase 2（スキルの拡張）：状態の見た目
        CHANNEL.messageBuilder(StatusFxS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(StatusFxS2C::encode))
                .decoder(StatusFxS2C::decode)
                .consumerMainThread(StatusFxS2C::handle)
                .add();

        // ---- Phase 3：敵・ドロップ・装備・工房・アクセサリー
        CHANNEL.messageBuilder(SyncAdventureS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(SyncAdventureS2C::encode))
                .decoder(SyncAdventureS2C::decode)
                .consumerMainThread(SyncAdventureS2C::handle)
                .add();
        CHANNEL.messageBuilder(SyncContentS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(SyncContentS2C::encode))
                .decoder(SyncContentS2C::decode)
                .consumerMainThread(SyncContentS2C::handle)
                .add();
        CHANNEL.messageBuilder(AccessoryVisibilityS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(AccessoryVisibilityS2C::encode))
                .decoder(AccessoryVisibilityS2C::decode)
                .consumerMainThread(AccessoryVisibilityS2C::handle)
                .add();
        CHANNEL.messageBuilder(SpecialMomentS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(SpecialMomentS2C::encode))
                .decoder(SpecialMomentS2C::decode)
                .consumerMainThread(SpecialMomentS2C::handle)
                .add();
        CHANNEL.messageBuilder(WorkshopActionC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(WorkshopActionC2S::encode)
                .decoder(WorkshopActionC2S::decode)
                .consumerMainThread(WorkshopActionC2S::handle)
                .add();
        CHANNEL.messageBuilder(AccessoryActionC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(AccessoryActionC2S::encode)
                .decoder(AccessoryActionC2S::decode)
                .consumerMainThread(AccessoryActionC2S::handle)
                .add();
        // Phase 4：ダウン・パーティ・所持金
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.DownStateS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.DownStateS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.DownStateS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.DownStateS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.PartyStateS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.PartyStateS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.PartyStateS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.PartyStateS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.SyncWalletS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.SyncWalletS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.SyncWalletS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.SyncWalletS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.PartyActionC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.PartyActionC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.PartyActionC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.PartyActionC2S::handle)
                .add();
        // ---- Phase 5：進行・物語・NPC・塔
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.WorldStateS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.WorldStateS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.WorldStateS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.WorldStateS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.AnnouncementS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.AnnouncementS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.AnnouncementS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.AnnouncementS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.DialogueS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.DialogueS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.DialogueS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.DialogueS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.SceneS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.SceneS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.SceneS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.SceneS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.ReplayListS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.ReplayListS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.ReplayListS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.ReplayListS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.SyncStoryS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.SyncStoryS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.SyncStoryS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.SyncStoryS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.StoryTextS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.StoryTextS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.StoryTextS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.StoryTextS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.FloorSelectS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.FloorSelectS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.FloorSelectS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.FloorSelectS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.SyncNpcsS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.SyncNpcsS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.SyncNpcsS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.SyncNpcsS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.DialogueChoiceC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.DialogueChoiceC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.DialogueChoiceC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.DialogueChoiceC2S::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.SceneStateC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.SceneStateC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.SceneStateC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.SceneStateC2S::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.FloorSelectC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.FloorSelectC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.FloorSelectC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.FloorSelectC2S::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.ReplayMemoryC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.ReplayMemoryC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.ReplayMemoryC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.ReplayMemoryC2S::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.RetireC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.RetireC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.RetireC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.RetireC2S::handle)
                .add();
        // Phase 6：経済（ノットの受け渡し）
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.TransferKnotsC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.TransferKnotsC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.TransferKnotsC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.TransferKnotsC2S::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.StorageContentsS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.StorageContentsS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.StorageContentsS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.StorageContentsS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.OpenShopS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.OpenShopS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.OpenShopS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.OpenShopS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.ShopActionC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.ShopActionC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.ShopActionC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.ShopActionC2S::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.ShopResultS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.ShopResultS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.ShopResultS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.ShopResultS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.OpenMarketS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.OpenMarketS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.OpenMarketS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.OpenMarketS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.MarketPageS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.MarketPageS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.MarketPageS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.MarketPageS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.MarketPriceS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.MarketPriceS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.MarketPriceS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.MarketPriceS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.MarketMineS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.MarketMineS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.MarketMineS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.MarketMineS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.MarketStallsS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.MarketStallsS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.MarketStallsS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.MarketStallsS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.MarketResultS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.MarketResultS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.MarketResultS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.MarketResultS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.MarketActionC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.MarketActionC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.MarketActionC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.MarketActionC2S::handle)
                .add();
        // Phase 6 その2：弓の通常の射撃
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.BasicShotC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.BasicShotC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.BasicShotC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.BasicShotC2S::handle)
                .add();
        // Phase 6 その3：ギルド（称号・古代記録・親密度・クエスト・縁帳・パーティ募集・冒険日誌・露店の寄付）
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.GuildS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.GuildS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.GuildS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.GuildS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.GuildActionC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.GuildActionC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.GuildActionC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.GuildActionC2S::handle)
                .add();
        // Phase 6 その4：厳選と、交流（依頼台・決闘）
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.AccessoryOperationC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.AccessoryOperationC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.AccessoryOperationC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.AccessoryOperationC2S::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.RefineQuoteS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.RefineQuoteS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.RefineQuoteS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.RefineQuoteS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.SocialS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.SocialS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.SocialS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.SocialS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.SocialActionC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.SocialActionC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.SocialActionC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.SocialActionC2S::handle)
                .add();
        // Phase 7 その1：コネクション量と輝き段階・結び札
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.ConnectionS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.ConnectionS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.ConnectionS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.ConnectionS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.ConnectionActionC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.ConnectionActionC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.ConnectionActionC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.ConnectionActionC2S::handle)
                .add();
        // Phase 7 その2：釣り
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.FishingS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.FishingS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.FishingS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.FishingS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.FishingC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.FishingC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.FishingC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.FishingC2S::handle)
                .add();
        // Phase 7 その3：カジノ
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.TowerS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.TowerS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.TowerS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.TowerS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.CasinoS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.CasinoS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.CasinoS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.CasinoS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.CasinoC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.CasinoC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.CasinoC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.CasinoC2S::handle)
                .add();
        // Phase 7 その4：寄付と共同事業
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.ProjectS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.ProjectS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.ProjectS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.ProjectS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.ProjectC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.ProjectC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.ProjectC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.ProjectC2S::handle)
                .add();
        // 11月27日：ボスの技が当たった瞬間の演出
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.BossImpactS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.BossImpactS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.BossImpactS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.BossImpactS2C::handle)
                .add();
        // 11月27日：塔を進む・戻るときの魔法陣
        // 11月27日：祈願（ガチャ）
        // 11月27日：地下遊技場（パチンコとスロット）
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.ParlorS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.ParlorS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.ParlorS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.ParlorS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.ParlorC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.ParlorC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.ParlorC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.ParlorC2S::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.GachaS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.GachaS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.GachaS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.GachaS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.GachaC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.GachaC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.GachaC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.GachaC2S::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.AwakenFxS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.AwakenFxS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.AwakenFxS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.AwakenFxS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.TravelFxS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.TravelFxS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.TravelFxS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.TravelFxS2C::handle)
                .add();
        // 11月28日：ユニーク武器の固有スキルの一覧と、装備の特殊効果が働いた演出
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.SyncUniqueSkillsS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.SyncUniqueSkillsS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.SyncUniqueSkillsS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.SyncUniqueSkillsS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.GearFxS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.GearFxS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.GearFxS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.GearFxS2C::handle)
                .add();
        // 11月30日：街の襲撃のようす
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.RaidS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.RaidS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.RaidS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.RaidS2C::handle)
                .add();
        // 11月30日（11階）：熱の帯と、線路の分かれ道
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.HeatS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.HeatS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.HeatS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.HeatS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.TracksS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.TracksS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.TracksS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.TracksS2C::handle)
                .add();
        // 12月1日（12階）：双つの炉の拍
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.ForgeS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.ForgeS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.ForgeS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.ForgeS2C::handle)
                .add();
        // 12月1日（13階）：記録の再構成（記録ごとの欠片の数）
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.ArchiveS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.ArchiveS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.ArchiveS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.ArchiveS2C::handle)
                .add();
        // 12月1日（14階）：4つの封印（封印盤ごとの構えの残り）
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.LabS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.LabS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.LabS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.LabS2C::handle)
                .add();
        // 12月1日（15階）：断ち切られている人（パーティの欄から消す）と、結び門のようす
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.CutS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.CutS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.CutS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.CutS2C::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.NexusS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.NexusS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.NexusS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.NexusS2C::handle)
                .add();
        // 12月5日：取引所の絞りこみ・品物との交換
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.MarketQueryC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.MarketQueryC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.MarketQueryC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.MarketQueryC2S::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.MarketBarterC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.MarketBarterC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.MarketBarterC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.MarketBarterC2S::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.MarketValueS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.MarketValueS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.MarketValueS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.MarketValueS2C::handle)
                .add();
        // 12月6日（16階）：光の橋・風の流れ・白い空・天門のようす
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.SkyS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.SkyS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.SkyS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.SkyS2C::handle)
                .add();
        // 12月6日（夕方）：最大HPが変わっただけで体力が下がるとき、ダメージの揺れを出さずに合わせる
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.QuietHealthS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.QuietHealthS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.QuietHealthS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.QuietHealthS2C::handle)
                .add();
        // 12月6日（17階）：つぼみの門と記憶の花・白い花の野のようす
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.GardenS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.GardenS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.GardenS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.GardenS2C::handle)
                .add();
        // 12月7日（18階）：誓いの碑の欠片・逆さの回廊・静寂の区画・ボスの問いのようす
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.SanctumS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.SanctumS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.SanctumS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.SanctumS2C::handle)
                .add();
        // 12月7日（19階）：循環路・中枢の扉・ボスの四門のようす
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.CoreS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.CoreS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.CoreS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.CoreS2C::handle)
                .add();
        // 12月7日（19日目の街）：前夜祭「結びの夜」
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.FestivalS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.FestivalS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.FestivalS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.FestivalS2C::handle)
                .add();
        // 12月7日（20階）：最終決戦の段階・共有HP・四つの環
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.FinaleS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.FinaleS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.FinaleS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.FinaleS2C::handle)
                .add();
        // 12月7日（その19の2の2）：最終決戦の問いかけの答えと、「結び」キー
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.FinaleActionC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.FinaleActionC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.FinaleActionC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.FinaleActionC2S::handle)
                .add();
        // 12月7日（その19の3の7）：管理者の確かめ用の表示（debug hitbox）
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.DebugS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.DebugS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.DebugS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.DebugS2C::handle)
                .add();
        // 12月7日（その19の3の5）：声援のエモート（23章のユニーク「虹橋の旗」の声援）
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.EmoteC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.EmoteC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.EmoteC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.EmoteC2S::handle)
                .add();
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.EmoteS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.EmoteS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.EmoteS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.EmoteS2C::handle)
                .add();
        // 12月15日：街の場所と城壁の外（遠くの景色）
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.CityInfoS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.CityInfoS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.CityInfoS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.CityInfoS2C::handle)
                .add();
        // 12月20日：詠唱・溜め・硬直の足どめ（状態の代わり）
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.CastMoveS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.CastMoveS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.CastMoveS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.CastMoveS2C::handle)
                .add();
        // 12月20日：工房の店主に頼むときの手間賃の見積もり
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.KeeperQuoteS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.KeeperQuoteS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.KeeperQuoteS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.KeeperQuoteS2C::handle)
                .add();
        // 12月22日：パーティの名前
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.c2s.PartyRenameC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(jp.amemaru.lostconnection.network.c2s.PartyRenameC2S::encode)
                .decoder(jp.amemaru.lostconnection.network.c2s.PartyRenameC2S::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.c2s.PartyRenameC2S::handle)
                .add();
        // 12月22日：ギルドスタッシュの一覧（さがす・記録）
        CHANNEL.messageBuilder(jp.amemaru.lostconnection.network.s2c.GuildStashS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(jp.amemaru.lostconnection.core.perf.NetStats.counted(jp.amemaru.lostconnection.network.s2c.GuildStashS2C::encode))
                .decoder(jp.amemaru.lostconnection.network.s2c.GuildStashS2C::decode)
                .consumerMainThread(jp.amemaru.lostconnection.network.s2c.GuildStashS2C::handle)
                .add();
    }

    /** 1人のプレイヤーに送る。 */
    public static void sendTo(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    /** 本人と、その人が見えているまわりの人に送る。 */
    public static void sendToTrackingAndSelf(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), message);
    }

    /** つながっている全員に送る。 */
    public static void sendToAll(Object message) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), message);
    }

    /** サーバーに送る（クライアントから呼ぶ）。 */
    public static void sendToServer(Object message) {
        CHANNEL.sendToServer(message);
    }
}
