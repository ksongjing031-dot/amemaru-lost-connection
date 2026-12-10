package jp.amemaru.lostconnection.tower.core;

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
 * 光の糸（12月7日。19階「リンク・コアの守護領域」）【補完】。糸の泉で受け取り、その循環路の上を運んで、結節につなぐ。どの循環路の
 * 糸かは NBT の {@code circuit}（循環路の id）と {@code name}（循環路の名前）・受け取った日 {@code day}・階 {@code floor}。
 * 循環路から離れる・断ちの刃に当たる・倒れる・日が変わると、糸は切れる（{@link CoreService} が見つけると消す）。強さには何も影響しない。
 */
public class LightThreadItem extends Item {
    public static final String CIRCUIT = "circuit";
    public static final String NAME = "name";
    public static final String DAY = "day";
    public static final String FLOOR = "floor";

    public LightThreadItem(Properties properties) {
        super(properties);
    }

    /** 光の糸を作る。 */
    public static ItemStack create(Item item, int floor, String circuit, String name, int day) {
        ItemStack stack = new ItemStack(item);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(CIRCUIT, circuit);
        tag.putString(NAME, name);
        tag.putInt(DAY, day);
        tag.putInt(FLOOR, floor);
        return stack;
    }

    public static String circuit(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? "" : tag.getString(CIRCUIT);
    }

    public static String name(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? "" : tag.getString(NAME);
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
        String name = name(stack);
        return name.isEmpty() ? super.getName(stack) : Component.translatable("item.amemaru.circuit_thread.named", name);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.amemaru.circuit_thread.desc").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        lines.add(Component.translatable("item.amemaru.circuit_thread.hint").withStyle(ChatFormatting.AQUA));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return !circuit(stack).isEmpty();
    }

    /** その人の持ち物から、光の糸を探す（手に持っている物を先に。なければ空）。 */
    public static ItemStack find(Player player) {
        for (ItemStack stack : new ItemStack[]{player.getMainHandItem(), player.getOffhandItem()}) {
            if (stack.getItem() instanceof LightThreadItem) {
                return stack;
            }
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof LightThreadItem) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }
}
