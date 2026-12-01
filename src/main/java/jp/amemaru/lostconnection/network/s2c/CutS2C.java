package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientNexus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * 断ち切られている人（12月1日。15階。{@code combat.CutService}）。パーティの欄から、その人を消す（本人には、仲間がひとりも見えない）。
 */
public record CutS2C(List<UUID> cut) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(cut.size());
        for (UUID id : cut) {
            buf.writeUUID(id);
        }
    }

    public static CutS2C decode(FriendlyByteBuf buf) {
        int n = Math.min(4096, buf.readVarInt());
        List<UUID> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(buf.readUUID());
        }
        return new CutS2C(list);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientNexus.handleCuts(cut));
    }
}
