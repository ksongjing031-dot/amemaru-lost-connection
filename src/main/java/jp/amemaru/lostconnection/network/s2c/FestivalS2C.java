package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientFestival;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 前夜祭「結びの夜」の知らせ（12月7日：19日目）。
 *
 * <ul>
 *   <li>{@code state}：前夜祭の最中か・おひらきのあとか（ログアウトのときのリリアの一言）・決戦の役割・四門の担当・盛り上げ・満開</li>
 *   <li>{@code photo}：記念撮影の合図（{@code seconds} 秒後に、画面の飾りを隠して写真を撮る）</li>
 *   <li>{@code fireworks}：大結晶の上に花火（{@code x}・{@code y}・{@code z}・{@code n}）</li>
 * </ul>
 */
public record FestivalS2C(String kind, CompoundTag data) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(kind, 32);
        buf.writeNbt(data);
    }

    public static FestivalS2C decode(FriendlyByteBuf buf) {
        String kind = buf.readUtf(32);
        CompoundTag data = buf.readNbt();
        return new FestivalS2C(kind, data == null ? new CompoundTag() : data);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientFestival.handle(kind, data));
    }
}
