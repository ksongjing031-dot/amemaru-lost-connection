package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientKeeper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 工房の店主に頼むときの手間賃の見積もり（12月20日）。手間賃は相場の基準価格（サーバーだけが持つ）から決まるので、
 * サーバーが計算して送る。
 *
 * <ul>
 *   <li>{@code cap}：店主が作れるレシピの熟練度の上限（今の章の上限）</li>
 *   <li>{@code craft}：レシピの ID ごとの、作る手間賃（画面を開いたときだけ入る）</li>
 *   <li>{@code enhance}・{@code repair}：台に置いた武器・防具の、強化・修理の手間賃（できないときは入らない）</li>
 * </ul>
 */
public record KeeperQuoteS2C(CompoundTag data) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeNbt(data);
    }

    public static KeeperQuoteS2C decode(FriendlyByteBuf buf) {
        CompoundTag data = buf.readNbt();
        return new KeeperQuoteS2C(data == null ? new CompoundTag() : data);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientKeeper.accept(data));
    }
}
