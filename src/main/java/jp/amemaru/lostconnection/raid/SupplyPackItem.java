package jp.amemaru.lostconnection.raid;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 補給の荷（街の襲撃【補完】）：ギルドの補給所で受け取る、回復薬の小瓶を詰めた布の包み。前線の箱を右クリックして入れる。
 * 1人1つまで。襲撃が終わると消える（取引・保管はできない）。
 */
public class SupplyPackItem extends Item {
    public SupplyPackItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.amemaru.supply_pack.desc").withStyle(ChatFormatting.GRAY));
    }
}
