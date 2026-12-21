package jp.amemaru.lostconnection.network.c2s;

import jp.amemaru.lostconnection.network.s2c.PartyStateS2C;
import jp.amemaru.lostconnection.party.PartyService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 12月22日：パーティの名前を付ける（パーティの画面から。リーダーだけ）。空にすると名前を消す。
 * 字数・NGワード・リーダーかどうかは、サーバーで確かめる（{@link PartyService#rename}）。
 */
public record PartyRenameC2S(String name) {
    /** 受け取る長さの上限（伏せ字や全角を見込んで、名前の字数より大きめ。長すぎるものはサーバーで断る） */
    private static final int MAX_LENGTH = PartyStateS2C.NAME_MAX * 4;

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(name == null ? "" : name, MAX_LENGTH);
    }

    public static PartyRenameC2S decode(FriendlyByteBuf buf) {
        return new PartyRenameC2S(buf.readUtf(MAX_LENGTH));
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null) {
            PartyService.rename(player, name);
        }
    }
}
