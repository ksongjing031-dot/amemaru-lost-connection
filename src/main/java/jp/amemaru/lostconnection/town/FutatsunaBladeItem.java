package jp.amemaru.lostconnection.town;

import jp.amemaru.lostconnection.equipment.Rarity;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 結び打ちの剣「ふたつ名」（贈る前。12月1日【補完】）：14日目の二人打ちで打ち上がった剣。打った武器職人は持つだけで使えない。
 * しゃがんでほかの人を右クリックすると、その人の戦う職業に合わせた形になって渡る（{@link TwinForgeService#gift}）。
 */
public class FutatsunaBladeItem extends Item {
    public FutatsunaBladeItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public Component getName(ItemStack stack) {
        return Rarity.UNIQUE.paint(super.getName(stack).copy());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Player)) {
            return InteractionResult.PASS;
        }
        if (player.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer giver) || !(target instanceof ServerPlayer receiver)) {
            return InteractionResult.PASS;
        }
        if (!giver.isShiftKeyDown()) {
            giver.displayClientMessage(Component.translatable("message.amemaru.futatsuna.hint").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        // 手に持っているもの（stack は写しのことがあるので、手の品を渡す）
        ItemStack held = giver.getItemInHand(hand);
        TwinForgeService.gift(giver, receiver, held.is(this) ? held : stack);
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            player.displayClientMessage(Component.translatable("message.amemaru.futatsuna.hint").withStyle(ChatFormatting.GRAY), true);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.amemaru.futatsuna.unique").withStyle(ChatFormatting.LIGHT_PURPLE));
        lines.add(Component.translatable("item.amemaru.futatsuna_blade.desc").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.amemaru.futatsuna.names").withStyle(ChatFormatting.WHITE));
        CompoundTag own = stack.getTag() == null ? null : stack.getTag().getCompound("Futatsuna");
        if (own != null && !own.getString("smith").isEmpty()) {
            lines.add(Component.translatable("tooltip.amemaru.futatsuna.smith", own.getString("smith"), own.getInt("day"))
                    .withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("tooltip.amemaru.futatsuna.skill").withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("tooltip.amemaru.futatsuna.gift").withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("tooltip.amemaru.futatsuna.forms").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.translatable("tooltip.amemaru.futatsuna.bound").withStyle(ChatFormatting.RED));
    }
}
