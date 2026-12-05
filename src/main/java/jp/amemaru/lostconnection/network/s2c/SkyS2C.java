package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientSky;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 16階「天空の回廊」のようす（12月6日。{@code tower.sky.SkyService}）：階のはじまりの位置・光の橋（架かっているか・今日架けたか・
 * 灯の橋か）・風の流れ（箱・押す向き・吹く決まり・先駆けの風の凪）・白い空・天門。
 */
public record SkyS2C(CompoundTag data) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeNbt(data);
    }

    public static SkyS2C decode(FriendlyByteBuf buf) {
        CompoundTag data = buf.readNbt();
        return new SkyS2C(data == null ? new CompoundTag() : data);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientSky.handle(data));
    }
}
