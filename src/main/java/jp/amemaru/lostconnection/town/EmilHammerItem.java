package jp.amemaru.lostconnection.town;

import jp.amemaru.lostconnection.equipment.Rarity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 鍛冶の金槌「エミルの一打」（12月1日。Phase 0-A 23章のユニーク。武器職人の道具）：二つの名前が刻まれた小ぶりの金槌。打つたびに青い火花。
 * 固有スキル「名工の一打」：持ち物にあると、武器を作るときの「大成功」の確率が上がる（{@link TwinForgeService#greatBonus}）。取引できない。
 */
public class EmilHammerItem extends Item {
    public EmilHammerItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public Component getName(ItemStack stack) {
        return Rarity.UNIQUE.paint(super.getName(stack).copy());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.swing(hand);
        if (level instanceof ServerLevel server) {
            // 打つたびに、青い火花
            Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(1.2));
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y - 0.3, at.z, 12, 0.15, 0.15, 0.15, 0.12);
            server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y - 0.3, at.z, 3, 0.08, 0.08, 0.08, 0.01);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.35F, 1.9F);
            player.getCooldowns().addCooldown(this, 10);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.amemaru.emil_strike_hammer.unique").withStyle(ChatFormatting.LIGHT_PURPLE));
        lines.add(Component.translatable("item.amemaru.emil_strike_hammer.desc").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.amemaru.emil_strike_hammer.names").withStyle(ChatFormatting.WHITE));
        CompoundTag own = stack.getTag() == null ? null : stack.getTag().getCompound("Futatsuna");
        if (own != null && !own.getString("smith").isEmpty()) {
            lines.add(Component.translatable("tooltip.amemaru.emil_strike_hammer.holder", own.getString("smith")).withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("tooltip.amemaru.emil_strike_hammer.skill", (int) TwinForgeService.HAMMER_GREAT_BONUS)
                .withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("tooltip.amemaru.futatsuna.no_trade").withStyle(ChatFormatting.RED));
    }
}
