package jp.amemaru.lostconnection.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 12月7日（その19の3の5）：声援のエモート（その人の動きと、まわりの光）。{@code banner}：虹橋の旗を着けている（七色の光と、声援の効き目
 * があった）。
 */
public record EmoteS2C(int playerId, boolean banner) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(playerId);
        buf.writeBoolean(banner);
    }

    public static EmoteS2C decode(FriendlyByteBuf buf) {
        return new EmoteS2C(buf.readVarInt(), buf.readBoolean());
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> jp.amemaru.lostconnection.client.ClientEmote.handle(this));
    }
}
