package jp.amemaru.lostconnection.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 12月15日：街の場所（中央広場の真ん中。大結晶の場所の道の高さ）と、城壁の外を建てたか（形の版。0 なら建てていない）。
 * クライアントは、読み込まれていない区画の所に、城壁の外の遠くの景色を描く（{@code client.DistantView}）。
 * ログインしたときと、街・城壁の外を建てたとき（全員）に送る。
 */
public record CityInfoS2C(boolean built, int x, int y, int z, int outskirts) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(built);
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
        buf.writeVarInt(outskirts);
    }

    public static CityInfoS2C decode(FriendlyByteBuf buf) {
        return new CityInfoS2C(buf.readBoolean(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readVarInt());
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> jp.amemaru.lostconnection.client.DistantView.onCityInfo(this));
    }
}
