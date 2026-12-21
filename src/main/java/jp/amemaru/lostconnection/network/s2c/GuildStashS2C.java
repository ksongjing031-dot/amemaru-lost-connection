package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * ギルドスタッシュの一覧（12月22日）：すべてのページの中身（画面の「さがす」で、ほかのページの品も見つけるため）、次のページの値段
 * （増やせなければ -1）、ページ数の上限、パーティの名前、出し入れの記録（新しい順）。出し入れは、この一覧ではなく画面の枠で行う。
 */
public record GuildStashS2C(int containerId, List<ItemStack> items, long nextPrice, int maxPages, String partyName, List<Line> log) {
    private static final int MAX_ITEMS = 4096;
    private static final int MAX_LOG = 64;

    /** 記録の1行（{@code delta} が正なら入れた、負なら出した） */
    public record Line(int day, String name, ItemStack item, int delta) {
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(containerId);
        buf.writeVarInt(Math.min(items.size(), MAX_ITEMS));
        for (int i = 0; i < Math.min(items.size(), MAX_ITEMS); i++) {
            buf.writeItem(items.get(i));
        }
        buf.writeLong(nextPrice);
        buf.writeVarInt(maxPages);
        buf.writeUtf(partyName == null ? "" : partyName, PartyStateS2C.NAME_MAX * 4);
        buf.writeVarInt(Math.min(log.size(), MAX_LOG));
        for (int i = 0; i < Math.min(log.size(), MAX_LOG); i++) {
            Line line = log.get(i);
            buf.writeVarInt(line.day());
            buf.writeUtf(line.name(), 32);
            buf.writeItem(line.item());
            buf.writeInt(line.delta());
        }
    }

    public static GuildStashS2C decode(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        int count = buf.readVarInt();
        if (count < 0 || count > MAX_ITEMS) {
            throw new IllegalArgumentException("too many stash items: " + count);
        }
        List<ItemStack> items = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            items.add(buf.readItem());
        }
        long nextPrice = buf.readLong();
        int maxPages = buf.readVarInt();
        String partyName = buf.readUtf(PartyStateS2C.NAME_MAX * 4);
        int lines = buf.readVarInt();
        if (lines < 0 || lines > MAX_LOG) {
            throw new IllegalArgumentException("too many stash log lines: " + lines);
        }
        List<Line> log = new ArrayList<>(lines);
        for (int i = 0; i < lines; i++) {
            log.add(new Line(buf.readVarInt(), buf.readUtf(32), buf.readItem(), buf.readInt()));
        }
        return new GuildStashS2C(id, items, nextPrice, maxPages, partyName, log);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleGuildStash(this));
    }
}
