package jp.amemaru.lostconnection.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import jp.amemaru.lostconnection.equipment.GearEffects;
import jp.amemaru.lostconnection.equipment.GearItem;
import jp.amemaru.lostconnection.equipment.GearItems;
import jp.amemaru.lostconnection.equipment.GearSlot;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 左手の品（1月2日のご指示「もっとオフハンドに持てるアイテムを追加したい。持っていることで何かしらの恩恵が得られるように」【補完】）：
 * 戦扇・香炉・手鏡と、ゆかりの小物（{@link KeepsakeItem}）・全員納品の記念品（{@link MementoItem}）。左手に持っている間だけ、
 * 定義（{@code equipment/}）のステータスと特殊効果が出る。盾とちがって構えることはできず、両手持ちの武器（弓・大剣・二刀の短剣・
 * 籠手）といっしょでも効く（{@code GearService#activeGear}）。データは tools/datagen/build_offhand.py が書き出す。
 */
public class OffhandItem extends Item implements GearItem {
    public OffhandItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public GearSlot gearSlot() {
        return GearSlot.OFFHAND;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.amemaru.offhand").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        if (slot != EquipmentSlot.OFFHAND) {
            return super.getAttributeModifiers(slot, stack);
        }
        return GearEffects.withMoveSpeed(ImmutableMultimap.of(), stack, slot);
    }

    @Override
    public Component getName(ItemStack stack) {
        return GearItems.name(stack, super.getName(stack));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        GearItems.inventoryTick(stack, level, entity);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return GearItems.barVisible(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return GearItems.barWidth(stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return GearItems.barColor(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return GearItems.foil(stack) || super.isFoil(stack);
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }
}
