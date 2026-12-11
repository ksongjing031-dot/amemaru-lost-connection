package jp.amemaru.lostconnection.network.c2s;

import jp.amemaru.lostconnection.economy.MarketData;
import jp.amemaru.lostconnection.economy.MarketService;
import jp.amemaru.lostconnection.network.ModNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 12月5日：品物との交換で出品する（preview なら、求める品の相場と出せる幅を聞くだけ）。slot は持ち物の枠、count は数、
 * item は枠の品のID（変わっていないかを確かめる）、needs は求める品（3つまで）。値段・持ち物・場所は、すべてサーバーで確かめる。
 */
public record MarketBarterC2S(boolean preview, int slot, int count, String item, List<MarketData.Need> needs) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(preview);
        buf.writeVarInt(slot);
        buf.writeVarInt(count);
        buf.writeUtf(item, 128);
        int n = Math.min(needs.size(), MarketService.MAX_NEEDS + 1);
        buf.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            buf.writeResourceLocation(needs.get(i).item());
            buf.writeVarInt(needs.get(i).count());
        }
    }

    public static MarketBarterC2S decode(FriendlyByteBuf buf) {
        boolean preview = buf.readBoolean();
        int slot = buf.readVarInt();
        int count = buf.readVarInt();
        String item = buf.readUtf(128);
        int n = Math.min(buf.readVarInt(), MarketService.MAX_NEEDS + 1);
        List<MarketData.Need> needs = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ResourceLocation id = buf.readResourceLocation();
            needs.add(new MarketData.Need(id, buf.readVarInt()));
        }
        return new MarketBarterC2S(preview, slot, count, item, needs);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player == null) {
            return;
        }
        MarketService.Access access = MarketService.Access.of(player);
        if (preview) {
            if (access.exchange()) {
                ModNetwork.sendTo(player, MarketService.barterInfo(player, slot, count, needs));
            }
            return;
        }
        MarketService.listBarter(player, access, slot, count, item, needs);
    }
}
