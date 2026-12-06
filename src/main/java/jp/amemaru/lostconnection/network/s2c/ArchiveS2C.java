package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientArchive;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 13階「崩壊した研究都市」の記録の再構成のようす（12月1日。{@code tower.archive.ArchiveService}）：階・記録ごとの名前と色・拾った欠片の数・
 * 欠片の数・再構成したか・門が開いたか。
 */
public record ArchiveS2C(CompoundTag data) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeNbt(data);
    }

    public static ArchiveS2C decode(FriendlyByteBuf buf) {
        CompoundTag data = buf.readNbt();
        return new ArchiveS2C(data == null ? new CompoundTag() : data);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientArchive.handle(data));
    }
}
