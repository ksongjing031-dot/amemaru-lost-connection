package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientNexus;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 15階「召喚装置の中枢」の結び門のようす（12月1日。{@code tower.nexus.NexusService}）：階・門ごとの名前と結び目（ともった数・要る数）・
 * 開いたか。
 */
public record NexusS2C(CompoundTag data) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeNbt(data);
    }

    public static NexusS2C decode(FriendlyByteBuf buf) {
        CompoundTag data = buf.readNbt();
        return new NexusS2C(data == null ? new CompoundTag() : data);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientNexus.handle(data));
    }
}
