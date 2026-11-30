package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientRaid;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 街の襲撃のようす（Phase 0-B 5章「events：襲撃・祭り・最終決戦の段階」。11月30日）：予告・残り時間・波・大結晶と柱の耐久・
 * 灯・前線の箱・頭・街の人の一言・自分の貢献・近くの用事（{@code raid/TownRaidEvent#syncAll}）。終わったら結果と役割ごとの上位。
 */
public record RaidS2C(CompoundTag data) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeNbt(data);
    }

    public static RaidS2C decode(FriendlyByteBuf buf) {
        CompoundTag data = buf.readNbt();
        return new RaidS2C(data == null ? new CompoundTag() : data);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientRaid.handle(data));
    }
}
