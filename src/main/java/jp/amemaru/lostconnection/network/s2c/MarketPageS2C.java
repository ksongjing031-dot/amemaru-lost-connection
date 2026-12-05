package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientPacketHandler;
import jp.amemaru.lostconnection.economy.MarketData;
import jp.amemaru.lostconnection.economy.MarketService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 取引所の一覧の1ページ（Phase 6。Phase 0-B の ListPage）。stall は露店の画面（0なら取引所）。
 * 12月5日：counts は分類の木（{@link MarketService#TREE}）の件数、wishes は見る人のほしい物（品のID）。
 */
public record MarketPageS2C(int stall, int page, int pages, int total, List<Row> rows, int[] counts, List<String> wishes) {
    public MarketPageS2C(int stall, int page, int pages, int total, List<Row> rows) {
        this(stall, page, pages, total, rows, new int[MarketService.TREE.size()], List.of());
    }

    /**
     * 1件の出品。sellerStall は売り手が借りている露店（0なら借りていない）。reference は今の相場、recent は最近の取引の値段。
     * 12月5日：barter は品物との交換の出品の求める品（空ならノットの出品）、barterValue はその相場の合計
     */
    public record Row(long id, ItemStack item, long unitPrice, String seller, int sellerStall, boolean mine, long reference, long[] recent,
                      int expiresDay, List<MarketData.Need> barter, long barterValue) {
        public Row(long id, ItemStack item, long unitPrice, String seller, int sellerStall, boolean mine, long reference, long[] recent,
                   int expiresDay) {
            this(id, item, unitPrice, seller, sellerStall, mine, reference, recent, expiresDay, List.of(), 0L);
        }

        public boolean isBarter() {
            return !barter.isEmpty();
        }

        public long total() {
            return unitPrice > Long.MAX_VALUE / Math.max(1, item.getCount()) ? Long.MAX_VALUE : unitPrice * item.getCount();
        }

        public void write(FriendlyByteBuf buf) {
            buf.writeVarLong(id);
            buf.writeItem(item);
            buf.writeVarLong(unitPrice);
            buf.writeUtf(seller, 64);
            buf.writeVarInt(sellerStall);
            buf.writeBoolean(mine);
            buf.writeVarLong(reference);
            buf.writeVarInt(recent.length);
            for (long price : recent) {
                buf.writeVarLong(price);
            }
            buf.writeVarInt(expiresDay);
            buf.writeVarInt(barter.size());
            for (MarketData.Need need : barter) {
                buf.writeResourceLocation(need.item());
                buf.writeVarInt(need.count());
            }
            buf.writeVarLong(barterValue);
        }

        public static Row read(FriendlyByteBuf buf) {
            long id = buf.readVarLong();
            ItemStack item = buf.readItem();
            long unitPrice = buf.readVarLong();
            String seller = buf.readUtf(64);
            int sellerStall = buf.readVarInt();
            boolean mine = buf.readBoolean();
            long reference = buf.readVarLong();
            int n = Math.min(buf.readVarInt(), 16);
            long[] recent = new long[n];
            for (int i = 0; i < n; i++) {
                recent[i] = buf.readVarLong();
            }
            int expiresDay = buf.readVarInt();
            int k = Math.min(buf.readVarInt(), MarketService.MAX_NEEDS);
            List<MarketData.Need> barter = new ArrayList<>();
            for (int i = 0; i < k; i++) {
                barter.add(new MarketData.Need(buf.readResourceLocation(), buf.readVarInt()));
            }
            return new Row(id, item, unitPrice, seller, sellerStall, mine, reference, recent, expiresDay, barter, buf.readVarLong());
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(stall);
        buf.writeVarInt(page);
        buf.writeVarInt(pages);
        buf.writeVarInt(total);
        buf.writeVarInt(rows.size());
        for (Row row : rows) {
            row.write(buf);
        }
        buf.writeVarIntArray(counts);
        buf.writeVarInt(wishes.size());
        for (String wish : wishes) {
            buf.writeUtf(wish, 128);
        }
    }

    public static MarketPageS2C decode(FriendlyByteBuf buf) {
        int stall = buf.readVarInt();
        int page = buf.readVarInt();
        int pages = buf.readVarInt();
        int total = buf.readVarInt();
        int n = Math.min(buf.readVarInt(), 64);
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            rows.add(Row.read(buf));
        }
        int[] counts = buf.readVarIntArray(256);
        int w = Math.min(buf.readVarInt(), 128);
        List<String> wishes = new ArrayList<>();
        for (int i = 0; i < w; i++) {
            wishes.add(buf.readUtf(128));
        }
        return new MarketPageS2C(stall, page, pages, total, rows, counts, wishes);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleMarketPage(this));
    }
}
