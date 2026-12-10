package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientSanctum;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 18階「神域の神殿」のようす（12月7日。{@code tower.sanctum.SanctumService}）：階のはじまりの位置・誓いの碑の欠片（言葉・祠のある所・
 * はまったか・はめた人・はめる所）・誓いの文が完成したか・静寂の区画・逆さの回廊・自分の重さの向き・ボスの問い。
 */
public record SanctumS2C(CompoundTag data) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeNbt(data);
    }

    public static SanctumS2C decode(FriendlyByteBuf buf) {
        CompoundTag data = buf.readNbt();
        return new SanctumS2C(data == null ? new CompoundTag() : data);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientSanctum.handle(data));
    }
}
