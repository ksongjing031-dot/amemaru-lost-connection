package jp.amemaru.lostconnection.network.c2s;

import jp.amemaru.lostconnection.economy.MarketService;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.player.StatType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 12月5日：取引所の「さがす」「ほしい物」の一覧を頼む（絞りこみつき）。
 *
 * <ul>
 *   <li>stall：露店の番号（0なら全部）。category・sub：分類と細かい分け（{@link MarketService#TREE}）。currency：通貨</li>
 *   <li>minPrice・maxPrice：1個あたりの値段（0なら絞らない）。rarityMask：レアリティのビット。job：職業のID（空なら絞らない）</li>
 *   <li>stat：ステータス（−1なら絞らない）と下限。wishOnly：ほしい物だけ。sort・page・rows：並び・ページ・1ページの行の数</li>
 *   <li>text・ids：名前の検索（クライアントが自分の言葉の名前で探した品のID。サーバーは名前の言葉を持たないため）</li>
 * </ul>
 */
public record MarketQueryC2S(int stall, int category, int sub, int currency, long minPrice, long maxPrice, int rarityMask, String job,
                             int stat, double statMin, boolean wishOnly, int sort, int page, int rows, String text,
                             List<ResourceLocation> ids) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(stall);
        buf.writeVarInt(category);
        buf.writeVarInt(sub);
        buf.writeVarInt(currency);
        buf.writeVarLong(minPrice);
        buf.writeVarLong(maxPrice);
        buf.writeVarInt(rarityMask);
        buf.writeUtf(job, 64);
        buf.writeVarInt(stat);
        buf.writeDouble(statMin);
        buf.writeBoolean(wishOnly);
        buf.writeVarInt(sort);
        buf.writeVarInt(page);
        buf.writeVarInt(rows);
        buf.writeUtf(text, 256);
        int n = Math.min(ids.size(), MarketService.MAX_SEARCH_IDS);
        buf.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            buf.writeResourceLocation(ids.get(i));
        }
    }

    public static MarketQueryC2S decode(FriendlyByteBuf buf) {
        int stall = buf.readVarInt();
        int category = buf.readVarInt();
        int sub = buf.readVarInt();
        int currency = buf.readVarInt();
        long minPrice = buf.readVarLong();
        long maxPrice = buf.readVarLong();
        int rarityMask = buf.readVarInt();
        String job = buf.readUtf(64);
        int stat = buf.readVarInt();
        double statMin = buf.readDouble();
        boolean wishOnly = buf.readBoolean();
        int sort = buf.readVarInt();
        int page = buf.readVarInt();
        int rows = buf.readVarInt();
        String text = buf.readUtf(256);
        int n = Math.min(buf.readVarInt(), MarketService.MAX_SEARCH_IDS);
        List<ResourceLocation> ids = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ids.add(buf.readResourceLocation());
        }
        return new MarketQueryC2S(stall, category, sub, currency, minPrice, maxPrice, rarityMask, job, stat, statMin, wishOnly, sort, page,
                rows, text, ids);
    }

    /** 送られてきた数を、サーバーの絞りこみにする（おかしな数は、絞らない側へ寄せる）。 */
    public MarketService.Filter filter() {
        MarketService.Category[] categories = MarketService.Category.values();
        MarketService.Currency[] currencies = MarketService.Currency.values();
        StatType[] stats = StatType.values();
        ResourceLocation jobId = job.isBlank() ? null : ResourceLocation.tryParse(job);
        return new MarketService.Filter(categories[Math.floorMod(category, categories.length)], Math.max(-1, Math.min(sub, 63)),
                currencies[Math.floorMod(currency, currencies.length)], Math.max(0L, minPrice), Math.max(0L, maxPrice), rarityMask & 0x3F,
                jobId, stat >= 0 && stat < stats.length ? stats[stat] : null, Double.isFinite(statMin) ? statMin : 0.0, wishOnly);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player == null) {
            return;
        }
        MarketService.Access access = MarketService.Access.of(player);
        if (!access.exchange() && (stall <= 0 || access.stall() != stall)) {
            return;
        }
        MarketService.Sort[] sorts = MarketService.Sort.values();
        Set<ResourceLocation> filter = text.isBlank() ? null : new HashSet<>(ids);
        ModNetwork.sendTo(player, MarketService.page(player.server, player.getUUID(), filter(), sorts[Math.floorMod(sort, sorts.length)],
                page, filter, Math.max(0, stall), Math.max(1, Math.min(rows, 32))));
    }
}
