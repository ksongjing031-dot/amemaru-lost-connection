package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientMine;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 11階「灼熱の坑道」の熱（11月30日。{@code tower.mine.HeatService}）：今の熱・最大・段（しきいをいくつこえたか）・足が遅くなる割合。
 * 熱の帯（画面の下・右）に使う。
 */
public record HeatS2C(float heat, float max, int tier, float slow) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeFloat(heat);
        buf.writeFloat(max);
        buf.writeVarInt(tier);
        buf.writeFloat(slow);
    }

    public static HeatS2C decode(FriendlyByteBuf buf) {
        return new HeatS2C(buf.readFloat(), buf.readFloat(), buf.readVarInt(), buf.readFloat());
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientMine.handleHeat(heat, max, tier, slow));
    }
}
