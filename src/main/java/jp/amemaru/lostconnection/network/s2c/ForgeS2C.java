package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientForge;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 12階「溶岩の工房」の双つの炉のようす（12月1日。{@code tower.forge.ForgeService}）：炉の名前・拍0の tick・拍の間・拍の幅（前と後ろ）・
 * そろった拍の数・鍵が鍛え上がる拍の数・ひとりか・生産職か・さっきの打ち（そろった・外れ・鍛え上がった）。{@code clear} なら消す。
 */
public record ForgeS2C(CompoundTag data) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeNbt(data);
    }

    public static ForgeS2C decode(FriendlyByteBuf buf) {
        CompoundTag data = buf.readNbt();
        return new ForgeS2C(data == null ? new CompoundTag() : data);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientForge.handle(data));
    }
}
