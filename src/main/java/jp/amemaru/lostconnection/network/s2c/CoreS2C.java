package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientCore;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 19階「リンク・コアの守護領域」のようす（12月7日。{@code tower.core.CoreService}）：階のはじまりの位置・循環路（名前・つながったか・
 * つないだ人・結節と泉の所）・封印に要る数・中枢の扉が開いたか・自分の糸・守り霊・暗がり・ボスの四門のようす。
 */
public record CoreS2C(CompoundTag data) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeNbt(data);
    }

    public static CoreS2C decode(FriendlyByteBuf buf) {
        CompoundTag data = buf.readNbt();
        return new CoreS2C(data == null ? new CompoundTag() : data);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientCore.handle(data));
    }
}
