package jp.amemaru.lostconnection.loot;

import jp.amemaru.lostconnection.core.registry.ModEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 強運（12月14日。カジノの景品「強運のお香」。ご判断「使うと10分間、倒した敵が落とす品が1.5倍」）。
 *
 * <ul>
 *   <li>使うと、強運の状態（{@link ModEffects#FORTUNE}。HUD に残りの時間が出る）がつき、倍率をプレイヤーの永続データ
 *       {@code AmemaruFortune} に書く。もう一度使うと、時間がはじめからになる（重ならない）【補完】</li>
 *   <li>この間に倒した敵の、自分が受け取る落とし物（ふつう・レア）の確率に倍率をかける（{@link DropService}）。パーティの仲間の分は
 *       増えない（その人がお香を使えば、その人の分が増える）【補完】</li>
 *   <li>状態が消えれば効かない（時間切れ・牛乳・倒れて教会へ戻る）</li>
 * </ul>
 */
public final class FortuneService {
    private static final String TAG = "AmemaruFortune";

    private FortuneService() {
    }

    /** お香を使った：強運にする。 */
    public static void apply(ServerPlayer player, ItemStack stack, double multiplier, int ticks) {
        player.removeEffect(ModEffects.FORTUNE.get());
        CompoundTag tag = new CompoundTag();
        tag.putDouble("multiplier", multiplier);
        player.getPersistentData().put(TAG, tag);
        player.addEffect(new MobEffectInstance(ModEffects.FORTUNE.get(), ticks, 0, false, false, true));
        long percent = Math.round((multiplier - 1.0) * 100.0);
        player.displayClientMessage(Component.translatable("message.amemaru.fortune.used", stack.getHoverName(), percent, ticks / 20 / 60)
                .withStyle(ChatFormatting.GOLD), true);
    }

    /** 落とし物の倍率（強運でなければ1）。 */
    public static double multiplier(Player player) {
        if (!player.hasEffect(ModEffects.FORTUNE.get())) {
            return 1.0;
        }
        CompoundTag tag = player.getPersistentData().getCompound(TAG);
        double value = tag.contains("multiplier") ? tag.getDouble("multiplier") : 1.0;
        return Math.max(1.0, Math.min(10.0, value));
    }

    /** 自動テスト：強運を消す。 */
    public static void clearForTest(ServerPlayer player) {
        player.removeEffect(ModEffects.FORTUNE.get());
        player.getPersistentData().remove(TAG);
    }
}
