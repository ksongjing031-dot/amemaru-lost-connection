package jp.amemaru.lostconnection.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 度数の高いお酒（12月21日のご指示「アイテム「度数の高いお酒」を用意し渡すことでその日の当たり台のヒントをもらえる。「度数の高いお酒」は
 * 茶と香辛料で買えるようにする」。同じ日の2回目のご指示「度数の高いお酒はグスタフからの購入に変更する」で、ギルドの酒場の主人グスタフが
 * 売る）。カジノの前の「酒に飲まれたギャンブラー」に会話で渡す品（{@link jp.amemaru.lostconnection.casino.GamblerService}）。
 * 自分では飲めない（強すぎる。うっかり飲んで無くさないように）。説明の文は {@code item.amemaru.strong_liquor.desc}、使い道は商店街の
 * 店の品と同じ {@code itemuse.amemaru.strong_liquor}（tools/datagen/build_shops.py の USES）。
 */
public class StrongLiquorItem extends Item {
    public StrongLiquorItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
