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
 * 週ごとの全員納品の記念品（12月21日。Phase 0-A 15章「達成すると全員に記念品と称号を配ります」）。強さには何も影響しない、見た目だけの品。
 * 説明の文は {@code item.amemaru.<名前>.desc}。
 */
public class MementoItem extends Item {
    private final String key;

    public MementoItem(String name, Properties properties) {
        super(properties);
        this.key = "item.amemaru." + name + ".desc";
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(key).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        lines.add(Component.translatable("tooltip.amemaru.memento").withStyle(ChatFormatting.GOLD));
    }
}
