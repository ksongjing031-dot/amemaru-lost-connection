package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientFinale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 最終決戦のようす（12月7日。{@code tower.finale.FinaleService}。Phase 0-B 9章「共有HPの割合と段階は、1秒に数回だけ FinaleState で
 * まとめて送る。一つひとつのダメージは送らない」）：段階・残りの秒・共有HPの割合・隊の数と区切り・環ごと（開いているか・越えたか・
 * 受けもちの残り・人の数）・自分の環と役割・リンク・コアの球の位置。
 */
public record FinaleS2C(CompoundTag data) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeNbt(data);
    }

    public static FinaleS2C decode(FriendlyByteBuf buf) {
        CompoundTag data = buf.readNbt();
        return new FinaleS2C(data == null ? new CompoundTag() : data);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientFinale.handle(data));
    }
}
