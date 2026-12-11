package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 12月7日（その19の3の7）：管理者の確かめ用の表示の切り替え（Phase 0-B 10章 {@code debug hitbox}）。
 * {@code kind}：{@link #HITBOX}（当たり判定の箱を出す。バニラの F3+B と同じ表示）。
 */
public record DebugS2C(int kind, boolean on) {
    public static final int HITBOX = 0;

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(kind);
        buf.writeBoolean(on);
    }

    public static DebugS2C decode(FriendlyByteBuf buf) {
        return new DebugS2C(buf.readVarInt(), buf.readBoolean());
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleDebug(this));
    }
}
