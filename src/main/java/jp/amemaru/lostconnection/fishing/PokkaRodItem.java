package jp.amemaru.lostconnection.fishing;

import jp.amemaru.lostconnection.equipment.UniqueToolItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 23章のユニーク「ポッカの五十年竿」（釣り竿。12月7日。その19の3の5）。Phase 0-A 23章「飴色に油焼けした古い竿、糸が淡く光る」
 * 「呼び寄せ：16ブロック以内で釣っている全員の珍しい魚の確率↑」「湖の主『記憶の主』を最初に釣った人」「譲渡のみ可」。
 *
 * <p>ふつうの釣り竿と同じに使える（このModの釣りのミニゲームも）。壊れない。呼び寄せは
 * {@link jp.amemaru.lostconnection.equipment.UniqueGifts#lure}（手に持って釣っているとき）。</p>
 */
public class PokkaRodItem extends FishingRodItem {
    public PokkaRodItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        UniqueToolItem.lines(getDescriptionId(), lines);
    }
}
