package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientMine;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 11階「灼熱の坑道」の線路のようす（11月30日。{@code tower.mine.TrackService#hud}）：線路の名前・分かれ道（切り替わっているか・
 * 残りの秒・行き先）・今のままで荷車が着く所・先頭の荷車がつぎの分かれ道に着くまでの秒・門が開いたか。空なら消す。
 */
public record TracksS2C(CompoundTag data) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeNbt(data);
    }

    public static TracksS2C decode(FriendlyByteBuf buf) {
        CompoundTag data = buf.readNbt();
        return new TracksS2C(data == null ? new CompoundTag() : data);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientMine.handleTracks(data));
    }
}
