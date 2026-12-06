package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientGarden;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 17階「記憶の庭園」のようす（12月6日。{@code tower.garden.GardenService}）：階のはじまりの位置・つぼみの門（咲いた数・要る数・
 * 開いたか・大つぼみの門か・まん中と半径）・白い花の野・その日に階じゅうで咲いた花の数。
 */
public record GardenS2C(CompoundTag data) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeNbt(data);
    }

    public static GardenS2C decode(FriendlyByteBuf buf) {
        CompoundTag data = buf.readNbt();
        return new GardenS2C(data == null ? new CompoundTag() : data);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientGarden.handle(data));
    }
}
