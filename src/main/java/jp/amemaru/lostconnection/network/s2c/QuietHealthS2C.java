package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 12月6日：最大HPが変わっただけ（武器の持ち替えなど。独自のHPは減っていない）でバニラの体力が下がるとき、本人の画面の体力を、
 * バニラの体力の知らせ（{@code ClientboundSetHealthPacket}）より先に合わせる。バニラの知らせが届いたときには、もう同じ体力なので、
 * 画面は「ダメージを受けた」揺れにならない（{@code LocalPlayer#hurtTo} は、下がったときだけ揺らす）。
 * サーバーは同じ tick の中で、バニラの知らせより先にこれを送る（{@code VitalsService#pushVanillaHealth}）。
 */
public record QuietHealthS2C(float health) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeFloat(health);
    }

    public static QuietHealthS2C decode(FriendlyByteBuf buf) {
        return new QuietHealthS2C(buf.readFloat());
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleQuietHealth(this));
    }
}
