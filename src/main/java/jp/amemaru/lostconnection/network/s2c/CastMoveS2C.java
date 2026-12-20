package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientCastMove;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 詠唱・溜め・硬直の足どめ（12月20日。{@code job.CastMoveService}）：足の速さの割合・止まるか・次に変わるまでの tick。
 * 割合1で止まらないときは、足どめなし（外す）。
 */
public record CastMoveS2C(float speed, boolean stop, int ticks) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeFloat(speed);
        buf.writeBoolean(stop);
        buf.writeVarInt(ticks);
    }

    public static CastMoveS2C decode(FriendlyByteBuf buf) {
        return new CastMoveS2C(buf.readFloat(), buf.readBoolean(), buf.readVarInt());
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientCastMove.handle(speed, stop, ticks));
    }
}
