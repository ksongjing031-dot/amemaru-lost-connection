package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientLab;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 14階「封印された実験区画」の4つの封印のようす（12月1日。{@code tower.lab.BulkheadService}）：階・封印盤ごとの名前と構えの残り・
 * 解けたか・警報のあとの残り・構えの秒。
 */
public record LabS2C(CompoundTag data) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeNbt(data);
    }

    public static LabS2C decode(FriendlyByteBuf buf) {
        CompoundTag data = buf.readNbt();
        return new LabS2C(data == null ? new CompoundTag() : data);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientLab.handle(data));
    }
}
