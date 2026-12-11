package jp.amemaru.lostconnection.raid;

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
 * 襲撃の記章（街の襲撃の記念品。Phase 0-A 15章「報酬：全員に記念品」【補完】）：大結晶の欠片を、結界の柱の形の銀の枠にはめた
 * 小さな記章。何回目の襲撃か・名前・守りきったか・何日目かを刻む。取引できない記念の品（強さには関わらない）。
 */
public class RaidBadgeItem extends Item {
    public RaidBadgeItem(Properties properties) {
        super(properties);
    }

    /** 刻む（襲撃の名前・何回目・守りきったか・進行日）。 */
    public static void stamp(ItemStack stack, String name, int number, boolean held, int day) {
        CompoundTag tag = stack.getOrCreateTagElement("AmemaruRaid");
        tag.putString("name", name);
        tag.putInt("number", number);
        tag.putBoolean("held", held);
        tag.putInt("day", day);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getTagElement("AmemaruRaid");
        if (tag == null) {
            tooltip.add(Component.translatable("item.amemaru.raid_badge.blank").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.add(Component.translatable("item.amemaru.raid_badge.line", tag.getInt("day"), tag.getString("name"), tag.getInt("number"))
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable(tag.getBoolean("held") ? "item.amemaru.raid_badge.held" : "item.amemaru.raid_badge.failed")
                .withStyle(tag.getBoolean("held") ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.amemaru.raid_badge.desc").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        CompoundTag tag = stack.getTagElement("AmemaruRaid");
        return tag != null && tag.getBoolean("held");
    }
}
