package jp.amemaru.lostconnection.tower.throne;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 温もりの灯（10階「忘却の玉座」の温もりの灯の台でもらう。11月30日。Phase 0-A 10章の女王の第2段階「温もりの灯を運んで溶かす
 * （運ぶ人は遅くなるので護衛が要る）」）【補完】。持っている間は足が遅く、走れない。凍った仲間（氷像）のそばに立つと、氷が溶ける
 * （灯は使い切る）。しばらくすると燃えつきる。階の外へは持ち出せない（{@link WarmthService}）。
 */
public class WarmthLanternItem extends Item {
    public WarmthLanternItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.amemaru.warmth_lantern").withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        if (level != null && stack.hasTag() && stack.getTag().contains(WarmthService.MADE_TAG)) {
            long left = WarmthService.LANTERN_SECONDS - (level.getGameTime() - stack.getTag().getLong(WarmthService.MADE_TAG)) / 20;
            lines.add(Component.translatable("tooltip.amemaru.warmth_lantern.left", Math.max(0, left)).withStyle(ChatFormatting.YELLOW));
        }
        lines.add(Component.translatable("tooltip.amemaru.carry_slow").withStyle(ChatFormatting.RED));
    }
}
