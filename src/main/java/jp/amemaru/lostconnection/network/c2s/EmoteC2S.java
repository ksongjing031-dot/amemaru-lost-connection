package jp.amemaru.lostconnection.network.c2s;

import jp.amemaru.lostconnection.social.EmoteService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** 12月7日（その19の3の5）：声援のエモートのキー（{@link EmoteService}）。できるかどうかはサーバーで確かめる。 */
public record EmoteC2S() {
    public void encode(FriendlyByteBuf buf) {
    }

    public static EmoteC2S decode(FriendlyByteBuf buf) {
        return new EmoteC2S();
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null) {
            EmoteService.emote(player);
        }
    }
}
