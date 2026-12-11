package jp.amemaru.lostconnection.tower.forest;

import jp.amemaru.lostconnection.item.HandLanternItem;
import jp.amemaru.lostconnection.tower.FloorDefs;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 森番の灯（2階のボス戦。HP30%で森が暗くなると、空き地に2つ落ちる）。手提げランタンと同じく、手に持つとまわりが明るくなり、
 * 持っている人の近く（6ブロック）の人は目がくらまない。塔の外へ出る・10分たつと消える【補完】。
 *
 * <p>11月30日（ゲーム体験改善の2階「道具を使うか、残すか」【提案】）：道中でも拾える（灯を運ぶ迷い灯・灯を盗んだ迷い灯）。
 * 手に持っている間は10分で消えるが、かばんの中では {@link #BAG_SLOWNESS} 分の1の速さでしか減らない。道中の霧や子ギツネの
 * 道案内に使えば減り、かばんにしまっておけば、ボス戦（芽吹きの種を焼く・暗い森の灯）まで残せる。</p>
 */
public class WardenLightItem extends HandLanternItem {
    public static final int LIFETIME_TICKS = 10 * 60 * 20;
    /** かばんの中では、この分の1の速さで減る。 */
    public static final int BAG_SLOWNESS = 4;

    public WardenLightItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide()) {
            return;
        }
        boolean held = entity instanceof net.minecraft.world.entity.LivingEntity living
                && (living.getMainHandItem() == stack || living.getOffhandItem() == stack);
        int age = age(stack, held, level.getGameTime());
        if (age >= LIFETIME_TICKS || !level.dimension().equals(FloorDefs.TOWER)) {
            stack.setCount(0);
        }
    }

    /** 1 tick ぶん減らす：手に持っている間は毎 tick、かばんの中では BAG_SLOWNESS tick に1回だけ。新しい age（tick）。 */
    public static int age(ItemStack stack, boolean held, long gameTime) {
        int age = stack.getOrCreateTag().getInt("age");
        if (held || gameTime % BAG_SLOWNESS == 0) {
            age++;
            stack.getOrCreateTag().putInt("age", age);
        }
        return age;
    }

    /** 残りの時間（{@code age}）が毎 tick 変わっても、手の中で持ち直す動きをさせない（11月30日）。 */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.amemaru.warden_light").withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
