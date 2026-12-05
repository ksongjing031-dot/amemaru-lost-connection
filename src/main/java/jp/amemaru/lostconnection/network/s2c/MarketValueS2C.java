package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 12月5日：品物との交換で出品する画面の、求める品の相場（1つずつ。求められない品は0）・合計（求められない品があれば −1）・
 * 出せる合計の幅（出す品の相場×数の下限〜上限の%）・求められない理由（言語の鍵。なければ空）。slot と count は、どの品の何個についての
 * 答えか（画面が今の選びと合うかを見る）。
 */
public record MarketValueS2C(int slot, int count, long[] refs, long value, long min, long max, String problem) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(slot);
        buf.writeVarInt(count);
        buf.writeVarInt(refs.length);
        for (long ref : refs) {
            buf.writeVarLong(ref);
        }
        buf.writeLong(value);
        buf.writeVarLong(min);
        buf.writeVarLong(max);
        buf.writeUtf(problem, 128);
    }

    public static MarketValueS2C decode(FriendlyByteBuf buf) {
        int slot = buf.readVarInt();
        int count = buf.readVarInt();
        int n = Math.min(buf.readVarInt(), 8);
        long[] refs = new long[n];
        for (int i = 0; i < n; i++) {
            refs[i] = buf.readVarLong();
        }
        return new MarketValueS2C(slot, count, refs, buf.readLong(), buf.readVarLong(), buf.readVarLong(), buf.readUtf(128));
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleMarketValue(this));
    }
}
