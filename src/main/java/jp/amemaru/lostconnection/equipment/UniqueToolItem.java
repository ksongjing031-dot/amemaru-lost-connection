package jp.amemaru.lostconnection.equipment;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 装備の枠に着けない、23章のユニークの道具（12月7日。その19の3の5：真眼の拡大鏡）。効き目は持ち物にあるとき
 * （{@link UniqueGifts#lockSave}）。説明は {@code tooltip.amemaru.<名前>.effect}・{@code item.amemaru.<名前>.desc}・
 * {@code tooltip.amemaru.<名前>.trade}。台帳の番号と持ち主は {@code client.GearTooltips}。
 */
public class UniqueToolItem extends Item {
    public UniqueToolItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines(getDescriptionId(), lines);
    }

    /** ユニークの道具の説明（「ユニーク装備」・効き目・見た目と由来・取引）。 */
    public static void lines(String descriptionId, List<Component> lines) {
        String name = descriptionId.substring(descriptionId.lastIndexOf('.') + 1);
        lines.add(Component.translatable("tooltip.amemaru.unique_tool.unique").withStyle(ChatFormatting.LIGHT_PURPLE));
        lines.add(Component.translatable("tooltip.amemaru." + name + ".effect").withStyle(style -> style.withColor(0x5FE0A8).withBold(true)));
        lines.add(Component.translatable(descriptionId + ".desc").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        lines.add(Component.translatable("tooltip.amemaru." + name + ".trade").withStyle(ChatFormatting.DARK_GRAY));
    }
}
