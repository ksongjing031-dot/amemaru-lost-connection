package jp.amemaru.lostconnection.tower.sanctum;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 誓いの欠片（12月7日。18階「神域の神殿」）【補完】。欠片の祠で受け取り、誓いの碑にはめる。どの欠片かは NBT の {@code phrase}
 * （欠片の id）と {@code text}（その言葉）・受け取った日 {@code day}・階 {@code floor}。日が変わると、ただの石のかけらに戻る
 * （碑にははまらない。{@link SanctumService} が見つけると消す）。強さには何も影響しない。
 */
public class OathFragmentItem extends Item {
    public static final String PHRASE = "phrase";
    public static final String TEXT = "text";
    public static final String DAY = "day";
    public static final String FLOOR = "floor";

    public OathFragmentItem(Properties properties) {
        super(properties);
    }

    /** 欠片を作る。 */
    public static ItemStack create(Item item, int floor, String phrase, String text, int day) {
        ItemStack stack = new ItemStack(item);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(PHRASE, phrase);
        tag.putString(TEXT, text);
        tag.putInt(DAY, day);
        tag.putInt(FLOOR, floor);
        return stack;
    }

    public static String phrase(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? "" : tag.getString(PHRASE);
    }

    public static String text(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? "" : tag.getString(TEXT);
    }

    public static int day(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? -1 : tag.getInt(DAY);
    }

    public static int floor(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt(FLOOR);
    }

    @Override
    public Component getName(ItemStack stack) {
        String text = text(stack);
        return text.isEmpty() ? super.getName(stack) : Component.translatable("item.amemaru.oath_fragment.named", text);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.amemaru.oath_fragment.desc").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        lines.add(Component.translatable("item.amemaru.oath_fragment.hint").withStyle(ChatFormatting.GOLD));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return !text(stack).isEmpty();
    }

    /** その人の持ち物から、欠片を探す（手に持っている物を先に。なければ空）。 */
    public static ItemStack find(Player player) {
        for (ItemStack stack : new ItemStack[]{player.getMainHandItem(), player.getOffhandItem()}) {
            if (stack.getItem() instanceof OathFragmentItem) {
                return stack;
            }
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof OathFragmentItem) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }
}
