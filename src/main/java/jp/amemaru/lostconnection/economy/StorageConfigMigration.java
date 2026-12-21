package jp.amemaru.lostconnection.economy;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.config.ServerConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * 個人倉庫の、ページの決まり（12月22日のご指示「個人倉庫をしまえる量を増やす」。ご回答：ページを54枠にしてページ上限を10にする）。
 *
 * <p>1ページは {@link StorageData#PAGE_SIZE}（54枠）。上限は10ページ（540枠）。2〜5ページ目の値段は設計書どおり
 * （5,000／20,000／60,000／150,000）で、6〜10ページ目は 200,000／250,000／300,000／400,000／500,000【補完】。</p>
 *
 * <p>サーバーの設定（ワールドの serverconfig/amemaru-server.toml）は、前に作ったワールドでは前の値（5ページ・4つの値段）が
 * 残っていて、そのままでは5ページから増やせない。そこで、サーバーが立ち上がったとき、前の決まりのまま（手で変えていない）なら、
 * 新しい決まりに書き換える。1つのワールドで1度だけ行う（あとで管理者が5ページに戻しても、もう書き換えない）。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class StorageConfigMigration {
    /** ページ数の上限（12月22日に決定） */
    public static final int MAX_PAGES = 10;
    /** 2ページ目から順の、ページを増やす値段（2〜5ページ目は設計書20章。6〜10ページ目は【補完】） */
    public static final List<Number> PAGE_PRICES = List.of(5_000L, 20_000L, 60_000L, 150_000L, 200_000L, 250_000L, 300_000L,
            400_000L, 500_000L);
    /** 前の決まり（Phase 0-A 20章：5ページ） */
    static final int OLD_MAX_PAGES = 5;
    static final List<Long> OLD_PAGE_PRICES = List.of(5_000L, 20_000L, 60_000L, 150_000L);
    /** この書き換えの版（{@link StorageData} に残す） */
    static final int VERSION = 1;

    private StorageConfigMigration() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        StorageData data = StorageData.get(server);
        if (data.settingsVersion() >= VERSION) {
            return;
        }
        try {
            migrate();
        } catch (RuntimeException e) {
            AmemaruMod.LOGGER.warn("[amemaru][storage] could not update storage settings: {}", e.toString());
        }
        data.setSettingsVersion(VERSION);
    }

    /** 前の決まりのままなら、新しい決まりに書き換える。書き換えたら true。 */
    static boolean migrate() {
        if (!isOld(ServerConfig.STORAGE_MAX_PAGES.get(), ServerConfig.STORAGE_PAGE_PRICES.get())) {
            return false;
        }
        ServerConfig.STORAGE_PAGE_PRICES.set(PAGE_PRICES);
        ServerConfig.STORAGE_MAX_PAGES.set(MAX_PAGES);
        ServerConfig.SPEC.save();
        AmemaruMod.LOGGER.info("[amemaru][storage] storage settings updated: maxPages {} -> {}, pagePrices {} -> {}", OLD_MAX_PAGES, MAX_PAGES,
                OLD_PAGE_PRICES, PAGE_PRICES);
        return true;
    }

    /** 前の決まり（5ページ・5,000／20,000／60,000／150,000）のままか。 */
    public static boolean isOld(int maxPages, List<? extends Number> prices) {
        if (maxPages != OLD_MAX_PAGES || prices == null || prices.size() != OLD_PAGE_PRICES.size()) {
            return false;
        }
        for (int i = 0; i < prices.size(); i++) {
            Number price = prices.get(i);
            if (price == null || price.longValue() != OLD_PAGE_PRICES.get(i)) {
                return false;
            }
        }
        return true;
    }
}
