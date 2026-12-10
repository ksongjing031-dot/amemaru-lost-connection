package jp.amemaru.lostconnection.town;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 23章のユニーク「祭りの灯籠」（手に持つ飾り。12月7日）。Phase 0-A 23章「結晶の光が揺れる小さな灯籠」「祭りの灯：持っていると周りの夜が
 * 少し明るくなる（見た目のみ）」「前夜祭で最も街を盛り上げた人に贈られる灯」「運営からの授与」「譲渡のみ可」。
 *
 * <p>手（どちらでも）に持っている間、地上（街）では頭の高さのマスに見えない灯り（明るさ {@link #LIGHT}）を置き、まわりに結晶の光の粒が
 * 舞う（{@code item/LightService}・{@code client/ClientFestival}）。塔の中では明るくならない（見た目のみ。戦いや仕掛けには効かない）。
 * 露店・フリーマーケットには出せない（相場表にない品。手渡しはできる）。</p>
 */
public class FestivalLanternItem extends Item {
    /** 灯りの明るさ（手提げランタンの14より暗い。少し明るくなる）【補完】。 */
    public static final int LIGHT = 10;
    /** 品の NBT（贈られた人の名前と日）。 */
    public static final String TAG = "FestivalLantern";

    public FestivalLanternItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.amemaru.festival_lantern.unique").withStyle(ChatFormatting.LIGHT_PURPLE));
        lines.add(Component.translatable("tooltip.amemaru.festival_lantern.effect").withStyle(style -> style.withColor(0x5FE0A8).withBold(true)));
        lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        CompoundTag own = stack.getTagElement(TAG);
        if (own != null && !own.getString("holder").isEmpty()) {
            lines.add(Component.translatable("tooltip.amemaru.festival_lantern.holder", own.getString("holder"), own.getInt("day"))
                    .withStyle(ChatFormatting.GOLD));
        }
        lines.add(Component.translatable("tooltip.amemaru.festival_lantern.gift_only").withStyle(ChatFormatting.DARK_GRAY));
    }
}
