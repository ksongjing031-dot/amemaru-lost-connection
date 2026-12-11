package jp.amemaru.lostconnection.network.c2s;

import jp.amemaru.lostconnection.tower.finale.FinaleQuestion;
import jp.amemaru.lostconnection.tower.finale.FinaleSeverance;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 最終決戦の操作（12月7日。Phase 8 その19の2の2）：{@code answer}（問いかけに答える。{@code choice} は0〜3、{@code text} は20字までの
 * 自由記述）・{@code musubi}（段階5の「結び」キー）。できるかどうかはサーバーで確かめる。
 */
public record FinaleActionC2S(String action, int choice, String text) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(action, 16);
        buf.writeVarInt(choice);
        buf.writeUtf(text, 128);
    }

    public static FinaleActionC2S decode(FriendlyByteBuf buf) {
        return new FinaleActionC2S(buf.readUtf(16), buf.readVarInt(), buf.readUtf(128));
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player == null) {
            return;
        }
        if ("answer".equals(action)) {
            FinaleQuestion.Result result = FinaleQuestion.answer(player, choice, text);
            if (result != FinaleQuestion.Result.OK) {
                player.displayClientMessage(Component.translatable("finale.amemaru.question.refused." + result.name().toLowerCase(java.util.Locale.ROOT),
                        FinaleQuestion.TEXT_MAX).withStyle(ChatFormatting.GRAY), true);
                if (result != FinaleQuestion.Result.ALREADY) {
                    // 受け付けられなかった：画面の「答えた」を戻す（もう一度答えられる）
                    net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
                    tag.putString("event", "answer_refused");
                    jp.amemaru.lostconnection.network.ModNetwork.sendTo(player, new jp.amemaru.lostconnection.network.s2c.FinaleS2C(tag));
                }
            }
        } else if ("musubi".equals(action)) {
            FinaleSeverance.press(player);
        }
    }
}
